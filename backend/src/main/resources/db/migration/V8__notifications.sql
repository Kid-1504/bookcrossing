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
