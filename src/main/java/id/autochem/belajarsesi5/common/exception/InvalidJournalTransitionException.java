package id.autochem.belajarsesi5.common.exception;

import id.autochem.belajarsesi5.journal.JournalStatus;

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
public class InvalidJournalTransitionException extends BusinessException {

    private final JournalStatus from;
    private final JournalStatus to;

    public InvalidJournalTransitionException(JournalStatus from, JournalStatus to) {
        super(ErrorCode.INVALID_STATUS_TRANSITION, from + " -> " + to + " tidak diizinkan");
        this.from = from;
        this.to = to;
    }

    public JournalStatus getFrom() {
        return from;
    }

    public JournalStatus getTo() {
        return to;
    }
}
