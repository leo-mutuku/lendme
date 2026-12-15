-- V12 used DEFAULT 'BORROWER' only to fill in existing rows. New users must
-- choose their account type at registration, so the database should not pick one for them.
ALTER TABLE users ALTER COLUMN account_type DROP DEFAULT;

-- Users created before V12 have no ID number yet (id_number stays nullable for them);
-- every new registration must provide one (enforced by User and NationalId).
COMMENT ON COLUMN users.id_number IS 'Kenyan national ID (7-8 digits). NULL only for users created before V12.';
