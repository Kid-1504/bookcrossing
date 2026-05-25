-- PENDING exchange must have offered book; finished/active deals may lose offered book on delete
ALTER TABLE book_request DROP CONSTRAINT IF EXISTS chk_book_request_receive_no_offered;
ALTER TABLE book_request ADD CONSTRAINT chk_book_request_receive_no_offered CHECK (
    (request_type = 'RECEIVE' AND offered_book_id IS NULL)
    OR (request_type = 'EXCHANGE' AND status = 'PENDING' AND offered_book_id IS NOT NULL)
    OR (request_type = 'EXCHANGE' AND status <> 'PENDING')
);
