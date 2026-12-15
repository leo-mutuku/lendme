-- Accept the status counted as awaiting a decision on the dashboards.
ALTER TABLE loan_applications DROP CONSTRAINT ck_applications_status;
ALTER TABLE loan_applications ADD CONSTRAINT ck_applications_status
    CHECK (status IN ('SUBMITTED','UNDER_REVIEW','APPROVED','REJECTED','WITHDRAWN'));
