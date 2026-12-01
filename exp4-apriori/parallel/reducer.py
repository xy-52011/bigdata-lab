import os
import sys

min_support = int(os.environ["MIN_SUP"])
counts = {}

for line in sys.stdin:
    key, value = line.strip().split("\t")
    counts[key] = counts.get(key, 0) + int(value)

for key, value in sorted(counts.items()):
    if value >= min_support:
        print(f"{key}\t{value}")
