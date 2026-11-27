package id.autochem.belajarsesi5.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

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
public class OpenApiConfig {

    @Bean
    OpenAPI sesi5OpenApi() {
        return new OpenAPI().info(new Info()
                .title("Journal Posting & General Ledger API")
                .description("Sesi 5 - lifecycle jurnal, posting rule, reversal, idempotent posting, dan General Ledger")
                .version("v1")
                .contact(new Contact().name("hendisantika").url("https://s.id/hendisantika")));
    }
}
