-- =====================================================================
-- Immutability di level database (defense in depth)
--  * ledger_entry tidak boleh di-UPDATE / DELETE
--  * journal_line milik jurnal POSTED / REVERSED tidak boleh diubah / dihapus
--  * journal_entry POSTED hanya boleh berubah menjadi REVERSED; REVERSED final
-- =====================================================================

CREATE OR REPLACE FUNCTION fn_ledger_entry_immutable() RETURNS TRIGGER AS
$$
BEGIN
    RAISE EXCEPTION 'ledger_entry bersifat immutable (operasi % ditolak)', TG_OP
        USING ERRCODE = 'restrict_violation';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_ledger_entry_immutable
    BEFORE UPDATE OR DELETE
    ON ledger_entry
    FOR EACH ROW
EXECUTE FUNCTION fn_ledger_entry_immutable();

CREATE OR REPLACE FUNCTION fn_journal_line_guard() RETURNS TRIGGER AS
$$
DECLARE
    v_status VARCHAR(10);
BEGIN
    SELECT status INTO v_status FROM journal_entry WHERE id = OLD.journal_id;
    IF v_status IN ('POSTED', 'REVERSED') THEN
        RAISE EXCEPTION 'Baris jurnal % milik jurnal % tidak boleh diubah', OLD.id, v_status
            USING ERRCODE = 'restrict_violation';
    END IF;
    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_journal_line_guard
    BEFORE UPDATE OR DELETE
    ON journal_line
    FOR EACH ROW
EXECUTE FUNCTION fn_journal_line_guard();

CREATE OR REPLACE FUNCTION fn_journal_entry_guard() RETURNS TRIGGER AS
$$
BEGIN
    IF TG_OP = 'DELETE' THEN
        IF OLD.status IN ('POSTED', 'REVERSED') THEN
            RAISE EXCEPTION 'Jurnal % (%) tidak boleh dihapus', OLD.journal_number, OLD.status
                USING ERRCODE = 'restrict_violation';
        END IF;
        RETURN OLD;
    END IF;

    IF OLD.status = 'REVERSED' THEN
        RAISE EXCEPTION 'Jurnal % sudah REVERSED dan final', OLD.journal_number
            USING ERRCODE = 'restrict_violation';
    END IF;

    IF OLD.status = 'POSTED' AND (
        NEW.status <> 'REVERSED'
            OR NEW.journal_number IS DISTINCT FROM OLD.journal_number
            OR NEW.journal_date IS DISTINCT FROM OLD.journal_date
            OR NEW.description IS DISTINCT FROM OLD.description
            OR NEW.posted_by IS DISTINCT FROM OLD.posted_by
            OR NEW.posted_at IS DISTINCT FROM OLD.posted_at) THEN
        RAISE EXCEPTION 'Jurnal POSTED % immutable; koreksi lewat reversal', OLD.journal_number
            USING ERRCODE = 'restrict_violation';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_journal_entry_guard
    BEFORE UPDATE OR DELETE
    ON journal_entry
    FOR EACH ROW
EXECUTE FUNCTION fn_journal_entry_guard();
