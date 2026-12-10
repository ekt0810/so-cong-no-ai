import unittest
from datetime import date
import numpy as np
from train_history import features_before, make_examples, split_examples, evaluate, fit

def order(id, created, due, total=100, customer="A"):
    return dict(id=id, customerId=customer, createdOn=date.fromisoformat(created),
                dueDate=date.fromisoformat(due), total=total, creditLimit=1000)
def payment(id, paid, amount=100):
    return dict(orderId=id, paidOn=date.fromisoformat(paid), amount=amount)

class HistoryTests(unittest.TestCase):
    def test_future_payment_cannot_improve_features(self):
        old=order("old","2026-01-01","2026-01-05")
        target=order("new","2026-02-01","2026-02-10")
        base=features_before(target,[old,target],[])
        future=features_before(target,[old,target],[payment("old","2026-03-01")])
        self.assertEqual(base,future)
        self.assertEqual(1.,base[2])
        self.assertEqual(1.,base[4])
    def test_same_day_orders_and_payments_are_excluded(self):
        a=order("a","2026-02-01","2026-02-10")
        b=order("b","2026-02-01","2026-02-10")
        self.assertEqual([.5,0,0,0,1],features_before(a,[a,b],[payment("b","2026-02-01")]))
    def test_settled_history_matches_android_feature_formula(self):
        old=order("a","2026-01-01","2026-01-05")
        target=order("b","2026-02-01","2026-02-10")
        x=features_before(target,[old,target],[payment("a","2026-01-08")])
        self.assertEqual([2/3,.1,0,0,.9],x)
    def test_partial_payment_on_due_is_late_label(self):
        o=order("a","2026-01-01","2026-01-10")
        rows=make_examples([o],[payment("a","2026-01-10",50),payment("a","2026-01-11",50)],date(2026,1,31))
        self.assertEqual(1,rows[0]["y"])
    def test_paid_in_full_on_due_is_not_late(self):
        o=order("a","2026-01-01","2026-01-10")
        self.assertEqual(0,make_examples([o],[payment("a","2026-01-10")],date(2026,1,31))[0]["y"])
    def test_unseasoned_orders_are_not_labeled(self):
        o=order("a","2026-01-01","2026-03-10")
        self.assertEqual([],make_examples([o],[],date(2026,1,31)))
    def test_split_purges_labels_across_boundaries(self):
        orders=[order("a","2026-01-01","2026-03-01"),order("b","2026-01-01","2026-01-10"),
                order("c","2026-02-01","2026-02-10"),order("d","2026-03-01","2026-03-10")]
        rows=make_examples(orders,[],date(2026,4,1))
        splits=split_examples(rows,date(2026,2,1),date(2026,3,1))
        self.assertEqual([["b"],["c"],["d"]],[[r["id"] for r in s] for s in splits])
    def test_auc_ties_are_half_not_zero(self):
        rows=[dict(x=[0]*5,y=i%2) for i in range(20)]
        result=evaluate(rows,np.zeros(6))
        self.assertEqual(.5,result["roc_auc"])
        self.assertEqual(.25,result["brier"])
    def test_fitted_model_learns_informative_feature(self):
        rows=[dict(x=[i%2,0,0,0,0],y=i%2) for i in range(100)]
        result=evaluate(rows,fit(rows))
        self.assertGreater(result["roc_auc"],.99)

if __name__=="__main__":
    unittest.main()
