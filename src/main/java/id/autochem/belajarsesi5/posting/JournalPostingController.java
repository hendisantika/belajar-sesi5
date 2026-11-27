package id.autochem.belajarsesi5.posting;

import id.autochem.belajarsesi5.common.web.Headers;
import id.autochem.belajarsesi5.idempotency.IdempotencyService;
import id.autochem.belajarsesi5.idempotency.IdempotentResult;
import id.autochem.belajarsesi5.posting.dto.PostingResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/journals")
@Tag(name = "Posting", description = "Posting jurnal APPROVED ke General Ledger (idempotent)")
public class JournalPostingController {

    private final IdempotencyService idempotency;
    private final PostingService postingService;

    @PostMapping("/{id}/post")
    @Operation(summary = "APPROVED -> POSTED; request ulang dengan Idempotency-Key sama mengembalikan hasil yang sama")
    public ResponseEntity<PostingResult> post(@PathVariable Long id,
                                              @RequestHeader(Headers.USER) String actor,
                                              @RequestHeader(Headers.IDEMPOTENCY_KEY) String key) {
        // Request yang sama (retry/klik ganda) -> hasil yang sama, bukan mutasi baru
        IdempotentResult<PostingResult> result = idempotency.execute(key, "POST_JOURNAL", id + "|" + actor,
                PostingResult.class, () -> postingService.post(id, actor));
        return ResponseEntity.ok()
                .header(Headers.IDEMPOTENT_REPLAYED, String.valueOf(result.replayed()))
                .body(result.body());
    }
}
