package id.autochem.belajarsesi5.reversal;

import id.autochem.belajarsesi5.audit.AuditService;
import id.autochem.belajarsesi5.common.exception.BusinessException;
import id.autochem.belajarsesi5.common.exception.ErrorCode;
import id.autochem.belajarsesi5.common.exception.NotFoundException;
import id.autochem.belajarsesi5.journal.JournalEntry;
import id.autochem.belajarsesi5.journal.JournalEntryRepository;
import id.autochem.belajarsesi5.journal.JournalLine;
import id.autochem.belajarsesi5.journal.JournalNumberGenerator;
import id.autochem.belajarsesi5.journal.JournalStatus;
import id.autochem.belajarsesi5.posting.PostingService;
import id.autochem.belajarsesi5.reversal.dto.ReversalResult;
import id.autochem.belajarsesi5.reversal.dto.ReverseRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Created by IntelliJ IDEA.
 * Project : belajar-sesi5
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 27/11/26
 * Time: 18.24
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReversalService {

    private final JournalEntryRepository journals;
    private final JournalNumberGenerator numberGenerator;
    private final PostingService postingService;
    private final AuditService audit;
    private final Clock clock;

    /**
     * Membalik jurnal POSTED. Jurnal asli TIDAK diubah isinya (hanya status -> REVERSED);
     * koreksi selalu lewat jurnal baru dengan debit &amp; kredit ditukar.
     */
    @Transactional
    public ReversalResult reverse(Long journalId, ReverseRequest request, String actor) {
        JournalEntry original = journals.findByIdForUpdate(journalId)
                .orElseThrow(() -> new NotFoundException("Jurnal", journalId));
        original.getStatus().transitionTo(JournalStatus.REVERSED);

        LocalDate reversalDate = request.reversalDate() != null ? request.reversalDate() : LocalDate.now(clock);
        if (reversalDate.isBefore(original.getJournalDate())) {
            throw new BusinessException(ErrorCode.INVALID_REVERSAL_DATE,
                    "Tanggal reversal " + reversalDate + " sebelum tanggal jurnal asal " + original.getJournalDate());
        }

        Instant now = clock.instant();
        JournalEntry reversal = JournalEntry.draft(numberGenerator.reversalOf(original.getJournalNumber()),
                reversalDate, "Reversal " + original.getJournalNumber() + ": " + request.reason(), actor, now);
        reversal.linkReversalOf(original, request.reason());              // jejak referensi
        for (JournalLine line : original.getLines()) {
            reversal.addLine(line.reversed());                              // debit & kredit ditukar
        }

        postingService.validatePostingRules(reversal);
        reversal.approveAndPost(actor, now);
        journals.save(reversal);
        int written = postingService.writeToLedger(reversal, actor, now);

        original.markReversed(actor, now);                                  // POSTED -> REVERSED

        audit.record("JOURNAL_REVERSED", AuditService.JOURNAL, original.getId(), actor,
                "Dibalik oleh " + reversal.getJournalNumber() + ": " + request.reason());
        audit.record("JOURNAL_POSTED", AuditService.JOURNAL, reversal.getId(), actor,
                "Reversal dari " + original.getJournalNumber() + " -> " + written + " ledger entries");
        log.info("Journal {} reversed by {} via {}", original.getJournalNumber(), actor, reversal.getJournalNumber());
        return ReversalResult.of(original, reversal, written);
    }
}
