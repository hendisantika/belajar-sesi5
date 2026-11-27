package id.autochem.belajarsesi5.journal;

import id.autochem.belajarsesi5.common.exception.InvalidJournalTransitionException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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
class JournalStatusTest {

    @ParameterizedTest(name = "{0} -> {1} diizinkan")
    @CsvSource({"DRAFT,APPROVED", "APPROVED,POSTED", "APPROVED,DRAFT", "POSTED,REVERSED"})
    void allowedTransitions(JournalStatus from, JournalStatus to) {
        assertThat(from.canTransitionTo(to)).isTrue();
        assertThat(from.transitionTo(to)).isEqualTo(to);
    }

    @ParameterizedTest(name = "{0} -> {1} ditolak")
    @CsvSource({
            "DRAFT,POSTED", "DRAFT,REVERSED", "DRAFT,DRAFT",
            "APPROVED,REVERSED", "APPROVED,APPROVED",
            "POSTED,DRAFT", "POSTED,APPROVED", "POSTED,POSTED",
            "REVERSED,DRAFT", "REVERSED,APPROVED", "REVERSED,POSTED", "REVERSED,REVERSED"})
    void illegalTransitions(JournalStatus from, JournalStatus to) {
        assertThat(from.canTransitionTo(to)).isFalse();
        assertThatThrownBy(() -> from.transitionTo(to))
                .isInstanceOf(InvalidJournalTransitionException.class)
                .hasMessage(from + " -> " + to + " tidak diizinkan");
    }

    @Test
    void reversedIsFinal() {
        assertThat(JournalStatus.REVERSED.allowedTransitions()).isEmpty();
    }

    @Test
    void onlyDraftIsEditableAndOnlyPostedOrReversedInLedger() {
        assertThat(JournalStatus.DRAFT.isEditable()).isTrue();
        assertThat(JournalStatus.APPROVED.isEditable()).isFalse();
        assertThat(JournalStatus.POSTED.isInLedger()).isTrue();
        assertThat(JournalStatus.REVERSED.isInLedger()).isTrue();
        assertThat(JournalStatus.APPROVED.isInLedger()).isFalse();
    }
}
