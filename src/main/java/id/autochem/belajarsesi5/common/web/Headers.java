package id.autochem.belajarsesi5.common.web;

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
public final class Headers {

    /** Identitas user yang melakukan aksi (pengganti autentikasi untuk keperluan latihan). */
    public static final String USER = "X-User";

    /** Kunci idempotency dari client untuk aksi posting & reversal. */
    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";

    /** Penanda response diambil dari hasil tersimpan (replay idempotency). */
    public static final String IDEMPOTENT_REPLAYED = "Idempotent-Replayed";

    private Headers() {
    }
}
