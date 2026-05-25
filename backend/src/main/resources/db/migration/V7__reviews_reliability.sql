ALTER TABLE app_user
    ADD COLUMN reliability_finalized_count INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN reliability_problem_count INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN unreliable BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE exchange_transaction
    ADD COLUMN reliability_recorded BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE exchange_transaction
SET reliability_recorded = TRUE
WHERE status IN ('COMPLETED', 'CANCELLED', 'DISPUTED');

CREATE TABLE deal_review (
    id BIGSERIAL PRIMARY KEY,
    exchange_transaction_id BIGINT NOT NULL REFERENCES exchange_transaction(id) ON DELETE CASCADE,
    reviewer_id BIGINT NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    reviewee_id BIGINT NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    rating INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_deal_review_per_reviewer UNIQUE (exchange_transaction_id, reviewer_id)
);

CREATE INDEX idx_deal_review_reviewee_id ON deal_review(reviewee_id);
CREATE INDEX idx_deal_review_transaction_id ON deal_review(exchange_transaction_id);
