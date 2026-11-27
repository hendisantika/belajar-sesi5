package id.autochem.belajarsesi5.reversal.dto;

import id.autochem.belajarsesi5.journal.JournalEntry;
import id.autochem.belajarsesi5.journal.JournalStatus;

import java.math.BigDecimal;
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
public record ReversalResult(Long originalId, String originalNumber, JournalStatus originalStatus,
                             Long reversalId, String reversalNumber, JournalStatus reversalStatus,
                             LocalDate reversalDate, String reason, String reversedBy, Instant reversedAt,
                             int ledgerEntries, BigDecimal amount) {

    public static ReversalResult of(JournalEntry original, JournalEntry reversal, int ledgerEntries) {
        return new ReversalResult(original.getId(), original.getJournalNumber(), original.getStatus(),
                reversal.getId(), reversal.getJournalNumber(), reversal.getStatus(), reversal.getJournalDate(),
                reversal.getReversalReason(), original.getReversedBy(), original.getReversedAt(),
                ledgerEntries, reversal.totalDebit());
    }
}
