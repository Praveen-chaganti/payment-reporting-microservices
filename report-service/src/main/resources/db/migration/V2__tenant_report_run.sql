CREATE TABLE tenant_report_run (
  id BIGSERIAL PRIMARY KEY,
  tenant_id VARCHAR(100),
  template_name VARCHAR(255),
  triggered_by VARCHAR(255),
  output_format VARCHAR(20),
  status VARCHAR(50),
  started_at TIMESTAMP,
  completed_at TIMESTAMP
);
