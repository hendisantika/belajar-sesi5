package id.autochem.belajarsesi5.period;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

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
public interface AccountingPeriodRepository extends JpaRepository<AccountingPeriod, Long> {

    @Query("select p from AccountingPeriod p where :date between p.startDate and p.endDate")
    Optional<AccountingPeriod> findContaining(@Param("date") LocalDate date);

    Optional<AccountingPeriod> findByCode(String code);

    List<AccountingPeriod> findAllByOrderByStartDateAsc();
}
