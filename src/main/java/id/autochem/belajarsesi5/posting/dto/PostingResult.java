package id.autochem.belajarsesi5.posting.dto;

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
 * Time: 18.23
 */
public record PostingResult(Long journalId, String journalNumber, LocalDate postingDate, JournalStatus status,
                            String postedBy, Instant postedAt, int ledgerEntries,
                            BigDecimal totalDebit, BigDecimal totalCredit) {

    public static PostingResult of(JournalEntry e, int ledgerEntries) {
        return new PostingResult(e.getId(), e.getJournalNumber(), e.getJournalDate(), e.getStatus(),
                e.getPostedBy(), e.getPostedAt(), ledgerEntries, e.totalDebit(), e.totalCredit());
    }
}
