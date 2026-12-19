# APDU scripts

A script is a JSON array of steps. In the Script panel, **LOAD** opens a file
chooser, **RUN** executes every step in order, and **STEP** executes the
current step then advances to the next (wrapping back to the first after the
last). **RUN** and **STEP** stay disabled until a script has loaded. A
ready-made example lives at
[`app/desktop/appResources/common/data/script.json`](../app/desktop/appResources/common/data/script.json).

Every step accepts an optional `label` string. It appears in the Script
panel's **CURRENT** row and is written to the log as a comment when the step
runs.

| `type` | Fields | Effect |
| --- | --- | --- |
| `apdu` | `cla`, `ins`, `p1`, `p2` (one-byte hex strings), optional `data` (hex string), optional `le` (one-byte hex string) | send one APDU |
| `reset` | none | reset the card/reader |
| `readRecords` | exactly one of `fid` (hex string) or `sfi` (integer) | read all records of a file |
| `readBinary` | `fid` (hex string) | read a whole binary file |

All byte values are hex strings without `0x` (for example `3F00`); optional
fields may be omitted when they have no value, and whitespace inside `data` is
ignored.

```json
[
  { "type": "apdu", "label": "SELECT MF", "cla": "00", "ins": "A4", "p1": "00", "p2": "00", "data": "3F00", "le": "00" },
  { "type": "reset", "label": "Reset card" },
  { "type": "readRecords", "label": "Records by FID", "fid": "E000" },
  { "type": "readRecords", "label": "Records by SFI", "sfi": 1 },
  { "type": "readBinary", "label": "Read EF", "fid": "3F00" }
]
```

The simulated reader answers only a fixed set of test commands, so a
syntactically valid script may still return no data with it.

See also: [Stored APDUs](stored-apdus.md).
