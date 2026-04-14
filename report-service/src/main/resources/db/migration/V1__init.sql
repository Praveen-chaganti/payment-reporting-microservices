CREATE TABLE report_template (
  id BIGSERIAL PRIMARY KEY,
  template_name VARCHAR(255) NOT NULL,
  report_type VARCHAR(100) NOT NULL,
  layout_config_json TEXT NOT NULL,
  filter_config_json TEXT NOT NULL,
  branding_config_json TEXT NOT NULL,
  version INT NOT NULL DEFAULT 1,
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_by VARCHAR(100) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE report_run (
  id BIGSERIAL PRIMARY KEY,
  template_id BIGINT NOT NULL,
  run_type VARCHAR(50) NOT NULL,
  triggered_by VARCHAR(100) NOT NULL,
  requested_filters_json TEXT NOT NULL,
  output_format VARCHAR(20) NOT NULL,
  generated_file_path VARCHAR(500),
  started_at TIMESTAMP NOT NULL,
  completed_at TIMESTAMP,
  status VARCHAR(30) NOT NULL,
  error_message TEXT
);
CREATE TABLE report_schedule (
  id BIGSERIAL PRIMARY KEY,
  template_id BIGINT NOT NULL,
  cron_expression VARCHAR(100) NOT NULL,
  timezone VARCHAR(80) NOT NULL,
  recipient_config_json TEXT NOT NULL,
  output_format VARCHAR(20) NOT NULL,
  active_flag BOOLEAN NOT NULL DEFAULT TRUE,
  last_run_at TIMESTAMP,
  next_run_at TIMESTAMP
);
CREATE TABLE audit_log (
  id BIGSERIAL PRIMARY KEY,
  event_type VARCHAR(100) NOT NULL,
  actor VARCHAR(100) NOT NULL,
  entity_type VARCHAR(100) NOT NULL,
  entity_id VARCHAR(100) NOT NULL,
  old_value_json TEXT,
  new_value_json TEXT,
  created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
