package id.autochem.belajarsesi5.journal.dto;

import id.autochem.belajarsesi5.journal.JournalEntry;
import id.autochem.belajarsesi5.journal.JournalStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Created by IntelliJ IDEA.
 * Project : belajar-sesi5
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 27/11/26
 * Time: 18.22
 */
public record JournalSummaryResponse(Long id, String journalNumber, LocalDate journalDate, String description,
                                     JournalStatus status, BigDecimal totalDebit, BigDecimal totalCredit) {

    public static JournalSummaryResponse from(JournalEntry e) {
        return new JournalSummaryResponse(e.getId(), e.getJournalNumber(), e.getJournalDate(), e.getDescription(),
                e.getStatus(), e.totalDebit(), e.totalCredit());
    }
}
