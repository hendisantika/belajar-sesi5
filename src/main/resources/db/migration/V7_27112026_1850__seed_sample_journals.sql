-- =====================================================================
-- Seed sampel jurnal untuk hands-on Sesi 5
--   00001-00004 : POSTED (sudah masuk buku besar)
--   00005       : APPROVED, siap diposting
--   00006       : DRAFT
--   00007       : APPROVED tapi tanggal di periode CLOSED  -> posting DITOLAK
--   00008       : APPROVED tapi memakai akun nonaktif     -> posting DITOLAK
-- =====================================================================

INSERT INTO journal_entry (id, journal_number, journal_date, description, status,
                           created_by, created_at, approved_by, approved_at, posted_by, posted_at)
VALUES (1, 'JV-202610-00001', DATE '2026-10-01', 'Setoran modal awal pemilik', 'POSTED',
        'accountant1', TIMESTAMPTZ '2026-10-01 09:00+07', 'approver1', TIMESTAMPTZ '2026-10-01 10:00+07',
        'approver1', TIMESTAMPTZ '2026-10-01 10:05+07'),
       (2, 'JV-202611-00002', DATE '2026-11-02', 'Penarikan tunai dari bank untuk kas operasional', 'POSTED',
        'accountant1', TIMESTAMPTZ '2026-11-02 09:00+07', 'approver1', TIMESTAMPTZ '2026-11-02 10:00+07',
        'approver1', TIMESTAMPTZ '2026-11-02 10:05+07'),
       (3, 'JV-202611-00003', DATE '2026-11-05', 'Penjualan tunai toko', 'POSTED',
        'accountant1', TIMESTAMPTZ '2026-11-05 15:00+07', 'approver1', TIMESTAMPTZ '2026-11-05 16:00+07',
        'approver1', TIMESTAMPTZ '2026-11-05 16:05+07'),
       (4, 'JV-202611-00004', DATE '2026-11-10', 'Pembayaran sewa kantor November', 'POSTED',
        'accountant1', TIMESTAMPTZ '2026-11-10 09:00+07', 'approver1', TIMESTAMPTZ '2026-11-10 11:00+07',
        'approver1', TIMESTAMPTZ '2026-11-10 11:05+07');

INSERT INTO journal_entry (id, journal_number, journal_date, description, status,
                           created_by, created_at, approved_by, approved_at)
VALUES (5, 'JV-202611-00005', DATE '2026-11-20', 'Pembayaran gaji karyawan November', 'APPROVED',
        'accountant1', TIMESTAMPTZ '2026-11-20 09:00+07', 'approver1', TIMESTAMPTZ '2026-11-20 13:00+07'),
       (7, 'JV-202610-00007', DATE '2026-10-30', 'Pembelian ATK (terlambat dicatat)', 'APPROVED',
        'accountant1', TIMESTAMPTZ '2026-11-21 09:00+07', 'approver1', TIMESTAMPTZ '2026-11-21 10:00+07'),
       (8, 'JV-202611-00008', DATE '2026-11-15', 'Pengeluaran dari kas kecil lama', 'APPROVED',
        'accountant1', TIMESTAMPTZ '2026-11-22 09:00+07', 'approver1', TIMESTAMPTZ '2026-11-22 10:00+07');

INSERT INTO journal_entry (id, journal_number, journal_date, description, status, created_by, created_at)
VALUES (6, 'JV-202611-00006', DATE '2026-11-25', 'Pembayaran listrik & air November', 'DRAFT',
        'accountant1', TIMESTAMPTZ '2026-11-25 09:00+07');

SELECT setval('journal_entry_id_seq', (SELECT max(id) FROM journal_entry));
SELECT setval('journal_number_seq', 8);

INSERT INTO journal_line (journal_id, line_no, account_id, description, debit, credit)
SELECT v.journal_id, v.line_no, a.id, v.description, v.debit, v.credit
FROM (VALUES (1, 1, '1102', 'Setoran modal ke rekening BCA', 100000000.00, 0.00),
             (1, 2, '3101', 'Modal disetor pemilik', 0.00, 100000000.00),
             (2, 1, '1101', 'Kas operasional', 10000000.00, 0.00),
             (2, 2, '1102', 'Penarikan tunai', 0.00, 10000000.00),
             (3, 1, '1101', 'Penerimaan penjualan tunai', 15000000.00, 0.00),
             (3, 2, '4101', 'Penjualan tunai', 0.00, 15000000.00),
             (4, 1, '5201', 'Sewa kantor November', 5000000.00, 0.00),
             (4, 2, '1101', 'Bayar sewa tunai', 0.00, 5000000.00),
             (5, 1, '5101', 'Gaji November', 8000000.00, 0.00),
             (5, 2, '1102', 'Transfer gaji', 0.00, 8000000.00),
             (6, 1, '5301', 'Tagihan PLN & PDAM', 750000.00, 0.00),
             (6, 2, '1101', 'Bayar tunai', 0.00, 750000.00),
             (7, 1, '5401', 'ATK Oktober', 500000.00, 0.00),
             (7, 2, '1101', 'Bayar tunai', 0.00, 500000.00),
             (8, 1, '5401', 'ATK dari kas kecil lama', 200000.00, 0.00),
             (8, 2, '1999', 'Kas kecil lama', 0.00, 200000.00))
         AS v(journal_id, line_no, account_code, description, debit, credit)
         JOIN account a ON a.code = v.account_code;

-- Buku besar untuk jurnal yang sudah POSTED
INSERT INTO ledger_entry (journal_id, journal_line_id, account_id, posting_date, description, debit, credit, created_at)
SELECT l.journal_id, l.id, l.account_id, j.journal_date, coalesce(l.description, j.description),
       l.debit, l.credit, j.posted_at
FROM journal_line l
         JOIN journal_entry j ON j.id = l.journal_id
WHERE j.status = 'POSTED'
ORDER BY j.journal_date, l.journal_id, l.line_no;

INSERT INTO audit_event (event_type, entity_type, entity_id, actor, detail, occurred_at)
SELECT 'JOURNAL_POSTED', 'JOURNAL_ENTRY', id, posted_by, 'Seed data ' || journal_number, posted_at
FROM journal_entry
WHERE status = 'POSTED';
