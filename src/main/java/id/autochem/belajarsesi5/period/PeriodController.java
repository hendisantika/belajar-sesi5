package id.autochem.belajarsesi5.period;

import id.autochem.belajarsesi5.common.web.Headers;
import id.autochem.belajarsesi5.period.dto.PeriodResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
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
@RequestMapping("/api/periods")
@Tag(name = "Accounting Periods")
public class PeriodController {

    private final PeriodService service;

    @GetMapping
    public List<PeriodResponse> list() {
        return service.list();
    }

    @PostMapping("/{code}/close")
    public PeriodResponse close(@PathVariable String code, @RequestHeader(Headers.USER) String actor) {
        return service.close(code, actor);
    }

    @PostMapping("/{code}/reopen")
    public PeriodResponse reopen(@PathVariable String code, @RequestHeader(Headers.USER) String actor) {
        return service.reopen(code, actor);
    }
}
