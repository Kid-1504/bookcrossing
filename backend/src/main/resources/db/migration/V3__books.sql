-- Book listing (single physical copy per row); owner references app_user.city for catalog filters.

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
