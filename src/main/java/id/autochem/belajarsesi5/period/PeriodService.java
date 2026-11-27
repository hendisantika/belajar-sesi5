package id.autochem.belajarsesi5.period;

import id.autochem.belajarsesi5.audit.AuditService;
import id.autochem.belajarsesi5.common.exception.BusinessException;
import id.autochem.belajarsesi5.common.exception.ErrorCode;
import id.autochem.belajarsesi5.common.exception.NotFoundException;
import id.autochem.belajarsesi5.period.dto.PeriodResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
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
public class PeriodService {

    private final AccountingPeriodRepository periods;
    private final AuditService audit;
    private final Clock clock;

    /**
     * Posting rule: tanggal harus jatuh di periode yang ada dan masih OPEN.
     */
    @Transactional(readOnly = true)
    public AccountingPeriod assertOpen(LocalDate date) {
        AccountingPeriod period = periods.findContaining(date)
                .orElseThrow(() -> new BusinessException(ErrorCode.PERIOD_NOT_FOUND,
                        "Tidak ada periode akuntansi untuk tanggal " + date));
        if (!period.isOpen()) {
            throw new BusinessException(ErrorCode.PERIOD_CLOSED,
                    "Periode " + period.getCode() + " sudah ditutup, tanggal " + date + " tidak bisa diposting");
        }
        return period;
    }

    @Transactional(readOnly = true)
    public List<PeriodResponse> list() {
        return periods.findAllByOrderByStartDateAsc().stream().map(PeriodResponse::from).toList();
    }

    @Transactional
    public PeriodResponse close(String code, String actor) {
        AccountingPeriod period = require(code);
        period.close(actor, clock.instant());
        audit.record("PERIOD_CLOSED", "ACCOUNTING_PERIOD", period.getId(), actor, code);
        return PeriodResponse.from(period);
    }

    @Transactional
    public PeriodResponse reopen(String code, String actor) {
        AccountingPeriod period = require(code);
        period.reopen();
        audit.record("PERIOD_REOPENED", "ACCOUNTING_PERIOD", period.getId(), actor, code);
        return PeriodResponse.from(period);
    }

    private AccountingPeriod require(String code) {
        return periods.findByCode(code).orElseThrow(() -> new NotFoundException("Periode", code));
    }
}
