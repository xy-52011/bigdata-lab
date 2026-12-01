import random
from pathlib import Path

rng = random.Random(42)
items = [
    ("Bread", 0.55), ("Milk", 0.50), ("Coffee", 0.45), ("Eggs", 0.40),
    ("Banana", 0.35), ("Apple", 0.30), ("Rice", 0.25), ("Noodles", 0.25),
    ("Sugar", 0.20), ("Tea", 0.25),
]

lines = []
for _ in range(120):
    basket = [name for name, p in items if rng.random() < p]
    if not basket:
        basket = ["Eggs", "Milk"]
    lines.append(",".join(sorted(basket)))

root = Path(__file__).parent
root.joinpath("data", "transactions.txt").write_text("\n".join(lines) + "\n", encoding="utf-8")
