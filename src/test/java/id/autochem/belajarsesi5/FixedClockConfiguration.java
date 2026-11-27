package id.autochem.belajarsesi5;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

/**
 * Created by IntelliJ IDEA.
 * Project : belajar-sesi5
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 27/11/26
 * Time: 18.27
 */
@TestConfiguration(proxyBeanMethods = false)
public class FixedClockConfiguration {

    /** "Hari ini" = 27 Nov 2026 agar test deterministik terhadap periode & aturan future-dated. */
    public static final Instant NOW = Instant.parse("2026-11-27T03:00:00Z");

    @Bean
    @Primary
    Clock fixedClock() {
        return Clock.fixed(NOW, ZoneId.of("Asia/Jakarta"));
    }
}
