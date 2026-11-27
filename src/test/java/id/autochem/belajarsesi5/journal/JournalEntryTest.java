package id.autochem.belajarsesi5.journal;

import id.autochem.belajarsesi5.account.Account;
import id.autochem.belajarsesi5.account.AccountType;
import id.autochem.belajarsesi5.common.exception.BusinessException;
import id.autochem.belajarsesi5.common.exception.ErrorCode;
import id.autochem.belajarsesi5.common.exception.InvalidJournalTransitionException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Created by IntelliJ IDEA.
 * Project : belajar-sesi5
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 27/11/26
 * Time: 18.27
 */
class JournalEntryTest {

    private static final Instant NOW = Instant.parse("2026-11-27T03:00:00Z");
    private final Account cash = Account.create("1101", "Kas", AccountType.ASSET, null);
    private final Account revenue = Account.create("4101", "Pendapatan", AccountType.REVENUE, null);

    private JournalEntry balancedDraft() {
        JournalEntry entry = JournalEntry.draft("JV-TEST-1", LocalDate.of(2026, 11, 10), "Penjualan", "maker", NOW);
        entry.addLine(new JournalLine(cash, "kas", new BigDecimal("1000"), null));
        entry.addLine(new JournalLine(revenue, "penjualan", null, new BigDecimal("1000")));
        return entry;
    }

    @Test
    void approveThenPostThenReverseFollowsLifecycle() {
        JournalEntry entry = balancedDraft();
        entry.approve("checker", NOW);
        entry.markPosted("checker", NOW);
        entry.markReversed("controller", NOW);

        assertThat(entry.getStatus()).isEqualTo(JournalStatus.REVERSED);
        assertThat(entry.getApprovedBy()).isEqualTo("checker");
        assertThat(entry.getReversedBy()).isEqualTo("controller");
    }

    @Test
    void makerCannotApproveOwnJournal() {
        JournalEntry entry = balancedDraft();
        assertThatThrownBy(() -> entry.approve("maker", NOW))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo(ErrorCode.SEGREGATION_OF_DUTIES);
    }

    @Test
    void unbalancedJournalCannotBeApproved() {
        JournalEntry entry = JournalEntry.draft("JV-TEST-2", LocalDate.of(2026, 11, 10), "x", "maker", NOW);
        entry.addLine(new JournalLine(cash, null, new BigDecimal("1000"), null));
        entry.addLine(new JournalLine(revenue, null, null, new BigDecimal("900")));

        assertThat(entry.isBalanced()).isFalse();
        assertThatThrownBy(() -> entry.approve("checker", NOW))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo(ErrorCode.JOURNAL_UNBALANCED);
    }

    @Test
    void postedJournalIsImmutable() {
        JournalEntry entry = balancedDraft();
        entry.approve("checker", NOW);
        entry.markPosted("checker", NOW);

        assertThatThrownBy(() -> entry.addLine(new JournalLine(cash, null, BigDecimal.ONE, null)))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo(ErrorCode.JOURNAL_NOT_EDITABLE);
        assertThatThrownBy(() -> entry.updateHeader(LocalDate.of(2026, 11, 11), "ubah"))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(entry::returnToDraft).isInstanceOf(InvalidJournalTransitionException.class);
    }

    @Test
    void cannotPostDraftDirectly() {
        JournalEntry entry = balancedDraft();
        assertThatThrownBy(() -> entry.markPosted("checker", NOW))
                .isInstanceOf(InvalidJournalTransitionException.class);
    }

    @Test
    void lineMustBeEitherDebitOrCredit() {
        assertThatThrownBy(() -> new JournalLine(cash, null, BigDecimal.TEN, BigDecimal.TEN))
                .extracting("code").isEqualTo(ErrorCode.INVALID_LINE_AMOUNT);
        assertThatThrownBy(() -> new JournalLine(cash, null, BigDecimal.ZERO, BigDecimal.ZERO))
                .extracting("code").isEqualTo(ErrorCode.INVALID_LINE_AMOUNT);
        assertThatThrownBy(() -> new JournalLine(cash, null, new BigDecimal("-5"), null))
                .extracting("code").isEqualTo(ErrorCode.INVALID_LINE_AMOUNT);
    }

    @Test
    void reversedLineSwapsDebitAndCredit() {
        JournalLine line = new JournalLine(cash, "kas", new BigDecimal("250.50"), null);
        JournalLine reversed = line.reversed();
        assertThat(reversed.getDebit()).isEqualByComparingTo("0");
        assertThat(reversed.getCredit()).isEqualByComparingTo("250.50");
        assertThat(reversed.getAccount()).isSameAs(cash);
    }
}
