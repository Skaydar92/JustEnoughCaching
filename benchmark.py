"""Summarize JEC join records within a single benchmark campaign."""
from collections import defaultdict
from pathlib import Path
from statistics import median
import csv
import json
import sys


def summarize(folder):
    groups = defaultdict(list)
    for path in folder.glob("*.json"):
        row = json.loads(path.read_text(encoding="utf-8"))
        if "join_ms" not in row:
            continue
        category = "first" if row["join_number"] == 1 else "repeat"
        setup = (row.get("jec_version","unknown"), row["machine"], row["network"], row["java"],
                 row["max_heap_bytes"], category)
        for metric in ("join_ms", "world_render_ms", "render_to_screen_clear_ms", "inventory_ms", "inventory_before_render_ms", "inventory_render_ms", "connect_to_login_ms",
                       "login_to_frame_ms", "packet_ms", "jei_ms", "search_ms", "gc_ms"):
            if row.get(metric) is not None:
                key = (setup, metric, row["mode"], row["cache"])
                groups[key].append(row[metric])
    yield ["jec_version","machine","network","java","max_heap_bytes","join","metric","mode",
           "cache","n","min_ms","median_ms","max_ms","baseline_n","improvement_pct"]
    for (setup, metric, mode, state), values in sorted(groups.items()):
        baseline = groups.get((setup, metric, "baseline", "disabled"), [])
        change = ""
        if mode == "enabled" and baseline and median(baseline) > 0:
            change = round(100 * (1 - median(values) / median(baseline)), 2)
        yield [*setup, metric, mode, state, len(values), round(min(values), 3),
               round(median(values), 3), round(max(values), 3), len(baseline), change]


if __name__ == "__main__":
    folder = Path(sys.argv[1] if len(sys.argv)>1 else "jec-benchmarks")
    if not folder.is_dir():
        sys.exit("Supply a directory containing JEC JSON records.")
    csv.writer(sys.stdout).writerows(summarize(folder))
