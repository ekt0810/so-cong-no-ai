"""Train a candidate model from dated, consented transaction CSVs.

Never overwrites the Android model. See ml/README.md for the input contract.
Features use only events BEFORE the target order's creation day.
"""
import argparse
import csv
import hashlib
import json
from datetime import date, timedelta
from pathlib import Path
import numpy as np

FEATURES = ["lateRate", "meanDelay", "overdueShare", "utilization", "thinHistory"]

def read_csv(path):
    with Path(path).open(encoding="utf-8-sig", newline="") as f:
        return list(csv.DictReader(f))

def load_history(orders_path, payments_path):
    orders = []
    for row in read_csv(orders_path):
        o = dict(id=row["id"], customerId=row["customerId"],
                 createdOn=date.fromisoformat(row["createdOn"]),
                 dueDate=date.fromisoformat(row["dueDate"]),
                 total=int(row["total"]), creditLimit=int(row["creditLimitAtOrigination"]))
        if not o["id"] or not o["customerId"] or o["total"] <= 0 or o["creditLimit"] < 0 or o["dueDate"] < o["createdOn"]:
            raise ValueError("Invalid order dates/amounts/identifiers")
        orders.append(o)
    by_id = {o["id"]: o for o in orders}
    if len(by_id) != len(orders):
        raise ValueError("Duplicate order id")
    payments = []
    seen = set()
    totals = {}
    for row in read_csv(payments_path):
        p = dict(id=row["id"], orderId=row["orderId"], amount=int(row["amount"]),
                 paidOn=date.fromisoformat(row["paidOn"]))
        if p["id"] in seen or not p["id"] or p["orderId"] not in by_id or p["amount"] <= 0:
            raise ValueError("Invalid or duplicate payment")
        if p["paidOn"] < by_id[p["orderId"]]["createdOn"]:
            raise ValueError("Payment before order creation")
        seen.add(p["id"])
        totals[p["orderId"]] = totals.get(p["orderId"], 0) + p["amount"]
        if totals[p["orderId"]] > by_id[p["orderId"]]["total"]:
            raise ValueError("Payments exceed order total")
        payments.append(p)
    return orders, payments

def features_before(target, orders, payments):
    cutoff = target["createdOn"] - timedelta(days=1)
    past = [o for o in orders if o["customerId"] == target["customerId"] and o["createdOn"] <= cutoff]
    delays, debt, overdue = [], 0, 0
    for o in past:
        ledger = [p for p in payments if p["orderId"] == o["id"] and p["paidOn"] <= cutoff]
        paid = sum(p["amount"] for p in ledger)
        remaining = o["total"] - paid
        debt += remaining
        if o["dueDate"] < cutoff:
            overdue += remaining
        if paid == o["total"]:
            delays.append(max(0, (max(p["paidOn"] for p in ledger) - o["dueDate"]).days))
    rate = (sum(d > 0 for d in delays) + 1) / (len(delays) + 2)
    delay = min(1., sum(delays) / len(delays) / 30) if delays else 0.
    usage = min(1., debt / target["creditLimit"] / 2) if target["creditLimit"] else float(debt > 0)
    return [rate, delay, overdue / debt if debt else 0., usage, 1 - min(10, len(delays)) / 10]

def make_examples(orders, payments, observed_through):
    examples = []
    for o in sorted(orders, key=lambda x: (x["createdOn"], x["id"])):
        # End-of-day observation required; unseasoned targets are excluded.
        if o["dueDate"] > observed_through:
            continue
        paid_by_due = sum(p["amount"] for p in payments
                          if p["orderId"] == o["id"] and p["paidOn"] <= o["dueDate"])
        examples.append(dict(id=o["id"], created=o["createdOn"], due=o["dueDate"],
                             x=features_before(o, orders, payments), y=int(paid_by_due < o["total"])))
    return examples

def split_examples(examples, validation_from, test_from):
    if validation_from >= test_from:
        raise ValueError("validation-from must precede test-from")
    # Purge training labels that were not observable when validation starts.
    train = [e for e in examples if e["created"] < validation_from and e["due"] < validation_from]
    valid = [e for e in examples if validation_from <= e["created"] < test_from and e["due"] < test_from]
    test = [e for e in examples if e["created"] >= test_from]
    return train, valid, test

def sigmoid(z):
    return 1 / (1 + np.exp(-np.clip(z, -30, 30)))

def fit(rows):
    x = np.array([[1] + r["x"] for r in rows], dtype=float)
    y = np.array([r["y"] for r in rows])
    w = np.zeros(6)
    for _ in range(3000):
        penalty = .001 * w
        penalty[0] = 0
        w -= .3 * (x.T @ (sigmoid(x @ w) - y) / len(y) + penalty)
    return w

def evaluate(rows, w):
    x = np.array([r["x"] for r in rows])
    y = np.array([r["y"] for r in rows])
    p = sigmoid(w[0] + x @ w[1:])
    pred = p >= .5
    tp, fp = int(sum(pred & (y == 1))), int(sum(pred & (y == 0)))
    fn, tn = int(sum(~pred & (y == 1))), int(sum(~pred & (y == 0)))
    # Rank AUC, tie-aware and O(n log n), without an O(n^2) pair matrix.
    order = np.argsort(p, kind="stable")
    ranks = np.empty(len(p), dtype=float)
    start = 0
    while start < len(p):
        end = start + 1
        while end < len(p) and p[order[end]] == p[order[start]]:
            end += 1
        ranks[order[start:end]] = (start + 1 + end) / 2
        start = end
    positives, negatives = int(sum(y)), int(sum(1 - y))
    auc = (sum(ranks[y == 1]) - positives * (positives + 1) / 2) / (positives * negatives)
    return dict(count=len(y), accuracy=float(np.mean(pred == y)),
                majority_baseline=float(max(np.mean(y), 1 - np.mean(y))),
                precision=tp / max(1, tp + fp), recall=tp / max(1, tp + fn),
                brier=float(np.mean((p - y) ** 2)), roc_auc=float(auc),
                confusion_matrix=dict(tn=tn, fp=fp, fn=fn, tp=tp))

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--orders", required=True, type=Path)
    parser.add_argument("--payments", required=True, type=Path)
    parser.add_argument("--validation-from", required=True, type=date.fromisoformat)
    parser.add_argument("--test-from", required=True, type=date.fromisoformat)
    parser.add_argument("--observed-through", required=True, type=date.fromisoformat)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--data-kind", choices=["real", "synthetic"], required=True,
                        help="Explicit provenance; do not label generated history as real.")
    args = parser.parse_args()
    if not args.test_from <= args.observed_through:
        parser.error("observed-through must be on/after test-from")
    orders, payments = load_history(args.orders, args.payments)
    rows = make_examples(orders, payments, args.observed_through)
    train, valid, test = split_examples(rows, args.validation_from, args.test_from)
    for name, part in zip(["train", "validation", "test"], [train, valid, test]):
        if len(part) < 50 or {r["y"] for r in part} != {0, 1}:
            raise ValueError(name + " needs at least 50 mature orders and both outcome classes")
    w = fit(train)
    model = dict(version="history-logistic-candidate-v1", synthetic=args.data_kind == "synthetic",
                 features=FEATURES, intercept=float(w[0]), coefficients=w[1:].tolist(),
                 target="Order not fully paid by end of due date", thresholds=dict(low=.25, high=.55))
    report = dict(data_kind=args.data_kind, split_method="chronological; purge labels crossing each boundary",
                  train_count=len(train), excluded_at_boundaries=len(rows)-len(train)-len(valid)-len(test),
                  validation=evaluate(valid, w), test=evaluate(test, w),
                  dates={k: str(getattr(args, k)) for k in ["validation_from", "test_from", "observed_through"]},
                  input_sha256={p.name: hashlib.sha256(p.read_bytes()).hexdigest() for p in [args.orders, args.payments]},
                  limitations=["Candidate only: independent evaluation and calibration required.",
                               "Repeated customers across time are allowed; this is not a cold-start evaluation.",
                               "Credit limit at origination must be historical, never filled from today's limit.",
                               "Only transactions observed by the declared observation date define outcomes."])
    args.output.mkdir(parents=True, exist_ok=True)
    for name, value in [("credit_model.json", model), ("evaluation.json", report)]:
        (args.output / name).write_text(json.dumps(value, ensure_ascii=False, indent=2), encoding="utf-8")
    source = 'package com.example.doan24_thu7.ai\n\nobject CreditModel {\n    const val VERSION = "history-logistic-candidate-v1"\n'
    source += "    const val INTERCEPT = "+repr(float(w[0]))+"\n    val WEIGHTS = doubleArrayOf("+", ".join(map(str,w[1:]))+")\n}\n"
    (args.output / "CreditModel.kt").write_text(source, encoding="utf-8")
    print(json.dumps(report, ensure_ascii=False, indent=2))

if __name__ == "__main__":
    main()
