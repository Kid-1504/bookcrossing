CREATE TABLE exchange_transaction (
    id BIGSERIAL PRIMARY KEY,
    book_request_id BIGINT NOT NULL UNIQUE REFERENCES book_request(id),
    requested_book_id BIGINT NOT NULL REFERENCES book(id),
    offered_book_id BIGINT REFERENCES book(id),
    owner_id BIGINT NOT NULL REFERENCES app_user(id),
    requester_id BIGINT NOT NULL REFERENCES app_user(id),
    status VARCHAR(32) NOT NULL CHECK (
        status IN ('PENDING_CONFIRMATION', 'COMPLETED', 'CANCELLED', 'DISPUTED')
    ),
    owner_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    requester_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    deadline_at TIMESTAMP NOT NULL,
    cancellation_reason TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_exchange_transaction_owner ON exchange_transaction(owner_id);
CREATE INDEX idx_exchange_transaction_requester ON exchange_transaction(requester_id);
CREATE INDEX idx_exchange_transaction_status_deadline ON exchange_transaction(status, deadline_at);
