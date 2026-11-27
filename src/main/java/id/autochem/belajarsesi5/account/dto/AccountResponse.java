package id.autochem.belajarsesi5.account.dto;

import id.autochem.belajarsesi5.account.Account;
import id.autochem.belajarsesi5.account.AccountType;
import id.autochem.belajarsesi5.account.NormalBalance;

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
public record AccountResponse(Long id, String code, String name, AccountType accountType,
                              NormalBalance normalBalance, boolean active) {

    public static AccountResponse from(Account a) {
        return new AccountResponse(a.getId(), a.getCode(), a.getName(), a.getAccountType(),
                a.getNormalBalance(), a.isActive());
    }
}
