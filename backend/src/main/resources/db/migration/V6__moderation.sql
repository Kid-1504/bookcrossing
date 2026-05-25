ALTER TABLE app_user
    ADD COLUMN role VARCHAR(32) NOT NULL DEFAULT 'USER'
        CHECK (role IN ('USER', 'MODERATOR', 'ADMIN'));

CREATE TABLE complaint (
    id BIGSERIAL PRIMARY KEY,
    reporter_id BIGINT NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    reported_user_id BIGINT REFERENCES app_user(id) ON DELETE SET NULL,
    exchange_transaction_id BIGINT REFERENCES exchange_transaction(id) ON DELETE SET NULL,
    status VARCHAR(32) NOT NULL CHECK (status IN ('OPEN', 'RESOLVED', 'DISMISSED')),
    description TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMP,
    resolution_note TEXT,
    resolved_by_id BIGINT REFERENCES app_user(id) ON DELETE SET NULL
);

CREATE INDEX idx_complaint_status ON complaint(status);
CREATE INDEX idx_complaint_transaction_id ON complaint(exchange_transaction_id);

CREATE TABLE moderator_audit_log (
    id BIGSERIAL PRIMARY KEY,
    moderator_id BIGINT NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    action VARCHAR(64) NOT NULL,
    entity_type VARCHAR(32) NOT NULL,
    entity_id BIGINT NOT NULL,
    reason TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_moderator_audit_moderator_id ON moderator_audit_log(moderator_id);
