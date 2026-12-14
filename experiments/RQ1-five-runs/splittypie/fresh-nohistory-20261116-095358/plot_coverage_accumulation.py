#!/usr/bin/env python3
import csv
import sys
from pathlib import Path

try:
    import matplotlib.pyplot as plt
except Exception as exc:
    raise SystemExit(
        "matplotlib is required for the combined PNG. "
        "The CSV files were still generated. Install with: "
        "python3 -m pip install matplotlib"
    ) from exc

root = Path(sys.argv[1])
apps = ["dimeshift", "petclinic", "phoenix", "retroboard", "splittypie"]

fig, axes = plt.subplots(len(apps), 1, figsize=(9.2, 13.0), constrained_layout=True)

for ax, app in zip(axes, apps):
    csv_path = root / app / "alc-timeline.csv"
    if not csv_path.is_file():
        ax.text(0.5, 0.5, f"{app}: unavailable", ha="center", va="center")
        ax.set_axis_off()
        continue

    xs, ys = [], []
    with csv_path.open(newline="", encoding="utf-8") as f:
        for row in csv.DictReader(f):
            xs.append(float(row["elapsed_seconds"]))
            ys.append(float(row["delta_alc_pp"]))

    ax.step(xs, ys, where="post")
    ax.set_title(app.capitalize())
    ax.set_xlabel("Generated-test execution time (s)")
    ax.set_ylabel("ΔALC (pp)")
    ax.grid(True, alpha=0.25)

fig.suptitle("Incremental Application Line Coverage over Time")
out = root / "coverage-accumulation-over-time.png"
fig.savefig(out, dpi=220, bbox_inches="tight")
print(out)
