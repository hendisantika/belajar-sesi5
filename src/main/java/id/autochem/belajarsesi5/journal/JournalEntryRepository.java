package id.autochem.belajarsesi5.journal;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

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
public interface JournalEntryRepository extends JpaRepository<JournalEntry, Long>,
        JpaSpecificationExecutor<JournalEntry> {

    /**
     * SELECT ... FOR UPDATE: mencegah dua transaksi memproses jurnal yang sama bersamaan.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "5000"))
    @Query("select j from JournalEntry j where j.id = :id")
    Optional<JournalEntry> findByIdForUpdate(@Param("id") Long id);

    Optional<JournalEntry> findByJournalNumber(String journalNumber);

    Optional<JournalEntry> findByReversalOf(JournalEntry original);

    @Query(value = "select nextval('journal_number_seq')", nativeQuery = true)
    long nextJournalSequence();
}
