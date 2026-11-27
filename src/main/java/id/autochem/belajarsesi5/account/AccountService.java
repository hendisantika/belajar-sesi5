package id.autochem.belajarsesi5.account;

import id.autochem.belajarsesi5.account.dto.AccountResponse;
import id.autochem.belajarsesi5.account.dto.CreateAccountRequest;
import id.autochem.belajarsesi5.audit.AuditService;
import id.autochem.belajarsesi5.common.exception.BusinessException;
import id.autochem.belajarsesi5.common.exception.ErrorCode;
import id.autochem.belajarsesi5.common.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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
@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accounts;
    private final AuditService audit;

    @Transactional(readOnly = true)
    public List<AccountResponse> list(Boolean active) {
        List<Account> result = active == null
                ? accounts.findAllByOrderByCodeAsc()
                : accounts.findByActiveOrderByCodeAsc(active);
        return result.stream().map(AccountResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public AccountResponse get(String code) {
        return AccountResponse.from(require(code));
    }

    @Transactional
    public AccountResponse create(CreateAccountRequest request, String actor) {
        if (accounts.existsByCode(request.code())) {
            throw new BusinessException(ErrorCode.DUPLICATE_ACCOUNT, "Kode akun " + request.code() + " sudah dipakai");
        }
        Account account = accounts.save(Account.create(request.code(), request.name(),
                request.accountType(), request.normalBalance()));
        audit.record("ACCOUNT_CREATED", "ACCOUNT", account.getId(), actor, account.getCode() + " " + account.getName());
        return AccountResponse.from(account);
    }

    @Transactional
    public AccountResponse setActive(String code, boolean active, String actor) {
        Account account = require(code);
        if (active) {
            account.activate();
        } else {
            account.deactivate();
        }
        audit.record(active ? "ACCOUNT_ACTIVATED" : "ACCOUNT_DEACTIVATED", "ACCOUNT", account.getId(), actor, code);
        return AccountResponse.from(account);
    }

    Account require(String code) {
        return accounts.findByCode(code).orElseThrow(() -> new NotFoundException("Akun", code));
    }
}
