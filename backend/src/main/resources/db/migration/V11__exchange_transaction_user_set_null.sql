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
