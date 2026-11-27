package id.autochem.belajarsesi5.account;

import java.math.BigDecimal;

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
public enum NormalBalance {
    DEBIT,
    CREDIT;

    /**
     * Mengubah saldo bertanda (debit - kredit) menjadi saldo sesuai sisi normal akun.
     */
    public BigDecimal toNormalSide(BigDecimal debitMinusCredit) {
        return this == DEBIT ? debitMinusCredit : debitMinusCredit.negate();
    }
}
