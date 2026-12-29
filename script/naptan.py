#!/usr/bin/env python3
"""
NaPTAN CSV to ITSO bus stop lookup converter

Converts the Department for Transport NaPTAN Stops CSV into the lookup file used
by BusStopRepository: one `code<TAB>name` line per stop, sorted by code.

How it works:
  1. Reads active stops that have a `NaptanCode`.
  2. Folds letters onto a phone keypad (abc -> 2 ... wxyz -> 9) and left-pads
     with '0' to 8 digits to match ITSO TS 1000-2 BCD encoding. Codes that do
     not fit in 8 digits are skipped.
  3. Formats stop names as "CommonName (Indicator)" and joins stops that share
     a key with " / ".

Usage:
  Place `Stops.csv` next to this script and run:
      python3 script/naptan.py

Output:
  core/core/src/main/resources/naptan.tsv
"""

import csv
from pathlib import Path

SCRIPT_DIR = Path(__file__).resolve().parent
OUTPUT = SCRIPT_DIR.parent / "core/core/src/main/resources/naptan.tsv"

KEYPAD = str.maketrans(
    "abcdefghijklmnopqrstuvwxyz",
    "22233344455566677778889999"
)

def to_itso_bcd(naptan_code: str) -> str:
    digits = naptan_code.strip().lower().translate(KEYPAD)
    return digits.zfill(8)

def convert_naptan_csv_to_tsv(csv_path: Path, tsv_path: Path) -> None:
    lookup = {}

    with open(csv_path, mode="r", encoding="utf-8-sig") as f:
        for row in csv.DictReader(f):
            naptan = row.get("NaptanCode", "").strip()
            name = row.get("CommonName", "").strip()
            status = row.get("Status", "").strip().lower()

            # Skip rail/unassigned rows without a NaptanCode, or inactive stops
            if not naptan or not name or (status and status != "active"):
                continue

            bcd_key = to_itso_bcd(naptan)
            if len(bcd_key) != 8 or not bcd_key.isdigit():
                continue

            # Optional: include the stop indicator (e.g. "Temple Meads Stn (T1)")
            indicator = row.get("Indicator", "").strip()
            display_name = f"{name} ({indicator})" if indicator else name

            if bcd_key not in lookup:
                lookup[bcd_key] = display_name
            elif display_name not in lookup[bcd_key].split(" / "):
                lookup[bcd_key] += f" / {display_name}"

    with open(tsv_path, mode="w", encoding="utf-8", newline="\n") as out:
        for key, value in sorted(lookup.items()):
            # Tabs and line breaks would corrupt the file format.
            out.write(f"{key}\t{' '.join(value.split())}\n")

    print(f"Saved {len(lookup)} entries to {tsv_path}")


if __name__ == "__main__":
    convert_naptan_csv_to_tsv(SCRIPT_DIR / "Stops.csv", OUTPUT)
