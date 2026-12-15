-- A user can now be a borrower, a lender, or both (turned on in settings).
-- At login they pick one of them as the "mode" of the session.

CREATE TABLE user_account_types (
    user_id      UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    account_type VARCHAR(20) NOT NULL,

    PRIMARY KEY (user_id, account_type),
    CONSTRAINT ck_user_account_types_type CHECK (account_type IN ('BORROWER', 'LENDER'))
);

-- Everyone keeps the type they signed up with.
INSERT INTO user_account_types (user_id, account_type)
SELECT id, account_type FROM users;

ALTER TABLE users DROP COLUMN account_type;

-- The mode a refresh token was issued for, so /auth/refresh keeps it.
-- NULL: the user has both types and hasn't chosen yet.
ALTER TABLE refresh_tokens ADD COLUMN mode VARCHAR(20);
ALTER TABLE refresh_tokens ADD CONSTRAINT ck_refresh_tokens_mode CHECK (mode IN ('BORROWER', 'LENDER'));
