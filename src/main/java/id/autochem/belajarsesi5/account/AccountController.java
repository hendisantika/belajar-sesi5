package id.autochem.belajarsesi5.account;

import id.autochem.belajarsesi5.account.dto.AccountResponse;
import id.autochem.belajarsesi5.account.dto.CreateAccountRequest;
import id.autochem.belajarsesi5.common.web.Headers;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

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
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/accounts")
@Tag(name = "Chart of Accounts")
public class AccountController {

    private final AccountService service;

    @GetMapping
    @Operation(summary = "Daftar akun (opsional filter aktif/nonaktif)")
    public List<AccountResponse> list(@RequestParam(required = false) Boolean active) {
        return service.list(active);
    }

    @GetMapping("/{code}")
    public AccountResponse get(@PathVariable String code) {
        return service.get(code);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse create(@Valid @RequestBody CreateAccountRequest request,
                                  @RequestHeader(Headers.USER) String actor) {
        return service.create(request, actor);
    }

    @PatchMapping("/{code}/activate")
    public AccountResponse activate(@PathVariable String code, @RequestHeader(Headers.USER) String actor) {
        return service.setActive(code, true, actor);
    }

    @PatchMapping("/{code}/deactivate")
    @Operation(summary = "Nonaktifkan akun; jurnal yang memakai akun ini akan ditolak saat posting")
    public AccountResponse deactivate(@PathVariable String code, @RequestHeader(Headers.USER) String actor) {
        return service.setActive(code, false, actor);
    }
}
