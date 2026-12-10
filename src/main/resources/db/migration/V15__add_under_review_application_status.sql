-- A lender can mark an application as UNDER_REVIEW before approving or rejecting it.
ALTER TABLE loan_applications DROP CONSTRAINT ck_applications_status;
ALTER TABLE loan_applications ADD CONSTRAINT ck_applications_status
    CHECK (status IN ('SUBMITTED','UNDER_REVIEW','APPROVED','REJECTED','WITHDRAWN'));
