-- EXCHANGE with completed/cancelled deal may clear offered_book when book is deleted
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

-- Removing request removes linked transaction (user/book cascade)
ALTER TABLE exchange_transaction DROP CONSTRAINT IF EXISTS exchange_transaction_book_request_id_fkey;
ALTER TABLE exchange_transaction ADD CONSTRAINT exchange_transaction_book_request_id_fkey
    FOREIGN KEY (book_request_id) REFERENCES book_request(id) ON DELETE CASCADE;

-- Keep transaction row when physical book row is deleted
ALTER TABLE exchange_transaction DROP CONSTRAINT IF EXISTS exchange_transaction_requested_book_id_fkey;
ALTER TABLE exchange_transaction ALTER COLUMN requested_book_id DROP NOT NULL;
ALTER TABLE exchange_transaction ADD CONSTRAINT exchange_transaction_requested_book_id_fkey
    FOREIGN KEY (requested_book_id) REFERENCES book(id) ON DELETE SET NULL;

ALTER TABLE exchange_transaction DROP CONSTRAINT IF EXISTS exchange_transaction_offered_book_id_fkey;
ALTER TABLE exchange_transaction ADD CONSTRAINT exchange_transaction_offered_book_id_fkey
    FOREIGN KEY (offered_book_id) REFERENCES book(id) ON DELETE SET NULL;
