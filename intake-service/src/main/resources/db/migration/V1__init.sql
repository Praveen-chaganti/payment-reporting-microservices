CREATE TABLE source_file (
  id BIGSERIAL PRIMARY KEY,
  file_name VARCHAR(255) NOT NULL,
  file_type VARCHAR(30) NOT NULL,
  source_channel VARCHAR(50) NOT NULL,
  file_hash VARCHAR(128) NOT NULL,
  file_size BIGINT NOT NULL,
  uploaded_by VARCHAR(100),
  received_at TIMESTAMP NOT NULL,
  parser_version VARCHAR(50),
  processing_status VARCHAR(30) NOT NULL,
  error_count INT NOT NULL DEFAULT 0,
  raw_storage_path VARCHAR(500) NOT NULL,
  duplicate_flag BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE UNIQUE INDEX ux_source_file_hash ON source_file(file_hash);
