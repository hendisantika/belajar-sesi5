package id.autochem.belajarsesi5.idempotency;

/**
 * Created by IntelliJ IDEA.
 * Project : belajar-sesi5
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 27/11/26
 * Time: 18.23
 */
public record IdempotentResult<T>(T body, boolean replayed) {
}
