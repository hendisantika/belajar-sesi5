package id.autochem.belajarsesi5.journal;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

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
@Component
@RequiredArgsConstructor
public class JournalNumberGenerator {

    private static final DateTimeFormatter YEAR_MONTH = DateTimeFormatter.ofPattern("yyyyMM");

    private final JournalEntryRepository journals;

    /** Format: JV-yyyyMM-00001 (sequence PostgreSQL, aman untuk concurrent request). */
    public String next(LocalDate journalDate) {
        return "JV-%s-%05d".formatted(YEAR_MONTH.format(journalDate), journals.nextJournalSequence());
    }

    /** Nomor jurnal pembalik: nomor asal + "-R". */
    public String reversalOf(String originalNumber) {
        return originalNumber + "-R";
    }
}
