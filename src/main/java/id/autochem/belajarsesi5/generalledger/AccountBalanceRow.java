package id.autochem.belajarsesi5.generalledger;

import java.math.BigDecimal;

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
public interface AccountBalanceRow {

    String getCode();

    String getName();

    String getAccountType();

    String getNormalBalance();

    BigDecimal getOpening();

    BigDecimal getDebit();

    BigDecimal getCredit();
}
