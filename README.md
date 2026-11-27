# belajar-sesi5 — Journal Posting & General Ledger Workflow

Implementasi use case **Enterprise Java & Spring Boot Engineering – Modul 02 – Sesi 5**
(lihat `Sesi 05 - Journal Posting & General Ledger Workflow.pptx`):

- Lifecycle jurnal `DRAFT → APPROVED → POSTED → REVERSED` dengan transition policy terpusat
  (`APPROVED → DRAFT` diizinkan untuk revisi).
- Posting endpoint dengan `SELECT … FOR UPDATE` yang menolak jurnal tidak seimbang, akun nonaktif,
  periode terkunci, tanggal di masa depan, dan status yang bukan `APPROVED`.
- General Ledger per akun/periode dengan saldo awal dan saldo berjalan (`SUM() OVER`).
- Jurnal `POSTED` bersifat immutable. Koreksi dilakukan lewat **reversal entry** yang mereferensikan
  jurnal asal (`reversalOf`), dan setiap langkah tercatat di audit trail.
- Posting dan reversal bersifat **idempotent** lewat header `Idempotency-Key` dengan unique constraint
  di PostgreSQL. Status domain juga mencegah jurnal yang sama diposting dua kali.

## Tech stack

Java 25 · Spring Boot 4.2 (Web MVC, Data JPA, Validation, Actuator) · PostgreSQL 17 · Flyway ·
springdoc OpenAPI · Lombok · JUnit 5 + Testcontainers.

## Menjalankan

```bash
# Spring Boot Docker Compose otomatis menyalakan PostgreSQL dari compose.yaml
./mvnw spring-boot:run
```

- Swagger UI: http://localhost:8080/swagger-ui.html
- Health & Flyway: http://localhost:8080/actuator/health, http://localhost:8080/actuator/flyway
- Contoh request: [`http/journal-posting.http`](http/journal-posting.http)

Untuk DB eksternal, set `DB_URL`, `DB_USERNAME`, dan `DB_PASSWORD`.

```bash
./mvnw test   # unit test + integration test (Testcontainers, butuh Docker)
```

## Struktur package

```
id.autochem.belajarsesi5
├── account        Chart of Accounts (aktif/nonaktif)
├── period         Periode akuntansi OPEN/CLOSED (posting rule)
├── journal        JournalEntry, JournalLine, JournalStatus (transition policy), Journal API
├── posting        PostingService (lock + validasi + ledger) & endpoint posting
├── reversal       ReversalService & endpoint reversal
├── ledger         LedgerEntry (buku besar, @Immutable)
├── generalledger  Query GL + saldo berjalan, ringkasan, verifikasi
├── idempotency    Idempotency-Key (INSERT … ON CONFLICT DO NOTHING), TTL & cleanup job
├── audit          Audit trail (siapa, kapan, apa)
├── common         ErrorCode, exception, ProblemDetail handler, header constants
└── config         Clock, OpenAPI, scheduling
```

## Database migration (Flyway)

Format nama file: `Vx_DDMMYYYY_HHMM__description.sql` di `src/main/resources/db/migration`.

| Versi | File | Isi |
|-------|------|-----|
| V1 | `V1_27112026_1820__create_account_and_accounting_period.sql` | COA, periode (exclusion constraint anti-overlap) |
| V2 | `V2_27112026_1825__create_journal_entry_and_journal_line.sql` | header/detail jurnal, sequence nomor, check constraint |
| V3 | `V3_27112026_1830__create_ledger_entry.sql` | buku besar, `UNIQUE (journal_line_id)` anti double posting |
| V4 | `V4_27112026_1835__create_idempotency_key_and_audit_event.sql` | idempotency key & audit event |
| V5 | `V5_27112026_1840__create_immutability_triggers.sql` | trigger: ledger & jurnal POSTED tidak bisa diubah/dihapus |
| V6 | `V6_27112026_1845__seed_chart_of_accounts_and_periods.sql` | 15 akun (1 nonaktif), periode 2026 (Jan–Okt CLOSED) |
| V7 | `V7_27112026_1850__seed_sample_journals.sql` | sampel jurnal untuk hands-on |

### Data sampel

| Jurnal | Tanggal | Status | Tujuan hands-on |
|--------|---------|--------|-----------------|
| JV-202610-00001 | 2026-10-01 | POSTED | Setoran modal (sumber saldo awal Bank November) |
| JV-202611-00002…00004 | Nov 2026 | POSTED | Tarik tunai, penjualan tunai, bayar sewa |
| JV-202611-00005 | 2026-11-20 | APPROVED | **Siap diposting** (gaji) |
| JV-202611-00006 | 2026-11-25 | DRAFT | Belum bisa diposting |
| JV-202610-00007 | 2026-10-30 | APPROVED | **Ditolak**: periode Oktober CLOSED |
| JV-202611-00008 | 2026-11-15 | APPROVED | **Ditolak**: akun 1999 nonaktif |

## Endpoint

Semua aksi yang mengubah data wajib mengirim header `X-User`. Header ini menggantikan autentikasi untuk latihan.
Posting dan reversal juga wajib mengirim `Idempotency-Key` (8–100 karakter, disarankan UUID).

| Method | Path | Keterangan |
|--------|------|------------|
| GET/POST | `/api/accounts` | Daftar / buat akun |
| PATCH | `/api/accounts/{code}/activate` · `/deactivate` | Aktif/nonaktifkan akun |
| GET | `/api/periods` | Daftar periode |
| POST | `/api/periods/{code}/close` · `/reopen` | Kunci / buka periode |
| GET | `/api/journals?status=&from=&to=` | Daftar jurnal (paging) |
| GET | `/api/journals/{id}` · `/api/journals/number/{no}` | Detail jurnal + `allowedTransitions` |
| POST | `/api/journals` | Buat jurnal DRAFT |
| PUT/DELETE | `/api/journals/{id}` | Ubah/hapus (hanya DRAFT) |
| POST | `/api/journals/{id}/approve` | DRAFT → APPROVED (maker ≠ checker) |
| POST | `/api/journals/{id}/return-to-draft` | APPROVED → DRAFT |
| POST | `/api/journals/{id}/post` | APPROVED → POSTED + ledger (**idempotent**) |
| POST | `/api/journals/{id}/reverse` | POSTED → REVERSED + jurnal pembalik (**idempotent**) |
| GET | `/api/journals/{id}/audit-trail` | Jejak audit |
| GET | `/api/general-ledger/{accountCode}?from=&to=` | GL + saldo berjalan |
| GET | `/api/general-ledger?from=&to=` | Ringkasan saldo semua akun |
| GET | `/api/general-ledger/verification` | Cocokkan GL dengan posted lines + deteksi double posting |

Error dikembalikan sebagai RFC 9457 `ProblemDetail` dengan properti `code`:

| Code | HTTP | Contoh |
|------|------|--------|
| `INVALID_STATUS_TRANSITION` | 409 | posting jurnal DRAFT / posting ulang jurnal POSTED |
| `JOURNAL_NOT_EDITABLE` | 409 | edit jurnal POSTED |
| `JOURNAL_UNBALANCED` / `JOURNAL_EMPTY` | 422 | debit ≠ kredit |
| `PERIOD_CLOSED` / `PERIOD_NOT_FOUND` | 422 | tanggal di periode terkunci |
| `ACCOUNT_INACTIVE` | 422 | akun nonaktif saat posting |
| `FUTURE_DATED` | 422 | tanggal jurnal > hari ini |
| `SEGREGATION_OF_DUTIES` | 422 | pembuat menyetujui jurnalnya sendiri |
| `IDEMPOTENCY_KEY_REUSED` | 422 | key yang sama untuk payload berbeda |
| `CONCURRENT_MODIFICATION` | 409 | lock timeout / optimistic lock |

## Lapisan pengaman double posting

1. **Idempotency-Key**: `INSERT … ON CONFLICT DO NOTHING`. Key dan hasilnya disimpan dalam transaksi yang sama
   dengan aksi. Retry dengan key sama mengembalikan hasil tersimpan (`Idempotent-Replayed: true`).
   Key berlaku 24 jam (`app.idempotency.ttl`) dan dibersihkan oleh job terjadwal.
2. **Pessimistic lock** `SELECT … FOR UPDATE` pada jurnal, sehingga klik ganda bersamaan diproses berurutan.
3. **Transition policy**: `POSTED → POSTED` ilegal, sehingga request kedua ditolak dengan 409.
4. **Constraint DB**: `UNIQUE (ledger_entry.journal_line_id)` dan `UNIQUE (journal_entry.reversal_of_id)`.
5. **Trigger DB**: `ledger_entry` serta jurnal POSTED/REVERSED tidak bisa di-UPDATE atau DELETE.

## Sampel report General Ledger

Skenario berikut dijalankan di DB baru (hari ini = 27/11/2026):

1. Posting JV-202611-00005. Hasilnya `200`, 2 ledger entries.
2. Retry dengan key yang sama. Hasilnya `200` dengan `Idempotent-Replayed: true`, tanpa mutasi baru.
3. Posting ulang dengan key baru. Hasilnya `409 INVALID_STATUS_TRANSITION`.
4. Posting JV-202610-00007. Hasilnya `422 PERIOD_CLOSED`.
5. Posting JV-202611-00008. Hasilnya `422 ACCOUNT_INACTIVE`.
6. Reverse JV-202611-00004 ("Sewa seharusnya dibayar dari Bank BCA"). Hasilnya jurnal JV-202611-00004-R berstatus POSTED.

**GL 1101 Kas — 01/11/2026 s.d. 30/11/2026** (saldo awal 0,00)

| Tanggal | Jurnal | Status | Keterangan | Debit | Kredit | Saldo |
|---------|--------|--------|------------|------:|-------:|------:|
| 2026-11-02 | JV-202611-00002 | POSTED | Kas operasional | 10.000.000,00 | | 10.000.000,00 |
| 2026-11-05 | JV-202611-00003 | POSTED | Penerimaan penjualan tunai | 15.000.000,00 | | 25.000.000,00 |
| 2026-11-10 | JV-202611-00004 | REVERSED | Bayar sewa tunai | | 5.000.000,00 | 20.000.000,00 |
| 2026-11-27 | JV-202611-00004-R | POSTED | Reversal: Bayar sewa tunai | 5.000.000,00 | | 25.000.000,00 |
| | | | **Total / Saldo akhir** | **30.000.000,00** | **5.000.000,00** | **25.000.000,00** |

**GL 1102 Bank BCA — 01/11/2026 s.d. 30/11/2026** (saldo awal 100.000.000,00 dari setoran modal Oktober)

| Tanggal | Jurnal | Keterangan | Debit | Kredit | Saldo |
|---------|--------|------------|------:|-------:|------:|
| 2026-11-02 | JV-202611-00002 | Penarikan tunai | | 10.000.000,00 | 90.000.000,00 |
| 2026-11-20 | JV-202611-00005 | Transfer gaji | | 8.000.000,00 | 82.000.000,00 |

**Ringkasan November 2026** (`GET /api/general-ledger?from=2026-11-01&to=2026-11-30`)

| Akun | Saldo awal | Debit | Kredit | Saldo akhir |
|------|-----------:|------:|-------:|------------:|
| 1101 Kas | 0,00 | 30.000.000,00 | 5.000.000,00 | 25.000.000,00 |
| 1102 Bank BCA | 100.000.000,00 | 0,00 | 18.000.000,00 | 82.000.000,00 |
| 3101 Modal Disetor | (100.000.000,00) | 0,00 | 0,00 | (100.000.000,00) |
| 4101 Pendapatan Penjualan | 0,00 | 0,00 | 15.000.000,00 | (15.000.000,00) |
| 5101 Beban Gaji | 0,00 | 8.000.000,00 | 0,00 | 8.000.000,00 |
| 5201 Beban Sewa | 0,00 | 5.000.000,00 | 5.000.000,00 | 0,00 |
| **Total** | | **43.000.000,00** | **43.000.000,00** | `balanced: true` |

Nilai negatif adalah saldo kredit (debit − kredit). `/api/general-ledger/verification` mengembalikan
`matched: true` dan `duplicatePostings: 0`.

## Kriteria keberhasilan (deliverable)

| Kriteria | Bukti |
|----------|-------|
| Saldo GL cocok dengan posted lines | `generalLedgerMatchesPostedLines`, `seededSampleLedger`, endpoint `/verification` |
| Double posting tidak menghasilkan saldo ganda | nested test `DoublePosting` (key sama, key beda, 8 request bersamaan) |
| Minimal 2 penolakan business rule | nested test `BusinessRules`: unbalanced, periode CLOSED, akun nonaktif, future-dated, DRAFT, maker = checker |
| Immutability & reversal | nested test `Reversal` + trigger DB |
