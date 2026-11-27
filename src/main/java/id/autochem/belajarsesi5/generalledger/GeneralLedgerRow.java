package id.autochem.belajarsesi5.generalledger;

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
 * Time: 18.25
 */
public interface GeneralLedgerRow {

    Long getLedgerEntryId();

    LocalDate getPostingDate();

    Long getJournalId();

    String getJournalNo();

    String getJournalStatus();

    String getDescription();

    BigDecimal getDebit();

    BigDecimal getCredit();

    BigDecimal getRunningBalance();
}
