ALTER TABLE users ADD COLUMN id_number VARCHAR(8);
ALTER TABLE users ADD CONSTRAINT uk_users_id_number UNIQUE (id_number);

ALTER TABLE users ADD COLUMN account_type VARCHAR(20) NOT NULL DEFAULT 'BORROWER';
ALTER TABLE users ADD CONSTRAINT ck_users_account_type CHECK (account_type IN ('BORROWER', 'LENDER'));