# Mapping to uploaded architecture

Based on the uploaded Payments Reporting Platform Architecture PDF, this repo implements:

- **Upload / SFTP / API** → gateway + intake upload API, SFTP-ready intake boundary
- **File Intake Layer** → checksum, metadata, duplicate detection, S3 raw storage
- **Validation & Routing** → file type detection and Kafka event routing
- **BAIParser / ACHParser / RTP/Wire Parsers** → strategy-based parser module
- **Canonical Payment Model** → `payment_transaction` table and shared canonical DTO
- **Enrichment / Rules Layer** → code mapping, debit/credit normalization, fresh-data flag, exception flag
- **Report Engine** → format-specific generators and report runs
- **Search / Explorer UI** → React file monitor and report history starter screens
- **Scheduler** → report service prepared for Quartz expansion
- **Delivery & Audit Layer** → S3 report delivery and audit log repository
- **Masking + Entitlements (RBAC)** → JWT roles, account entitlements, account masking by role
