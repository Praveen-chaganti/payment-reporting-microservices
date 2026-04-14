CREATE TABLE IF NOT EXISTS payment_transaction (
    id BIGSERIAL PRIMARY KEY,
    source_file_id VARCHAR(100) NOT NULL,
    tenant_id VARCHAR(100) NOT NULL,
    batch_id VARCHAR(100),
    rail_type VARCHAR(50) NOT NULL,
    source_format VARCHAR(50) NOT NULL,
    account_number VARCHAR(100),
    reference_number VARCHAR(255),
    trace_number VARCHAR(255),
    transaction_code VARCHAR(50),
    transaction_description VARCHAR(255),
    amount NUMERIC(18,2),
    currency VARCHAR(10),
    debit_credit_flag VARCHAR(20),
    effective_date TIMESTAMP,
    posting_date TIMESTAMP,
    value_date TIMESTAMP,
    sender_name VARCHAR(255),
    receiver_name VARCHAR(255),
    status VARCHAR(50),
    exception_flag BOOLEAN DEFAULT FALSE,
    raw_payload_json TEXT,
    parser_version VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS source_file_error (
    id BIGSERIAL PRIMARY KEY,
    source_file_id VARCHAR(100) NOT NULL,
    line_number INTEGER,
    section_type VARCHAR(100),
    error_code VARCHAR(100),
    error_message VARCHAR(4000),
    severity VARCHAR(20),
    raw_line TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS parser_replay_audit (
    id BIGSERIAL PRIMARY KEY,
    source_file_id VARCHAR(100) NOT NULL,
    requested_by VARCHAR(255),
    requested_parser_version VARCHAR(100),
    dry_run BOOLEAN DEFAULT FALSE,
    status VARCHAR(50),
    message VARCHAR(4000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
