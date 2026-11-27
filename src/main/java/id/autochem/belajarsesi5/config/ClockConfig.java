package id.autochem.belajarsesi5.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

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
@Configuration(proxyBeanMethods = false)
public class ClockConfig {

    /**
     * Clock di-inject agar aturan tanggal (mis. larangan future-dated posting) mudah di-test.
     */
    @Bean
    Clock clock(@Value("${app.zone:Asia/Jakarta}") String zone) {
        return Clock.system(ZoneId.of(zone));
    }
}
