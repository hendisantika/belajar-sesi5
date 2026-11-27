-- =====================================================================
-- Master data: Chart of Accounts (COA) & periode akuntansi
-- =====================================================================

CREATE TABLE account
(
    id             BIGSERIAL PRIMARY KEY,
    code           VARCHAR(20)  NOT NULL,
    name           VARCHAR(150) NOT NULL,
    account_type   VARCHAR(20)  NOT NULL,
    normal_balance VARCHAR(6)   NOT NULL,
    active         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_account_code UNIQUE (code),
    CONSTRAINT ck_account_type CHECK (account_type IN ('ASSET', 'LIABILITY', 'EQUITY', 'REVENUE', 'EXPENSE')),
    CONSTRAINT ck_account_normal_balance CHECK (normal_balance IN ('DEBIT', 'CREDIT'))
);

COMMENT ON TABLE account IS 'Chart of Accounts';
COMMENT ON COLUMN account.active IS 'Akun nonaktif tidak boleh dipakai saat posting';

CREATE TABLE accounting_period
(
    id         BIGSERIAL PRIMARY KEY,
    code       VARCHAR(7)  NOT NULL,
    start_date DATE        NOT NULL,
    end_date   DATE        NOT NULL,
    status     VARCHAR(10) NOT NULL DEFAULT 'OPEN',
    closed_by  VARCHAR(100),
    closed_at  TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_accounting_period_code UNIQUE (code),
    CONSTRAINT ck_accounting_period_status CHECK (status IN ('OPEN', 'CLOSED')),
    CONSTRAINT ck_accounting_period_range CHECK (end_date >= start_date),
    -- Periode tidak boleh tumpang tindih
    CONSTRAINT ex_accounting_period_overlap EXCLUDE USING gist (daterange(start_date, end_date, '[]') WITH &&)
);

COMMENT ON TABLE accounting_period IS 'Periode akuntansi bulanan; posting hanya boleh ke periode OPEN';
