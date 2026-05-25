-- Allow COMPLETED status and fix stale ACCEPTED rows after finished deals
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
