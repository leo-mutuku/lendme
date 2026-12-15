-- Payments happen outside LendMe (M-Pesa, bank transfer or cash); members record the receipt.
-- Loans and repayments made before this version have no receipt (NULL).

ALTER TABLE loans ADD COLUMN disbursement_method    VARCHAR(20);
ALTER TABLE loans ADD COLUMN disbursement_reference VARCHAR(30);
ALTER TABLE loans ADD CONSTRAINT ck_loans_disbursement_method
    CHECK (disbursement_method IN ('MPESA', 'BANK_TRANSFER', 'CASH'));
ALTER TABLE loans ADD CONSTRAINT uk_loans_disbursement_receipt
    UNIQUE (disbursement_method, disbursement_reference);

ALTER TABLE repayments ADD COLUMN payment_method    VARCHAR(20);
ALTER TABLE repayments ADD COLUMN payment_reference VARCHAR(30);
ALTER TABLE repayments ADD CONSTRAINT ck_repayments_payment_method
    CHECK (payment_method IN ('MPESA', 'BANK_TRANSFER', 'CASH'));
ALTER TABLE repayments ADD CONSTRAINT uk_repayments_receipt
    UNIQUE (payment_method, payment_reference);
