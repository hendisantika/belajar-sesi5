package id.autochem.belajarsesi5.journal;

import id.autochem.belajarsesi5.audit.dto.AuditEventResponse;
import id.autochem.belajarsesi5.common.web.Headers;
import id.autochem.belajarsesi5.journal.dto.JournalRequest;
import id.autochem.belajarsesi5.journal.dto.JournalResponse;
import id.autochem.belajarsesi5.journal.dto.JournalSummaryResponse;
import id.autochem.belajarsesi5.journal.dto.ReasonRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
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
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/journals")
@Tag(name = "Journals", description = "Lifecycle jurnal: DRAFT -> APPROVED -> POSTED -> REVERSED")
public class JournalController {

    private final JournalService service;

    @GetMapping
    @Operation(summary = "Daftar jurnal dengan filter status & rentang tanggal")
    public Page<JournalSummaryResponse> list(
            @RequestParam(required = false) JournalStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @PageableDefault(size = 20, sort = {"journalDate", "id"}, direction = Sort.Direction.ASC) Pageable pageable) {
        return service.list(status, from, to, pageable);
    }

    @GetMapping("/{id}")
    public JournalResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @GetMapping("/number/{journalNumber}")
    public JournalResponse getByNumber(@PathVariable String journalNumber) {
        return service.getByNumber(journalNumber);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Buat jurnal DRAFT")
    public JournalResponse create(@Valid @RequestBody JournalRequest request,
                                  @RequestHeader(Headers.USER) String actor) {
        return service.create(request, actor);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Ubah jurnal (hanya DRAFT)")
    public JournalResponse update(@PathVariable Long id, @Valid @RequestBody JournalRequest request,
                                  @RequestHeader(Headers.USER) String actor) {
        return service.update(id, request, actor);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Hapus jurnal (hanya DRAFT)")
    public void delete(@PathVariable Long id, @RequestHeader(Headers.USER) String actor) {
        service.delete(id, actor);
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "DRAFT -> APPROVED (approver harus berbeda dari pembuat)")
    public JournalResponse approve(@PathVariable Long id, @RequestHeader(Headers.USER) String actor) {
        return service.approve(id, actor);
    }

    @PostMapping("/{id}/return-to-draft")
    @Operation(summary = "APPROVED -> DRAFT (dikembalikan untuk revisi)")
    public JournalResponse returnToDraft(@PathVariable Long id, @Valid @RequestBody ReasonRequest request,
                                         @RequestHeader(Headers.USER) String actor) {
        return service.returnToDraft(id, request.reason(), actor);
    }

    @GetMapping("/{id}/audit-trail")
    @Operation(summary = "Jejak audit jurnal: siapa, kapan, apa")
    public List<AuditEventResponse> auditTrail(@PathVariable Long id) {
        return service.auditTrail(id);
    }
}
