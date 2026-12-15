-- Login now needs an emailed one-time code after the password (two-factor login).
ALTER TABLE otp_codes DROP CONSTRAINT ck_otp_codes_purpose;
ALTER TABLE otp_codes ADD CONSTRAINT ck_otp_codes_purpose
    CHECK (purpose IN ('EMAIL_VERIFICATION', 'PASSWORD_RESET', 'LOGIN'));
