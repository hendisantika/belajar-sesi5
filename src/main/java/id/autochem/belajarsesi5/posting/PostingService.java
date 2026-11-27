package id.autochem.belajarsesi5.posting;

import id.autochem.belajarsesi5.audit.AuditService;
import id.autochem.belajarsesi5.common.exception.BusinessException;
import id.autochem.belajarsesi5.common.exception.ErrorCode;
import id.autochem.belajarsesi5.common.exception.NotFoundException;
import id.autochem.belajarsesi5.journal.JournalEntry;
import id.autochem.belajarsesi5.journal.JournalEntryRepository;
import id.autochem.belajarsesi5.journal.JournalLine;
import id.autochem.belajarsesi5.journal.JournalStatus;
import id.autochem.belajarsesi5.ledger.LedgerEntry;
import id.autochem.belajarsesi5.ledger.LedgerEntryRepository;
import id.autochem.belajarsesi5.period.PeriodService;
import id.autochem.belajarsesi5.posting.dto.PostingResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.TreeSet;

/**
 * Created by IntelliJ IDEA.
 * Project : belajar-sesi5
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 27/11/26
 * Time: 18.23
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PostingService {

    private final JournalEntryRepository journals;
    private final LedgerEntryRepository ledger;
    private final PeriodService periods;
    private final AuditService audit;
    private final Clock clock;

    /**
     * Posting jurnal ke buku besar. Semua langkah berada dalam satu transaksi:
     * gagal di tengah = tidak ada yang tersimpan.
     */
    @Transactional
    public PostingResult post(Long journalId, String postedBy) {
        // 1. Lock (SELECT ... FOR UPDATE) agar jurnal tidak diposting dua kali secara bersamaan
        JournalEntry entry = journals.findByIdForUpdate(journalId)
                .orElseThrow(() -> new NotFoundException("Jurnal", journalId));

        // 2. Validasi berlapis: status -> tanggal -> periode -> seimbang -> akun aktif
        entry.getStatus().transitionTo(JournalStatus.POSTED);
        validatePostingRules(entry);

        // 3. Tulis buku besar + ubah status
        int written = writeToLedger(entry, postedBy, clock.instant());
        audit.record("JOURNAL_POSTED", AuditService.JOURNAL, entry.getId(), postedBy,
                entry.getJournalNumber() + " -> " + written + " ledger entries");
        log.info("Journal {} posted by {} ({} ledger entries)", entry.getJournalNumber(), postedBy, written);
        return PostingResult.of(entry, written);
    }

    /**
     * Posting rule: tanggal tidak di masa depan, periode terbuka, debit = kredit, semua akun aktif.
     */
    public void validatePostingRules(JournalEntry entry) {
        LocalDate today = LocalDate.now(clock);
        if (entry.getJournalDate().isAfter(today)) {
            throw new BusinessException(ErrorCode.FUTURE_DATED,
                    "Tanggal jurnal " + entry.getJournalDate() + " melewati hari ini (" + today + ")");
        }
        periods.assertOpen(entry.getJournalDate());
        entry.assertBalanced();

        TreeSet<String> inactive = new TreeSet<>();
        for (JournalLine line : entry.getLines()) {
            if (!line.getAccount().isActive()) {
                inactive.add(line.getAccount().getCode() + " " + line.getAccount().getName());
            }
        }
        if (!inactive.isEmpty()) {
            throw new BusinessException(ErrorCode.ACCOUNT_INACTIVE,
                    "Jurnal " + entry.getJournalNumber() + " memakai akun nonaktif: " + inactive);
        }
    }

    /**
     * Membuat satu LedgerEntry per baris jurnal lalu menandai jurnal POSTED.
     * Hanya dipanggil setelah {@link #validatePostingRules(JournalEntry)} lolos.
     */
    public int writeToLedger(JournalEntry entry, String postedBy, Instant now) {
        if (entry.getStatus() == JournalStatus.APPROVED) {
            entry.markPosted(postedBy, now);
        }
        List<LedgerEntry> rows = entry.getLines().stream()
                .map(line -> LedgerEntry.of(entry, line, now))
                .toList();
        ledger.saveAll(rows);
        return rows.size();
    }
}
