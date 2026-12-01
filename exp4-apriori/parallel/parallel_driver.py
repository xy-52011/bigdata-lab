import itertools
import subprocess
import sys
import time
from pathlib import Path

STREAMING_JAR = "/opt/hadoop/share/hadoop/tools/lib/hadoop-streaming-3.3.6.jar"
HDFS_ROOT = "/exp4"
SCRIPT_DIR = Path(__file__).parent


def run(command):
    result = subprocess.run(
        command,
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
        text=True,
        check=True,
    )
    return result.stdout


def load_transactions(path):
    transactions = []
    for line in Path(path).read_text(encoding="utf-8").splitlines():
        if not line.strip():
            continue
        transactions.append(tuple(sorted(set(line.strip().split(",")))))
    return transactions


def mapreduce_support(candidates, output_dir, min_support):
    encoded_candidates = ";".join(",".join(candidate) for candidate in candidates)
    run(["hdfs", "dfs", "-rm", "-r", "-f", output_dir])

    command = [
        "hadoop", "jar", STREAMING_JAR,
        "-files", f"{SCRIPT_DIR}/mapper.py,{SCRIPT_DIR}/reducer.py",
        "-mapper", "python3 mapper.py",
        "-reducer", "python3 reducer.py",
        "-input", f"{HDFS_ROOT}/input",
        "-output", output_dir,
        "-cmdenv", f"ITEMS={encoded_candidates}",
        "-cmdenv", f"MIN_SUP={min_support}",
        "-jobconf", "mapreduce.job.reduces=2",
    ]
    run(command)

    output = run(["hdfs", "dfs", "-cat", f"{output_dir}/part-*"])
    result = {}
    for line in output.splitlines():
        if not line.strip():
            continue
        key, value = line.split("\t")
        result[tuple(key.split(","))] = int(value)
    return result


def next_candidates(frequent_sets, level):
    candidates = set()
    for left, right in itertools.combinations(frequent_sets, 2):
        union = left | right
        if len(union) == level + 1:
            subsets = itertools.combinations(sorted(union), level)
            if all(frozenset(subset) in frequent_sets for subset in subsets):
                candidates.add(tuple(sorted(union)))
    return sorted(candidates)


def parallel_apriori(local_transaction, min_support):
    transactions = load_transactions(local_transaction)
    run(["hdfs", "dfs", "-mkdir", "-p", f"{HDFS_ROOT}/input"])
    run(["hdfs", "dfs", "-put", "-f", local_transaction, f"{HDFS_ROOT}/input/transactions.txt"])

    vocabulary = sorted({item for transaction in transactions for item in transaction})
    candidates = [(item,) for item in vocabulary]
    frequent = {}
    level = 1

    while candidates:
        current = mapreduce_support(candidates, f"{HDFS_ROOT}/output_k{level}", min_support)
        frequent.update(current)

        if not current:
            break

        frequent_sets = [set(itemset) for itemset in current]
        candidates = next_candidates(frequent_sets, level)
        level += 1

    return frequent


def main():
    transaction_path, min_support, output_path = sys.argv[1], int(sys.argv[2]), sys.argv[3]

    start = time.perf_counter()
    result = parallel_apriori(transaction_path, min_support)
    elapsed = time.perf_counter() - start

    lines = [
        f"{','.join(key)}\t{value}"
        for key, value in sorted(result.items(), key=lambda item: (len(item[0]), item[0]))
    ]
    Path(output_path).write_text("\n".join(lines) + "\n", encoding="utf-8")

    print(f"PARALLEL_TIME={elapsed:.6f}")
    print(f"PARALLEL_FREQUENT={len(result)}")


if __name__ == "__main__":
    main()
