CREATE TABLE book_request (
    id BIGSERIAL PRIMARY KEY,
    requested_book_id BIGINT NOT NULL REFERENCES book(id) ON DELETE CASCADE,
    requester_id BIGINT NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    request_type VARCHAR(32) NOT NULL CHECK (request_type IN ('RECEIVE', 'EXCHANGE')),
    offered_book_id BIGINT REFERENCES book(id) ON DELETE SET NULL,
    status VARCHAR(32) NOT NULL CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'EXPIRED', 'CANCELLED')),
    rejection_reason TEXT,
    cancellation_reason TEXT,
    cancelled_by_user_id BIGINT REFERENCES app_user(id) ON DELETE SET NULL,
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_book_request_receive_no_offered CHECK (
        (request_type = 'RECEIVE' AND offered_book_id IS NULL)
        OR (request_type = 'EXCHANGE' AND offered_book_id IS NOT NULL)
    )
);

CREATE UNIQUE INDEX uq_book_request_one_pending_per_pair
    ON book_request (requester_id, requested_book_id)
    WHERE status = 'PENDING';

CREATE INDEX idx_book_request_requested_book ON book_request(requested_book_id);
CREATE INDEX idx_book_request_requester ON book_request(requester_id);
CREATE INDEX idx_book_request_status_expires ON book_request(status, expires_at);
