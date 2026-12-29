import csv
import json

"""
NaPTAN CSV to ITSO BCD JSON Converter

Converts a UK Department for Transport (DfT) NaPTAN Stops CSV into a flat JSON
lookup dictionary keyed by 8-digit ITSO BCD-encoded NaPTAN codes.

How it works:
  1. Reads active stops with a valid 7- or 8-character `NaptanCode`.
  2. Folds letters onto a standard phone keypad (a-c -> 2 ... w-z -> 9) and
     left-pads with '0' to 8 digits to match ITSO TS 1000-2 BCD encoding.
  3. Formats stop names as "CommonName (Indicator)" and joins any keypad-folding
     collisions with " / ".

Usage:
  Place `Stops.csv` in the same directory and run:
      python3 convert_naptan.py

Output:
  Generates `naptan_itso_lookup.json`:
      {
        "04523278": "Stop Name (Bay A)"
      }
"""

KEYPAD = str.maketrans(
    "abcdefghijklmnopqrstuvwxyz",
    "22233344455566677778889999"
)

def to_itso_bcd(naptan_code: str) -> str:
    digits = naptan_code.strip().lower().translate(KEYPAD)
    return digits.zfill(8)

def convert_naptan_csv_to_json(csv_path: str, json_path: str) -> None:
    lookup = {}

    with open(csv_path, mode="r", encoding="utf-8-sig") as f:
        for row in csv.DictReader(f):
            naptan = row.get("NaptanCode", "").strip()
            name = row.get("CommonName", "").strip()
            status = row.get("Status", "").strip().lower()

            # Skip rail/unassigned rows without a NaptanCode, or inactive stops
            if not naptan or not name or (status and status != "active"):
                continue

            # Optional: include the stop indicator (e.g. "Temple Meads Stn (T1)")
            indicator = row.get("Indicator", "").strip()
            display_name = f"{name} ({indicator})" if indicator else name

            bcd_key = to_itso_bcd(naptan)

            if bcd_key not in lookup:
                lookup[bcd_key] = display_name
            elif display_name not in lookup[bcd_key].split(" / "):
                lookup[bcd_key] += f" / {display_name}"

    with open(json_path, mode="w", encoding="utf-8") as out:
        json.dump(dict(sorted(lookup.items())), out, indent=2, ensure_ascii=False)

    print(f"Saved {len(lookup)} entries to {json_path}")

if __name__ == "__main__":
    convert_naptan_csv_to_json("Stops.csv", "naptan_itso_lookup.json")
