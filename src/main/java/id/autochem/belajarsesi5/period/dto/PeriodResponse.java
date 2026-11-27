package id.autochem.belajarsesi5.period.dto;

import id.autochem.belajarsesi5.period.AccountingPeriod;
import id.autochem.belajarsesi5.period.PeriodStatus;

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
 * Time: 18.22
 */
public record PeriodResponse(String code, LocalDate startDate, LocalDate endDate, PeriodStatus status,
                             String closedBy, Instant closedAt) {

    public static PeriodResponse from(AccountingPeriod p) {
        return new PeriodResponse(p.getCode(), p.getStartDate(), p.getEndDate(), p.getStatus(),
                p.getClosedBy(), p.getClosedAt());
    }
}
