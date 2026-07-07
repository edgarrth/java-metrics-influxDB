INSERT INTO merchants (merchant_id, legal_name, mcc, country, active)
VALUES
    ('mrc_axiz_market', 'Axiz Market S.A.C.', '5399', 'PE', TRUE),
    ('mrc_axiz_payroll', 'Axiz Payroll Services S.A.C.', '7399', 'PE', TRUE),
    ('mrc_axiz_testing', 'Axiz Sandbox Merchant', '5734', 'PE', TRUE)
ON CONFLICT (merchant_id) DO UPDATE SET
    legal_name = EXCLUDED.legal_name,
    mcc = EXCLUDED.mcc,
    country = EXCLUDED.country,
    active = EXCLUDED.active;
