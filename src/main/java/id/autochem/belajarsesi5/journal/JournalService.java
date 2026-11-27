package id.autochem.belajarsesi5.journal;

import id.autochem.belajarsesi5.account.Account;
import id.autochem.belajarsesi5.account.AccountRepository;
import id.autochem.belajarsesi5.audit.AuditService;
import id.autochem.belajarsesi5.audit.dto.AuditEventResponse;
import id.autochem.belajarsesi5.common.exception.BusinessException;
import id.autochem.belajarsesi5.common.exception.ErrorCode;
import id.autochem.belajarsesi5.common.exception.NotFoundException;
import id.autochem.belajarsesi5.journal.dto.JournalLineRequest;
import id.autochem.belajarsesi5.journal.dto.JournalRequest;
import id.autochem.belajarsesi5.journal.dto.JournalResponse;
import id.autochem.belajarsesi5.journal.dto.JournalSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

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
public class JournalService {

    private final JournalEntryRepository journals;
    private final AccountRepository accounts;
    private final JournalNumberGenerator numberGenerator;
    private final AuditService audit;
    private final Clock clock;

    @Transactional(readOnly = true)
    public Page<JournalSummaryResponse> list(JournalStatus status, LocalDate from, LocalDate to, Pageable pageable) {
        return journals.findAll(JournalSpecifications.filter(status, from, to), pageable)
                .map(JournalSummaryResponse::from);
    }

    @Transactional(readOnly = true)
    public JournalResponse get(Long id) {
        JournalEntry entry = require(id);
        return JournalResponse.from(entry, journals.findByReversalOf(entry).orElse(null));
    }

    @Transactional(readOnly = true)
    public JournalResponse getByNumber(String number) {
        JournalEntry entry = journals.findByJournalNumber(number)
                .orElseThrow(() -> new NotFoundException("Jurnal", number));
        return JournalResponse.from(entry, journals.findByReversalOf(entry).orElse(null));
    }

    @Transactional
    public JournalResponse create(JournalRequest request, String actor) {
        JournalEntry entry = JournalEntry.draft(numberGenerator.next(request.journalDate()), request.journalDate(),
                request.description(), actor, clock.instant());
        addLines(entry, request.lines());
        journals.save(entry);
        audit.record("JOURNAL_CREATED", AuditService.JOURNAL, entry.getId(), actor, entry.getJournalNumber());
        return JournalResponse.from(entry);
    }

    @Transactional
    public JournalResponse update(Long id, JournalRequest request, String actor) {
        JournalEntry entry = requireForUpdate(id);
        entry.updateHeader(request.journalDate(), request.description());
        entry.clearLines();
        journals.flush();
        addLines(entry, request.lines());
        audit.record("JOURNAL_UPDATED", AuditService.JOURNAL, entry.getId(), actor, entry.getJournalNumber());
        return JournalResponse.from(journals.saveAndFlush(entry));
    }

    @Transactional
    public JournalResponse approve(Long id, String actor) {
        JournalEntry entry = requireForUpdate(id);
        entry.approve(actor, clock.instant());
        audit.record("JOURNAL_APPROVED", AuditService.JOURNAL, entry.getId(), actor, entry.getJournalNumber());
        return JournalResponse.from(entry);
    }

    @Transactional
    public JournalResponse returnToDraft(Long id, String reason, String actor) {
        JournalEntry entry = requireForUpdate(id);
        entry.returnToDraft();
        audit.record("JOURNAL_RETURNED_TO_DRAFT", AuditService.JOURNAL, entry.getId(), actor, reason);
        return JournalResponse.from(entry);
    }

    @Transactional
    public void delete(Long id, String actor) {
        JournalEntry entry = requireForUpdate(id);
        entry.assertEditable();
        audit.record("JOURNAL_DELETED", AuditService.JOURNAL, entry.getId(), actor, entry.getJournalNumber());
        journals.delete(entry);
    }

    @Transactional(readOnly = true)
    public List<AuditEventResponse> auditTrail(Long id) {
        require(id);
        return audit.trail(AuditService.JOURNAL, id);
    }

    private void addLines(JournalEntry entry, List<JournalLineRequest> lines) {
        Set<String> codes = lines.stream().map(JournalLineRequest::accountCode).collect(Collectors.toSet());
        Map<String, Account> byCode = accounts.findByCodeIn(codes).stream()
                .collect(Collectors.toMap(Account::getCode, Function.identity()));
        Set<String> missing = new TreeSet<>(codes);
        missing.removeAll(byCode.keySet());
        if (!missing.isEmpty()) {
            throw new BusinessException(ErrorCode.ACCOUNT_NOT_FOUND, "Akun tidak ditemukan: " + missing);
        }
        for (JournalLineRequest line : lines) {
            entry.addLine(new JournalLine(byCode.get(line.accountCode()), line.description(),
                    line.debit(), line.credit()));
        }
    }

    private JournalEntry require(Long id) {
        return journals.findById(id).orElseThrow(() -> new NotFoundException("Jurnal", id));
    }

    private JournalEntry requireForUpdate(Long id) {
        return journals.findByIdForUpdate(id).orElseThrow(() -> new NotFoundException("Jurnal", id));
    }
}
