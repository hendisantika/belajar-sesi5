package id.autochem.belajarsesi5.audit.dto;

import id.autochem.belajarsesi5.audit.AuditEvent;

import java.time.Instant;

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
public record AuditEventResponse(Long id, String eventType, String actor, String detail, Instant occurredAt) {

    public static AuditEventResponse from(AuditEvent e) {
        return new AuditEventResponse(e.getId(), e.getEventType(), e.getActor(), e.getDetail(), e.getOccurredAt());
    }
}
