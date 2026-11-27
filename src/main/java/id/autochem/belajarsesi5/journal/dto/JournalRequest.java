package id.autochem.belajarsesi5.journal.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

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
public record JournalRequest(
        @NotNull LocalDate journalDate,
        @NotBlank @Size(max = 255) String description,
        @NotEmpty @Size(min = 2, message = "jurnal minimal 2 baris") List<@Valid JournalLineRequest> lines) {
}
