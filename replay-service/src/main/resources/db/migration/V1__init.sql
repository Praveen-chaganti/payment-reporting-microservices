CREATE TABLE replay_approval_request (
  id BIGSERIAL PRIMARY KEY,
  dlq_message_id VARCHAR(255),
  source_file_id VARCHAR(255),
  requested_by VARCHAR(255),
  approver VARCHAR(255),
  target_parser_version VARCHAR(50),
  dry_run BOOLEAN NOT NULL DEFAULT FALSE,
  status VARCHAR(50),
  diff_summary_json TEXT,
  created_at TIMESTAMP,
  decided_at TIMESTAMP
);
CREATE TABLE replay_audit (
  id BIGSERIAL PRIMARY KEY,
  dlq_message_id VARCHAR(255),
  source_file_id VARCHAR(255),
  requested_by VARCHAR(255),
  approved_by VARCHAR(255),
  old_parser_version VARCHAR(50),
  new_parser_version VARCHAR(50),
  outcome VARCHAR(50),
  replay_result_json TEXT,
  created_at TIMESTAMP
);
