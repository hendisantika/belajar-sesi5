-- =====================================================================
-- Seed Chart of Accounts & periode akuntansi 2026
-- Periode Jan-Okt 2026 sudah CLOSED, Nov-Des 2026 OPEN
-- =====================================================================

INSERT INTO account (code, name, account_type, normal_balance, active)
VALUES ('1101', 'Kas', 'ASSET', 'DEBIT', TRUE),
       ('1102', 'Bank BCA', 'ASSET', 'DEBIT', TRUE),
       ('1201', 'Piutang Usaha', 'ASSET', 'DEBIT', TRUE),
       ('1301', 'Persediaan Barang', 'ASSET', 'DEBIT', TRUE),
       ('1501', 'Peralatan Kantor', 'ASSET', 'DEBIT', TRUE),
       ('1999', 'Kas Kecil Lama (ditutup)', 'ASSET', 'DEBIT', FALSE),
       ('2101', 'Utang Usaha', 'LIABILITY', 'CREDIT', TRUE),
       ('2201', 'Utang Pajak', 'LIABILITY', 'CREDIT', TRUE),
       ('3101', 'Modal Disetor', 'EQUITY', 'CREDIT', TRUE),
       ('4101', 'Pendapatan Penjualan', 'REVENUE', 'CREDIT', TRUE),
       ('4201', 'Pendapatan Jasa', 'REVENUE', 'CREDIT', TRUE),
       ('5101', 'Beban Gaji', 'EXPENSE', 'DEBIT', TRUE),
       ('5201', 'Beban Sewa', 'EXPENSE', 'DEBIT', TRUE),
       ('5301', 'Beban Listrik & Air', 'EXPENSE', 'DEBIT', TRUE),
       ('5401', 'Beban ATK', 'EXPENSE', 'DEBIT', TRUE);

INSERT INTO accounting_period (code, start_date, end_date, status, closed_by, closed_at)
SELECT to_char(m, 'YYYY-MM'),
       m::date,
       (m + INTERVAL '1 month - 1 day')::date,
       CASE WHEN m < DATE '2026-11-01' THEN 'CLOSED' ELSE 'OPEN' END,
       CASE WHEN m < DATE '2026-11-01' THEN 'controller' END,
       CASE WHEN m < DATE '2026-11-01' THEN (m + INTERVAL '1 month 5 days') END
FROM generate_series(DATE '2026-01-01', DATE '2026-12-01', INTERVAL '1 month') AS m;
