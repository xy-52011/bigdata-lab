import itertools
import sys
import time
from pathlib import Path


def load_transactions(path):
    transactions = []
    for line in Path(path).read_text(encoding="utf-8").splitlines():
        if not line.strip():
            continue
        transactions.append(tuple(sorted(set(line.strip().split(",")))))
    return transactions


def count_support(candidates, transactions):
    support = {}
    for candidate in candidates:
        subset = set(candidate)
        support[frozenset(candidate)] = sum(
            1 for transaction in transactions if subset.issubset(transaction)
        )
    return support


def apriori(transactions, min_support):
    vocabulary = sorted({item for transaction in transactions for item in transaction})
    candidates = [(item,) for item in vocabulary]
    frequent = {}
    level = 1

    while candidates:
        support = count_support(candidates, transactions)
        current = {itemset: count for itemset, count in support.items() if count >= min_support}
        frequent.update({tuple(sorted(itemset)): count for itemset, count in current.items()})

        if not current:
            break

        frequent_sets = [set(itemset) for itemset in current]
        next_candidates = set()
        for left, right in itertools.combinations(frequent_sets, 2):
            union = left | right
            if len(union) == level + 1:
                subsets = itertools.combinations(sorted(union), level)
                if all(frozenset(subset) in current for subset in subsets):
                    next_candidates.add(tuple(sorted(union)))

        candidates = sorted(next_candidates)
        level += 1

    return frequent


def main():
    transaction_path, min_support, output_path = sys.argv[1], int(sys.argv[2]), sys.argv[3]
    transactions = load_transactions(transaction_path)

    start = time.perf_counter()
    result = apriori(transactions, min_support)
    elapsed = time.perf_counter() - start

    lines = [
        f"{','.join(key)}\t{value}"
        for key, value in sorted(result.items(), key=lambda item: (len(item[0]), item[0]))
    ]
    Path(output_path).write_text("\n".join(lines) + "\n", encoding="utf-8")

    print(f"SERIAL_TIME={elapsed:.6f}")
    print(f"SERIAL_FREQUENT={len(result)}")


if __name__ == "__main__":
    main()
