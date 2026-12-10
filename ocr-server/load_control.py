"""Bounded admission and a process-local circuit breaker, without storing document contents."""
import asyncio
import threading
import time
from collections import Counter


class Busy(Exception):
    pass


class LoadControl:
    def __init__(self, workers=2, waiting=4, clock=time.monotonic, cooldown=30):
        self.workers = workers
        self.capacity = workers + waiting
        self.clock = clock
        self.cooldown = cooldown
        self.lock = threading.Lock()
        self.slots = asyncio.Semaphore(workers)
        self.admitted = 0
        self.active = 0
        self.failures = 0
        self.open_until = 0.0
        self.probe = False
        self.generation = 0
        self.counters = Counter()
        self.tasks = set()

    def enter(self):
        with self.lock:
            if self.admitted >= self.capacity or self.open_until > self.clock():
                self.counters['rejected'] += 1
                raise Busy()
            self.admitted += 1

    def leave(self):
        with self.lock:
            self.admitted -= 1

    def start(self):
        with self.lock:
            if self.open_until:
                if self.open_until > self.clock() or self.probe:
                    self.counters['rejected'] += 1
                    raise Busy()
                self.probe = True
            self.active += 1
            return self.generation

    def finish(self, success, generation):
        with self.lock:
            self.active -= 1
            self.counters['completed' if success else 'provider_failed'] += 1
            if generation == self.generation:
                if success:
                    self.failures = 0
                    self.open_until = 0
                    self.probe = False
                else:
                    self.failures += 1
                    if self.failures >= 3 or self.probe:
                        self.open_until = self.clock() + self.cooldown
                        self.probe = False
                        self.generation += 1

    def count(self, event):
        with self.lock:
            self.counters[event] += 1

    def status(self):
        with self.lock:
            state = 'open' if self.open_until > self.clock() else 'half_open' if self.open_until else 'closed'
            return dict(active=self.active, waiting=max(0,self.admitted-self.active),
                        capacity=self.capacity, workers=self.workers, circuit=state,
                        retry_after=max(0, int(self.open_until-self.clock())+1), counters=dict(self.counters))
