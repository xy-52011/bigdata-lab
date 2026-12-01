import itertools
import os
import sys

min_support = int(os.environ["MIN_SUP"])
raw_candidates = os.environ.get("ITEMS", "")
candidates = set()

if raw_candidates:
    for part in raw_candidates.split(";"):
        if part:
            candidates.add(tuple(part.split(",")))

level = len(next(iter(candidates))) if candidates else 1

for line in sys.stdin:
    line = line.strip()
    if not line:
        continue
    items = tuple(sorted(set(line.split(","))))
    for subset in itertools.combinations(items, level):
        if subset in candidates:
            print(f"{','.join(subset)}\t1")
