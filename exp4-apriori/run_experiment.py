import hashlib
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).parent
DATA = ROOT / "data" / "transactions.txt"
SERIAL_RESULT = ROOT / "result_serial.txt"
PARALLEL_RESULT = ROOT / "result_parallel.txt"
REPORT = ROOT / "comparison.txt"
MIN_SUPPORT = 12


def run_python(script, output):
    command = [
        sys.executable,
        str(ROOT / script),
        str(DATA),
        str(MIN_SUPPORT),
        str(output),
    ]
    completed = subprocess.run(command, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, check=True)
    return completed.stdout.strip()


def file_hash(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def main():
    serial_log = run_python("serial/apriori_serial.py", SERIAL_RESULT)
    parallel_log = run_python("parallel/parallel_driver.py", PARALLEL_RESULT)

    serial_text = SERIAL_RESULT.read_text(encoding="utf-8")
    parallel_text = PARALLEL_RESULT.read_text(encoding="utf-8")
    identical = serial_text == parallel_text

    report = [
        serial_log,
        parallel_log,
        f"IDENTICAL={identical}",
        f"SERIAL_SHA256={file_hash(SERIAL_RESULT)}",
        f"PARALLEL_SHA256={file_hash(PARALLEL_RESULT)}",
    ]
    REPORT.write_text("\n".join(report) + "\n", encoding="utf-8")
    print("\n".join(report))

    if not identical:
        sys.exit(1)


if __name__ == "__main__":
    main()
