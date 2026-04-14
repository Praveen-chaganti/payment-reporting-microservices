# Parser Validation Samples

Use these files to validate the current supported parser rails end to end:

- `sample-validation.ach`
  - ACH/NACHA file with one entry and one addenda record
  - exercises `payment_transaction`, `ach_batch_detail`, and `ach_addenda_record`

- `sample-wire.json`
  - single WIRE message
  - exercises `payment_transaction` and `wire_payment_detail`

- `sample-rtp.json`
  - RTP array with two messages
  - exercises `payment_transaction` and `rtp_payment_detail`

Suggested declared types:

- ACH: `NACHA`
- WIRE: `WIRE`
- RTP: `RTP`
