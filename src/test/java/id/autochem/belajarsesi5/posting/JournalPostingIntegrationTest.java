package id.autochem.belajarsesi5.posting;

import com.jayway.jsonpath.JsonPath;
import id.autochem.belajarsesi5.FixedClockConfiguration;
import id.autochem.belajarsesi5.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, FixedClockConfiguration.class})
@DisplayName("Sesi 5 - Journal Posting, Reversal & General Ledger")
class JournalPostingIntegrationTest {

    private static final String MAKER = "accountant-it";
    private static final String CHECKER = "approver-it";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    String cash;
    String revenue;
    String expense;

    @BeforeEach
    void createIsolatedAccounts() throws Exception {
        cash = createAccount("Kas IT", "ASSET");
        revenue = createAccount("Pendapatan IT", "REVENUE");
        expense = createAccount("Beban IT", "EXPENSE");
    }

    // ------------------------------------------------------------------ happy path

    @Test
    @DisplayName("Saldo GL cocok dengan posted lines + saldo berjalan")
    void generalLedgerMatchesPostedLines() throws Exception {
        long sale = approvedJournal("2026-11-05", cash, revenue, "1500000.00");
        long rent = approvedJournal("2026-11-10", expense, cash, "400000.00");
        approvedJournal("2026-11-12", cash, revenue, "999.00"); // APPROVED tapi belum POSTED -> tidak masuk GL

        postJournal(sale, newKey()).andExpect(status().isOk())
                .andExpect(header().string("Idempotent-Replayed", "false"))
                .andExpect(jsonPath("$.status").value("POSTED"))
                .andExpect(jsonPath("$.ledgerEntries").value(2));
        postJournal(rent, newKey()).andExpect(status().isOk());

        mvc.perform(get("/api/general-ledger/{code}", cash).param("from", "2026-11-01").param("to", "2026-11-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openingBalance").value(0.00))
                .andExpect(jsonPath("$.entryCount").value(2))
                .andExpect(jsonPath("$.entries[0].runningBalance").value(1500000.00))
                .andExpect(jsonPath("$.entries[1].runningBalance").value(1100000.00))
                .andExpect(jsonPath("$.totalDebit").value(1500000.00))
                .andExpect(jsonPath("$.totalCredit").value(400000.00))
                .andExpect(jsonPath("$.closingBalance").value(1100000.00));

        // Saldo awal dari periode sebelumnya
        mvc.perform(get("/api/general-ledger/{code}", cash).param("from", "2026-11-06").param("to", "2026-11-30"))
                .andExpect(jsonPath("$.openingBalance").value(1500000.00))
                .andExpect(jsonPath("$.entryCount").value(1))
                .andExpect(jsonPath("$.closingBalance").value(1100000.00));

        // Akun pendapatan bersaldo normal kredit
        mvc.perform(get("/api/general-ledger/{code}", revenue).param("from", "2026-11-01").param("to", "2026-11-30"))
                .andExpect(jsonPath("$.closingBalance").value(-1500000.00))
                .andExpect(jsonPath("$.closingBalanceNormalSide").value(1500000.00));

        assertThat(ledgerSum(cash)).isEqualTo(postedLineSum(cash)).isEqualTo(1100000.0);
        mvc.perform(get("/api/general-ledger/verification"))
                .andExpect(jsonPath("$.matched").value(true))
                .andExpect(jsonPath("$.duplicatePostings").value(0));
    }

    @Test
    @DisplayName("GL data sampel (seed Flyway) sesuai perhitungan manual")
    void seededSampleLedger() throws Exception {
        mvc.perform(get("/api/general-ledger/1101").param("from", "2026-11-01").param("to", "2026-11-30"))
                .andExpect(jsonPath("$.openingBalance").value(0.00))
                .andExpect(jsonPath("$.entries[0].journalNo").value("JV-202611-00002"))
                .andExpect(jsonPath("$.entries[0].runningBalance").value(10000000.00))
                .andExpect(jsonPath("$.entries[1].runningBalance").value(25000000.00))
                .andExpect(jsonPath("$.entries[2].runningBalance").value(20000000.00));
        mvc.perform(get("/api/general-ledger/3101").param("from", "2026-11-01").param("to", "2026-11-30"))
                .andExpect(jsonPath("$.openingBalance").value(-100000000.00))
                .andExpect(jsonPath("$.entryCount").value(0));
        mvc.perform(get("/api/general-ledger").param("from", "2026-11-01").param("to", "2026-11-30"))
                .andExpect(jsonPath("$.balanced").value(true));
    }

    // ------------------------------------------------------------------ double posting

    @Nested
    @DisplayName("Double posting tidak menghasilkan saldo ganda")
    class DoublePosting {

        @Test
        @DisplayName("Retry dengan Idempotency-Key sama -> hasil sama, mutasi tidak bertambah")
        void sameKeyReplaysStoredResult() throws Exception {
            long id = approvedJournal("2026-11-15", cash, revenue, "250000.00");
            String key = newKey();

            String first = postJournal(id, key).andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            String second = postJournal(id, key).andExpect(status().isOk())
                    .andExpect(header().string("Idempotent-Replayed", "true"))
                    .andReturn().getResponse().getContentAsString();

            assertThat(second).isEqualTo(first);
            assertThat(ledgerRows(id)).isEqualTo(2);
            assertThat(ledgerSum(cash)).isEqualTo(250000.0);
        }

        @Test
        @DisplayName("Key berbeda untuk jurnal yang sudah POSTED -> 409, ledger tetap")
        void differentKeyIsRejectedByDomainStatus() throws Exception {
            long id = approvedJournal("2026-11-15", cash, revenue, "250000.00");
            postJournal(id, newKey()).andExpect(status().isOk());

            postJournal(id, newKey()).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"))
                    .andExpect(jsonPath("$.from").value("POSTED"));
            assertThat(ledgerRows(id)).isEqualTo(2);
        }

        @Test
        @DisplayName("Klik ganda bersamaan (key berbeda) -> hanya satu yang memposting")
        void concurrentPostingOnlyOneWins() throws Exception {
            long id = approvedJournal("2026-11-16", cash, revenue, "777000.00");
            List<Integer> statuses = runConcurrently(8, () -> postJournal(id, newKey()).andReturn());

            assertThat(statuses).filteredOn(s -> s == 200).hasSize(1);
            assertThat(statuses).filteredOn(s -> s == 409).hasSize(7);
            assertThat(ledgerRows(id)).isEqualTo(2);
            assertThat(ledgerSum(cash)).isEqualTo(777000.0);
        }

        @Test
        @DisplayName("Retry bersamaan dengan key sama -> satu eksekusi, sisanya replay")
        void concurrentSameKeyExecutesOnce() throws Exception {
            long id = approvedJournal("2026-11-16", cash, revenue, "125000.00");
            String key = newKey();
            List<Integer> statuses = runConcurrently(5, () -> postJournal(id, key).andReturn());

            assertThat(statuses).containsOnly(200);
            assertThat(ledgerRows(id)).isEqualTo(2);
        }

        @Test
        @DisplayName("Idempotency-Key dipakai ulang untuk jurnal lain -> 422")
        void keyReuseWithDifferentPayloadRejected() throws Exception {
            long first = approvedJournal("2026-11-17", cash, revenue, "1000.00");
            long other = approvedJournal("2026-11-17", cash, revenue, "2000.00");
            String key = newKey();
            postJournal(first, key).andExpect(status().isOk());

            postJournal(other, key).andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
            assertThat(ledgerRows(other)).isZero();
        }

        @Test
        @DisplayName("Tanpa Idempotency-Key -> 400")
        void missingKeyRejected() throws Exception {
            long id = approvedJournal("2026-11-17", cash, revenue, "1000.00");
            mvc.perform(post("/api/journals/{id}/post", id).header("X-User", CHECKER))
                    .andExpect(status().isBadRequest());
        }
    }

    // ------------------------------------------------------------------ business rules

    @Nested
    @DisplayName("Penolakan business rule")
    class BusinessRules {

        @Test
        @DisplayName("Jurnal tidak seimbang ditolak")
        void unbalancedRejected() throws Exception {
            long id = createJournal("2026-11-18", """
                    [{"accountCode":"%s","debit":1000},{"accountCode":"%s","credit":900}]
                    """.formatted(cash, revenue));
            mvc.perform(post("/api/journals/{id}/approve", id).header("X-User", CHECKER))
                    .andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("JOURNAL_UNBALANCED"));
        }

        @Test
        @DisplayName("Periode terkunci (Oktober 2026 CLOSED) ditolak")
        void closedPeriodRejected() throws Exception {
            long id = approvedJournal("2026-10-15", cash, revenue, "5000.00");
            postJournal(id, newKey()).andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("PERIOD_CLOSED"));
            assertThat(ledgerRows(id)).isZero();
            assertThat(journalStatus(id)).isEqualTo("APPROVED");
        }

        @Test
        @DisplayName("Akun nonaktif ditolak")
        void inactiveAccountRejected() throws Exception {
            long id = approvedJournal("2026-11-18", cash, revenue, "5000.00");
            mvc.perform(patch("/api/accounts/{code}/deactivate", revenue).header("X-User", "controller"))
                    .andExpect(status().isOk());

            postJournal(id, newKey()).andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("ACCOUNT_INACTIVE"));
            assertThat(ledgerRows(id)).isZero();
        }

        @Test
        @DisplayName("Tanggal posting di masa depan ditolak")
        void futureDatedRejected() throws Exception {
            long id = approvedJournal("2026-12-05", cash, revenue, "5000.00");
            postJournal(id, newKey()).andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("FUTURE_DATED"));
        }

        @Test
        @DisplayName("Jurnal DRAFT tidak bisa langsung diposting")
        void draftCannotBePosted() throws Exception {
            long id = createJournal("2026-11-18", balancedLines(cash, revenue, "100.00"));
            postJournal(id, newKey()).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));
        }

        @Test
        @DisplayName("Maker tidak boleh approve jurnalnya sendiri")
        void selfApprovalRejected() throws Exception {
            long id = createJournal("2026-11-18", balancedLines(cash, revenue, "100.00"));
            mvc.perform(post("/api/journals/{id}/approve", id).header("X-User", MAKER))
                    .andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("SEGREGATION_OF_DUTIES"));
        }

        @Test
        @DisplayName("APPROVED boleh dikembalikan ke DRAFT untuk revisi")
        void approvedCanReturnToDraft() throws Exception {
            long id = approvedJournal("2026-11-18", cash, revenue, "100.00");
            mvc.perform(post("/api/journals/{id}/return-to-draft", id).header("X-User", CHECKER)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"nominal salah\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("DRAFT"))
                    .andExpect(jsonPath("$.approvedBy").doesNotExist());
        }
    }

    // ------------------------------------------------------------------ reversal

    @Nested
    @DisplayName("Immutability & reversal")
    class Reversal {

        @Test
        @DisplayName("Reversal membuat jurnal pembalik dan saldo kembali nol")
        void reversalCreatesOppositeEntry() throws Exception {
            long id = approvedJournal("2026-11-20", cash, revenue, "300000.00");
            postJournal(id, newKey()).andExpect(status().isOk());

            MvcResult result = reverse(id, newKey(), "Salah akun pendapatan")
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.originalStatus").value("REVERSED"))
                    .andExpect(jsonPath("$.reversalStatus").value("POSTED"))
                    .andExpect(jsonPath("$.reversalDate").value("2026-11-27"))
                    .andReturn();
            long reversalId = ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.reversalId")).longValue();

            mvc.perform(get("/api/journals/{id}", reversalId))
                    .andExpect(jsonPath("$.reversalOf.id").value(id))
                    .andExpect(jsonPath("$.lines[0].accountCode").value(cash))
                    .andExpect(jsonPath("$.lines[0].credit").value(300000.00))
                    .andExpect(jsonPath("$.lines[1].debit").value(300000.00));
            mvc.perform(get("/api/journals/{id}", id))
                    .andExpect(jsonPath("$.status").value("REVERSED"))
                    .andExpect(jsonPath("$.reversedBy.id").value(reversalId))
                    .andExpect(jsonPath("$.lines[0].debit").value(300000.00)); // jurnal asli tetap utuh

            mvc.perform(get("/api/general-ledger/{code}", cash).param("from", "2026-11-01").param("to", "2026-11-30"))
                    .andExpect(jsonPath("$.entryCount").value(2))
                    .andExpect(jsonPath("$.closingBalance").value(0.00));
            mvc.perform(get("/api/journals/{id}/audit-trail", id))
                    .andExpect(jsonPath("$[-1].eventType").value("JOURNAL_REVERSED"));
        }

        @Test
        @DisplayName("Jurnal hanya bisa dibalik sekali; retry key sama di-replay")
        void reverseOnlyOnce() throws Exception {
            long id = approvedJournal("2026-11-20", cash, revenue, "1000.00");
            postJournal(id, newKey()).andExpect(status().isOk());
            String key = newKey();
            reverse(id, key, "duplikat").andExpect(status().isCreated());

            reverse(id, key, "duplikat").andExpect(status().isOk())
                    .andExpect(header().string("Idempotent-Replayed", "true"));
            reverse(id, newKey(), "duplikat").andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));
            assertThat(ledgerSum(cash)).isZero();
        }

        @Test
        @DisplayName("Jurnal POSTED tidak bisa diedit / di-reverse sebelum POSTED")
        void postedJournalIsImmutable() throws Exception {
            long id = approvedJournal("2026-11-20", cash, revenue, "1000.00");
            reverse(id, newKey(), "belum posted").andExpect(status().isConflict());
            postJournal(id, newKey()).andExpect(status().isOk());

            mvc.perform(put("/api/journals/{id}", id).header("X-User", MAKER)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(journalJson("2026-11-20", balancedLines(cash, revenue, "5.00"))))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("JOURNAL_NOT_EDITABLE"));
        }

        @Test
        @DisplayName("Tanggal reversal sebelum tanggal jurnal asal ditolak")
        void reversalDateBeforeOriginalRejected() throws Exception {
            long id = approvedJournal("2026-11-20", cash, revenue, "1000.00");
            postJournal(id, newKey()).andExpect(status().isOk());
            mvc.perform(post("/api/journals/{id}/reverse", id).header("X-User", "controller")
                            .header("Idempotency-Key", newKey()).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"reason\":\"x\",\"reversalDate\":\"2026-11-19\"}"))
                    .andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("INVALID_REVERSAL_DATE"));
        }

        @Test
        @DisplayName("Trigger DB menolak UPDATE ledger_entry")
        void ledgerIsImmutableInDatabase() throws Exception {
            long id = approvedJournal("2026-11-20", cash, revenue, "1000.00");
            postJournal(id, newKey()).andExpect(status().isOk());
            org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                            jdbc.update("UPDATE ledger_entry SET debit = 1 WHERE journal_id = ?", id))
                    .hasMessageContaining("immutable");
        }
    }

    // ------------------------------------------------------------------ helpers

    private String createAccount(String name, String type) throws Exception {
        String code = String.valueOf(ThreadLocalRandom.current().nextLong(100_000_000L, 999_999_999L));
        mvc.perform(post("/api/accounts").header("X-User", "admin").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"%s\",\"name\":\"%s\",\"accountType\":\"%s\"}".formatted(code, name, type)))
                .andExpect(status().isCreated());
        return code;
    }

    private static String balancedLines(String debitAccount, String creditAccount, String amount) {
        return """
                [{"accountCode":"%s","description":"debit","debit":%s},
                 {"accountCode":"%s","description":"kredit","credit":%s}]
                """.formatted(debitAccount, amount, creditAccount, amount);
    }

    private static String journalJson(String date, String lines) {
        return "{\"journalDate\":\"%s\",\"description\":\"Jurnal integration test\",\"lines\":%s}".formatted(date, lines);
    }

    private long createJournal(String date, String lines) throws Exception {
        MvcResult result = mvc.perform(post("/api/journals").header("X-User", MAKER)
                        .contentType(MediaType.APPLICATION_JSON).content(journalJson(date, lines)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private long approvedJournal(String date, String debitAccount, String creditAccount, String amount) throws Exception {
        long id = createJournal(date, balancedLines(debitAccount, creditAccount, amount));
        mvc.perform(post("/api/journals/{id}/approve", id).header("X-User", CHECKER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
        return id;
    }

    private ResultActions postJournal(long id, String key) throws Exception {
        return mvc.perform(post("/api/journals/{id}/post", id).header("X-User", CHECKER).header("Idempotency-Key", key));
    }

    private ResultActions reverse(long id, String key, String reason) throws Exception {
        return mvc.perform(post("/api/journals/{id}/reverse", id).header("X-User", "controller")
                .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"%s\"}".formatted(reason)));
    }

    private static String newKey() {
        return UUID.randomUUID().toString();
    }

    private int ledgerRows(long journalId) {
        return jdbc.queryForObject("SELECT count(*) FROM ledger_entry WHERE journal_id = ?", Integer.class, journalId);
    }

    private String journalStatus(long journalId) {
        return jdbc.queryForObject("SELECT status FROM journal_entry WHERE id = ?", String.class, journalId);
    }

    private double ledgerSum(String accountCode) {
        return jdbc.queryForObject("""
                SELECT coalesce(sum(l.debit - l.credit), 0) FROM ledger_entry l
                  JOIN account a ON a.id = l.account_id WHERE a.code = ?
                """, Double.class, accountCode);
    }

    private double postedLineSum(String accountCode) {
        return jdbc.queryForObject("""
                SELECT coalesce(sum(jl.debit - jl.credit), 0) FROM journal_line jl
                  JOIN journal_entry j ON j.id = jl.journal_id
                  JOIN account a ON a.id = jl.account_id
                 WHERE a.code = ? AND j.status IN ('POSTED', 'REVERSED')
                """, Double.class, accountCode);
    }

    private static List<Integer> runConcurrently(int threads, Callable<MvcResult> task) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            List<Future<MvcResult>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return task.call();
                }));
            }
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<MvcResult> f : futures) {
                statuses.add(f.get().getResponse().getStatus());
            }
            return statuses;
        }
    }
}
