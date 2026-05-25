

BEGIN;

CREATE TABLE app_user (
    id BIGSERIAL PRIMARY KEY,
    family_name VARCHAR(120) NOT NULL,
    first_name VARCHAR(120) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    city VARCHAR(120) NOT NULL,
    rating INTEGER NOT NULL DEFAULT 5 CHECK (rating BETWEEN 1 AND 5),
    total_exchanges INTEGER NOT NULL DEFAULT 0,
    is_blocked BOOLEAN NOT NULL DEFAULT FALSE,
    reg_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE auth_token (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    access_token VARCHAR(128) NOT NULL UNIQUE,
    refresh_token VARCHAR(128) NOT NULL UNIQUE,
    access_expires_at TIMESTAMP NOT NULL,
    refresh_expires_at TIMESTAMP NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_auth_token_user_id ON auth_token(user_id);


CREATE TABLE book (
    id BIGSERIAL PRIMARY KEY,
    owner_id BIGINT NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL,
    author VARCHAR(255) NOT NULL,
    description TEXT,
    book_condition VARCHAR(32) NOT NULL CHECK (book_condition IN ('NEW', 'LIKE_NEW', 'GOOD', 'FAIR', 'WORN')),
    offer_type VARCHAR(32) NOT NULL CHECK (offer_type IN ('GIVE_AWAY', 'EXCHANGE')),
    status VARCHAR(32) NOT NULL CHECK (status IN ('AVAILABLE', 'UNAVAILABLE')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_book_owner_id ON book(owner_id);
CREATE INDEX idx_book_status ON book(status);
CREATE INDEX idx_book_offer_type ON book(offer_type);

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

CREATE TABLE app_notification (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    notification_type VARCHAR(64) NOT NULL,
    title VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    reference_type VARCHAR(32),
    reference_id BIGINT,
    read_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_app_notification_user_id ON app_notification(user_id);
CREATE INDEX idx_app_notification_user_unread ON app_notification(user_id) WHERE read_at IS NULL;
CREATE INDEX idx_app_notification_created_at ON app_notification(created_at DESC);


ALTER TABLE book ADD COLUMN cover_image_path VARCHAR(512);


ALTER TABLE book_request DROP CONSTRAINT IF EXISTS book_request_status_check;
ALTER TABLE book_request ADD CONSTRAINT book_request_status_check
    CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'EXPIRED', 'CANCELLED', 'COMPLETED'));

UPDATE book_request br
SET status = 'COMPLETED', updated_at = CURRENT_TIMESTAMP
FROM exchange_transaction et
WHERE et.book_request_id = br.id
  AND br.status = 'ACCEPTED'
  AND et.status = 'COMPLETED';

UPDATE book_request br
SET status = 'CANCELLED', updated_at = CURRENT_TIMESTAMP
FROM exchange_transaction et
WHERE et.book_request_id = br.id
  AND br.status = 'ACCEPTED'
  AND et.status = 'CANCELLED';


ALTER TABLE exchange_transaction DROP CONSTRAINT IF EXISTS exchange_transaction_owner_id_fkey;
ALTER TABLE exchange_transaction DROP CONSTRAINT IF EXISTS exchange_transaction_requester_id_fkey;

ALTER TABLE exchange_transaction ALTER COLUMN owner_id DROP NOT NULL;
ALTER TABLE exchange_transaction ALTER COLUMN requester_id DROP NOT NULL;

ALTER TABLE exchange_transaction
    ADD CONSTRAINT exchange_transaction_owner_id_fkey
        FOREIGN KEY (owner_id) REFERENCES app_user(id) ON DELETE SET NULL;

ALTER TABLE exchange_transaction
    ADD CONSTRAINT exchange_transaction_requester_id_fkey
        FOREIGN KEY (requester_id) REFERENCES app_user(id) ON DELETE SET NULL;

ALTER TABLE book_request DROP CONSTRAINT IF EXISTS chk_book_request_receive_no_offered;
ALTER TABLE book_request ADD CONSTRAINT chk_book_request_receive_no_offered CHECK (
    (request_type = 'RECEIVE' AND offered_book_id IS NULL)
    OR (request_type = 'EXCHANGE' AND offered_book_id IS NOT NULL)
    OR (
        request_type = 'EXCHANGE'
        AND status IN ('COMPLETED', 'CANCELLED', 'REJECTED', 'EXPIRED')
        AND offered_book_id IS NULL
    )
);

ALTER TABLE exchange_transaction DROP CONSTRAINT IF EXISTS exchange_transaction_book_request_id_fkey;
ALTER TABLE exchange_transaction ADD CONSTRAINT exchange_transaction_book_request_id_fkey
    FOREIGN KEY (book_request_id) REFERENCES book_request(id) ON DELETE CASCADE;

ALTER TABLE exchange_transaction DROP CONSTRAINT IF EXISTS exchange_transaction_requested_book_id_fkey;
ALTER TABLE exchange_transaction ALTER COLUMN requested_book_id DROP NOT NULL;
ALTER TABLE exchange_transaction ADD CONSTRAINT exchange_transaction_requested_book_id_fkey
    FOREIGN KEY (requested_book_id) REFERENCES book(id) ON DELETE SET NULL;

ALTER TABLE exchange_transaction DROP CONSTRAINT IF EXISTS exchange_transaction_offered_book_id_fkey;
ALTER TABLE exchange_transaction ADD CONSTRAINT exchange_transaction_offered_book_id_fkey
    FOREIGN KEY (offered_book_id) REFERENCES book(id) ON DELETE SET NULL;

ALTER TABLE book_request DROP CONSTRAINT IF EXISTS chk_book_request_receive_no_offered;
ALTER TABLE book_request ADD CONSTRAINT chk_book_request_receive_no_offered CHECK (
    (request_type = 'RECEIVE' AND offered_book_id IS NULL)
    OR (request_type = 'EXCHANGE' AND status = 'PENDING' AND offered_book_id IS NOT NULL)
    OR (request_type = 'EXCHANGE' AND status <> 'PENDING')
);

CREATE TABLE IF NOT EXISTS flyway_schema_history (
    installed_rank INTEGER NOT NULL,
    version VARCHAR(50),
    description VARCHAR(200) NOT NULL,
    type VARCHAR(20) NOT NULL,
    script VARCHAR(1000) NOT NULL,
    checksum INTEGER,
    installed_by VARCHAR(100) NOT NULL,
    installed_on TIMESTAMP NOT NULL DEFAULT now(),
    execution_time INTEGER NOT NULL,
    success BOOLEAN NOT NULL,
    CONSTRAINT flyway_schema_history_pk PRIMARY KEY (installed_rank)
);

INSERT INTO flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, installed_on, execution_time, success) VALUES (1, '1', 'baseline', 'SQL', 'V1__baseline.sql', -358685950, 'course_work', '2026-05-23 16:27:44', 0, TRUE);
INSERT INTO flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, installed_on, execution_time, success) VALUES (2, '2', 'identity profile', 'SQL', 'V2__identity_profile.sql', -1179336488, 'course_work', '2026-05-23 16:27:44', 0, TRUE);
INSERT INTO flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, installed_on, execution_time, success) VALUES (3, '3', 'books', 'SQL', 'V3__books.sql', 182763149, 'course_work', '2026-05-23 16:27:44', 0, TRUE);
INSERT INTO flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, installed_on, execution_time, success) VALUES (4, '4', 'book requests', 'SQL', 'V4__book_requests.sql', 41513351, 'course_work', '2026-05-23 16:27:44', 0, TRUE);
INSERT INTO flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, installed_on, execution_time, success) VALUES (5, '5', 'exchange transactions', 'SQL', 'V5__exchange_transactions.sql', 1729155232, 'course_work', '2026-05-23 16:27:44', 0, TRUE);
INSERT INTO flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, installed_on, execution_time, success) VALUES (6, '6', 'moderation', 'SQL', 'V6__moderation.sql', -1154949532, 'course_work', '2026-05-23 16:27:44', 0, TRUE);
INSERT INTO flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, installed_on, execution_time, success) VALUES (7, '7', 'reviews reliability', 'SQL', 'V7__reviews_reliability.sql', 1873408344, 'course_work', '2026-05-23 16:27:44', 0, TRUE);
INSERT INTO flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, installed_on, execution_time, success) VALUES (8, '8', 'notifications', 'SQL', 'V8__notifications.sql', 1442042112, 'course_work', '2026-05-23 16:27:44', 0, TRUE);
INSERT INTO flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, installed_on, execution_time, success) VALUES (9, '9', 'book cover image', 'SQL', 'V9__book_cover_image.sql', -2046470051, 'course_work', '2026-05-23 16:27:44', 0, TRUE);
INSERT INTO flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, installed_on, execution_time, success) VALUES (10, '10', 'book request completed status', 'SQL', 'V10__book_request_completed_status.sql', -1283063987, 'course_work', '2026-05-23 16:27:44', 0, TRUE);
INSERT INTO flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, installed_on, execution_time, success) VALUES (11, '11', 'exchange transaction user set null', 'SQL', 'V11__exchange_transaction_user_set_null.sql', -2000242060, 'course_work', '2026-05-23 16:27:44', 0, TRUE);
INSERT INTO flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, installed_on, execution_time, success) VALUES (12, '12', 'fix delete cascade constraints', 'SQL', 'V12__fix_delete_cascade_constraints.sql', -774059559, 'course_work', '2026-05-23 16:27:44', 0, TRUE);
INSERT INTO flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, installed_on, execution_time, success) VALUES (13, '13', 'book request exchange constraint fix', 'SQL', 'V13__book_request_exchange_constraint_fix.sql', 1844189071, 'course_work', '2026-05-23 16:27:44', 0, TRUE);

COMMIT;
