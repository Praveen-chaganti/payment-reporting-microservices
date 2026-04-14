CREATE TABLE IF NOT EXISTS ach_batch_detail (
    id BIGSERIAL PRIMARY KEY,
    source_file_id VARCHAR(100) NOT NULL,
    batch_number VARCHAR(20) NOT NULL,
    service_class_code VARCHAR(10),
    company_name VARCHAR(255),
    company_discretionary_data VARCHAR(255),
    company_identification VARCHAR(50),
    standard_entry_class_code VARCHAR(10),
    company_entry_description VARCHAR(255),
    company_descriptive_date VARCHAR(50),
    effective_entry_date DATE,
    settlement_date_julian VARCHAR(10),
    originator_status_code VARCHAR(10),
    originating_dfi_identification VARCHAR(20),
    batch_control_total_debit NUMERIC(18,2),
    batch_control_total_credit NUMERIC(18,2),
    entry_addenda_count INTEGER,
    message_authentication_code VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_ach_batch_detail_source_batch UNIQUE (source_file_id, batch_number)
);

CREATE TABLE IF NOT EXISTS ach_addenda_record (
    id BIGSERIAL PRIMARY KEY,
    payment_transaction_id BIGINT NOT NULL,
    source_file_id VARCHAR(100) NOT NULL,
    batch_number VARCHAR(20),
    addenda_type_code VARCHAR(10),
    addenda_sequence_number INTEGER,
    entry_detail_sequence_number VARCHAR(20),
    payment_related_information TEXT,
    raw_record TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ach_addenda_tx FOREIGN KEY (payment_transaction_id) REFERENCES payment_transaction(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS wire_payment_detail (
    id BIGSERIAL PRIMARY KEY,
    payment_transaction_id BIGINT NOT NULL,
    wire_type VARCHAR(50),
    message_id VARCHAR(255),
    imad VARCHAR(100),
    omad VARCHAR(100),
    sender_bank_id VARCHAR(100),
    receiver_bank_id VARCHAR(100),
    originator_name VARCHAR(255),
    originator_account VARCHAR(100),
    beneficiary_name VARCHAR(255),
    beneficiary_account VARCHAR(100),
    business_function_code VARCHAR(50),
    message_status VARCHAR(50),
    raw_message_json TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_wire_payment_tx FOREIGN KEY (payment_transaction_id) REFERENCES payment_transaction(id) ON DELETE CASCADE,
    CONSTRAINT uk_wire_payment_tx UNIQUE (payment_transaction_id)
);

CREATE TABLE IF NOT EXISTS rtp_payment_detail (
    id BIGSERIAL PRIMARY KEY,
    payment_transaction_id BIGINT NOT NULL,
    message_id VARCHAR(255),
    end_to_end_id VARCHAR(255),
    request_for_payment_id VARCHAR(255),
    debtor_name VARCHAR(255),
    debtor_account VARCHAR(100),
    creditor_name VARCHAR(255),
    creditor_account VARCHAR(100),
    remittance_information TEXT,
    clearing_system_reference VARCHAR(255),
    settlement_method VARCHAR(50),
    message_status VARCHAR(50),
    raw_message_json TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_rtp_payment_tx FOREIGN KEY (payment_transaction_id) REFERENCES payment_transaction(id) ON DELETE CASCADE,
    CONSTRAINT uk_rtp_payment_tx UNIQUE (payment_transaction_id)
);

CREATE INDEX IF NOT EXISTS idx_ach_batch_detail_source_file_id ON ach_batch_detail(source_file_id);
CREATE INDEX IF NOT EXISTS idx_ach_addenda_record_payment_transaction_id ON ach_addenda_record(payment_transaction_id);
CREATE INDEX IF NOT EXISTS idx_ach_addenda_record_source_file_id ON ach_addenda_record(source_file_id);
CREATE INDEX IF NOT EXISTS idx_wire_payment_detail_message_id ON wire_payment_detail(message_id);
CREATE INDEX IF NOT EXISTS idx_rtp_payment_detail_message_id ON rtp_payment_detail(message_id);
