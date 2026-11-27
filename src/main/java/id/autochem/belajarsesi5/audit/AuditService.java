package id.autochem.belajarsesi5.audit;

import id.autochem.belajarsesi5.audit.dto.AuditEventResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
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
public class AuditService {

    public static final String JOURNAL = "JOURNAL_ENTRY";

    private final AuditEventRepository events;
    private final Clock clock;

    /**
     * Dicatat dalam transaksi yang sama dengan aksi bisnis: jika aksi gagal, audit ikut rollback.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(String eventType, String entityType, Long entityId, String actor, String detail) {
        events.save(AuditEvent.of(eventType, entityType, entityId, actor, detail, clock.instant()));
    }

    @Transactional(readOnly = true)
    public List<AuditEventResponse> trail(String entityType, Long entityId) {
        return events.findByEntityTypeAndEntityIdOrderByOccurredAtAscIdAsc(entityType, entityId).stream()
                .map(AuditEventResponse::from)
                .toList();
    }
}
