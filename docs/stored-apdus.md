# Setting up your own stored APDUs

Stored APDUs are your personal library of commands. Pick one from the **STORED**
dropdown in the APDU panel and it fills in the builder (CLA, INS, P1, P2, data
and LE), ready to review and send with **SEND APDU**. If you find yourself
retyping the same commands, this is how to save them.

## 1. Create your file

Kard Workbench ships with a few examples, but you add your own in a file in your
home folder:

```
~/.kardworkbench/apdu.json
```

If that file exists, the app uses it **instead of** the bundled list, not
alongside it. To keep the examples, start from a copy of the
[bundled file](../app/desktop/appResources/common/data/apdu.json) and add to it.

```sh
mkdir -p ~/.kardworkbench
curl -o ~/.kardworkbench/apdu.json \
  https://raw.githubusercontent.com/StuartyBoarder/kard-workbench/main/app/desktop/appResources/common/data/apdu.json
```

The file is read once at startup, so **restart the app** after every change.

## 2. Add your commands

The file is a JSON array with one object per command:

```json
[
  { "name": "GET CHALLENGE", "cla": "00", "ins": "84", "p1": "00", "p2": "00", "le": "08" }
]
```

| Field | Required | Notes |
| --- | --- | --- |
| `name` | yes | the label shown in the dropdown |
| `cla`, `ins`, `p1`, `p2` | yes | one byte each, as two hex digits |
| `data` | no | the command data, as a hex string |
| `le` | no | the expected response length, as one byte of hex |
| `lc` | no | accepted but ignored; the length is worked out from `data` |

Hex values are written **without `0x`** (`"A4"`, not `"0xA4"`), and whitespace
inside `data` is ignored, so `"A0 00 00 02 16"` is fine and easier to read.

## Examples

Selecting an application by its AID. `data` carries the AID, and `lc` is
optional because the app derives it:

```json
{ "name": "SELECT (ITSO AID)", "cla": "00", "ins": "A4", "p1": "04", "p2": "00", "data": "A0000002164954534F2D31", "le": "00" }
```

Selecting by file ID, then reading a record:

```json
{ "name": "SELECT EF 0006", "cla": "00", "ins": "A4", "p1": "00", "p2": "00", "data": "0006", "le": "00" },
{ "name": "READ RECORD 1", "cla": "00", "ins": "B2", "p1": "01", "p2": "04", "le": "00" }
```

A command with no data, which just leaves `data` out:

```json
{ "name": "GET RESPONSE", "cla": "00", "ins": "C0", "p1": "00", "p2": "00", "le": "00" }
```

## Tips

- **Prototype first.** Build the command in the APDU panel, check the **PREVIEW**
  line and the response in the live log, then copy the fields into your file.
- **Name things clearly.** The dropdown only shows `name`, so put the card or
  application in it, such as `SELECT (ITSO AID)`.
- **Stored APDUs fill the builder and don't send.** You can adjust any field
  before pressing **SEND APDU**, so use them as starting points.
- **Want a whole sequence?** Use an [APDU script](scripts.md) instead.

## Troubleshooting

| What you see | Likely cause |
| --- | --- |
| The dropdown is empty | The file is missing or empty, or it contains invalid JSON |
| A warning in the notification stack | The JSON didn't parse. The exact error is in the live log, so look for a missing comma or bracket |
| Your changes don't appear | The app only reads the file at startup, so restart it |
| The bundled examples disappeared | Your file replaces them, so copy the bundled entries across |
| A command fails with a bad status word | Check your hex digits: each byte must be exactly two characters |
