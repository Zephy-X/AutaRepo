package cz.vsb.autarepo.autorepo.feature.reservation;

import cz.vsb.autarepo.autorepo.common.exception.CancellationWindowClosedException;
import cz.vsb.autarepo.autorepo.feature.user.User;
import cz.vsb.autarepo.autorepo.feature.user.UserRepository;
import cz.vsb.autarepo.autorepo.feature.vehicle.Vehicle;
import cz.vsb.autarepo.autorepo.feature.vehicle.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import javax.sql.DataSource;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * C09 / CR-08 acceptance tests (BR-03 v0.4): cancellation cut-off for CONFIRMED reservations.
 * Expected results come from AC-01..AC-07 in docs/intent-and-change.md, written in C08 before this code existed.
 *
 * <p>Integration boundary: real {@link ReservationService} -> JPA -> database, no mocks. No test-level
 * transaction, so every service call commits or rolls back on its own. The oracle for persisted state is
 * {@link #committedState}: plain SQL on a separate pooled connection, independent of the JPA session.</p>
 *
 * <p>The server clock is fixed at {@code NOW} = 2026-12-01 06:00 UTC; each case places the start time {@code S}
 * relative to it (for example "now = S - 1h" is {@code S = NOW + 1h}).</p>
 *
 * <p>Same isolated store as the C08 class: in-memory H2 by default, a dedicated disposable PostgreSQL database
 * when the C08_DB_* variables are set (see README, "Build, test and run").</p>
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${C08_DB_URL:jdbc:h2:mem:cr08cutoff;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_UPPER=false}",
        "spring.datasource.driver-class-name=${C08_DB_DRIVER:org.h2.Driver}",
        "spring.datasource.username=${C08_DB_USER:sa}",
        "spring.datasource.password=${C08_DB_PASSWORD:}",
        "spring.jpa.properties.hibernate.dialect=${C08_DB_DIALECT:org.hibernate.dialect.H2Dialect}",
        "autorepo.expiry-interval=3600000"
})
@ActiveProfiles("test")
@Import(ReservationC08BaselineIntegrationTest.FixedClockConfig.class)
class ReservationCr08CancellationCutoffIntegrationTest {

    static final LocalDateTime NOW = ReservationC08BaselineIntegrationTest.NOW;
    static final String CUTOFF_MESSAGE = "Confirmed reservations cannot be cancelled less than 2 hours before start.";

    @Autowired private ReservationService reservationService;
    @Autowired private ReservationRepository reservationRepository;
    @Autowired private VehicleRepository vehicleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private DataSource dataSource;
    @Autowired private WebApplicationContext webApplicationContext;

    private JdbcTemplate jdbc;
    private MockMvc mockMvc;
    private Vehicle r1;
    private User user;

    @BeforeEach
    void resetIsolatedStore() {
        reservationRepository.deleteAll();
        vehicleRepository.deleteAll();
        userRepository.deleteAll();

        user = userRepository.save(User.builder()
                .fullName("CR08 Tester").email("cr08@example.com").driverLicenseNumber("CR08-001").build());
        r1 = vehicleRepository.save(Vehicle.builder()
                .brand("Skoda").model("Octavia").year(2024).vin("VIN-CR08-R1").licensePlate("CR08-R1")
                .isActive(true).requiresApproval(false).build());

        jdbc = new JdbcTemplate(dataSource);
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    @DisplayName("AC-01 positive: CONFIRMED at now = S-2h-1min -> CANCELLED committed, OP-02 reports AVAILABLE")
    void ac01_cancelJustBeforeCutoffSucceeds() {
        LocalDateTime s = NOW.plusHours(2).plusMinutes(1);
        Reservation b = persist(s, s.plusHours(2), ReservationState.CONFIRMED);
        assertThat(committedState(b)).isEqualTo("CONFIRMED");
        assertThat(reservationService.checkAvailabilityStatus(r1.getId(), s, s.plusHours(2))).isEqualTo("UNAVAILABLE");

        reservationService.cancelReservation(b.getId());

        assertThat(committedState(b)).isEqualTo("CANCELLED");
        assertThat(reservationService.checkAvailabilityStatus(r1.getId(), s, s.plusHours(2))).isEqualTo("AVAILABLE");
    }

    @Test
    @DisplayName("AC-02 negative: CONFIRMED at now = S-1h -> CANCELLATION_CUTOFF_REACHED, still CONFIRMED, interval still blocked")
    void ac02_cancelInsideCutoffRejected() {
        LocalDateTime s = NOW.plusHours(1);
        Reservation b = persist(s, s.plusHours(2), ReservationState.CONFIRMED);

        assertThatThrownBy(() -> reservationService.cancelReservation(b.getId()))
                .isInstanceOf(CancellationWindowClosedException.class)
                .hasMessage("CANCELLATION_CUTOFF_REACHED");

        assertThat(committedState(b)).isEqualTo("CONFIRMED");
        // OP-02 itself refuses a query that starts in less than MIN_LEAD_TIME (INSUFFICIENT_LEAD_TIME),
        // so at S-1h the blocking oracle is the committed conflict row read directly.
        assertThat(blockingRowsFor(s, s.plusHours(2))).isEqualTo(1);
    }

    @Test
    @DisplayName("AC-03 boundary: CONFIRMED at exactly now = S-2h -> rejected, still CONFIRMED, OP-02 reports UNAVAILABLE (C09-R3)")
    void ac03_cancelExactlyAtCutoffRejected() {
        LocalDateTime s = NOW.plusHours(2);
        Reservation b = persist(s, s.plusHours(2), ReservationState.CONFIRMED);

        assertThatThrownBy(() -> reservationService.cancelReservation(b.getId()))
                .isInstanceOf(CancellationWindowClosedException.class)
                .hasMessage("CANCELLATION_CUTOFF_REACHED");

        assertThat(committedState(b)).isEqualTo("CONFIRMED");
        assertThat(reservationService.checkAvailabilityStatus(r1.getId(), s, s.plusHours(2))).isEqualTo("UNAVAILABLE");
    }

    @Test
    @DisplayName("AC-04 boundary: CONFIRMED at now = S -> CANCELLATION_WINDOW_CLOSED (code unchanged), still CONFIRMED")
    void ac04_cancelAtStartKeepsOldCode() {
        Reservation b = persist(NOW, NOW.plusHours(2), ReservationState.CONFIRMED);

        assertThatThrownBy(() -> reservationService.cancelReservation(b.getId()))
                .isInstanceOf(CancellationWindowClosedException.class)
                .hasMessage("CANCELLATION_WINDOW_CLOSED");

        assertThat(committedState(b)).isEqualTo("CONFIRMED");
    }

    @Test
    @DisplayName("AC-05 regression: DRAFT and PENDING_APPROVAL at now = S-1h still cancel; at now = S -> CANCELLATION_WINDOW_CLOSED")
    void ac05_draftAndPendingKeepStartTimeRule() {
        LocalDateTime s = NOW.plusHours(1);
        Reservation draft = persist(s, s.plusHours(2), ReservationState.DRAFT);
        Reservation pending = persist(s, s.plusHours(2), ReservationState.PENDING_APPROVAL, s);

        reservationService.cancelReservation(draft.getId());
        reservationService.cancelReservation(pending.getId());
        assertThat(committedState(draft)).isEqualTo("CANCELLED");
        assertThat(committedState(pending)).isEqualTo("CANCELLED");

        Reservation draftAtStart = persist(NOW, NOW.plusHours(2), ReservationState.DRAFT);
        Reservation pendingAtStart = persist(NOW, NOW.plusHours(2), ReservationState.PENDING_APPROVAL, NOW.plusHours(1));
        for (Reservation r : new Reservation[]{draftAtStart, pendingAtStart}) {
            assertThatThrownBy(() -> reservationService.cancelReservation(r.getId()))
                    .isInstanceOf(CancellationWindowClosedException.class)
                    .hasMessage("CANCELLATION_WINDOW_CLOSED");
        }
        assertThat(committedState(draftAtStart)).isEqualTo("DRAFT");
        assertThat(committedState(pendingAtStart)).isEqualTo("PENDING_APPROVAL");
    }

    @Test
    @DisplayName("AC-07 regression: re-cancel -> ALREADY_CANCELLED; REJECTED / EXPIRED -> INVALID_STATE_TRANSITION; rows unchanged")
    void ac07_terminalStatesUnchanged() {
        LocalDateTime s = NOW.plusDays(1);
        Reservation cancelled = persist(s, s.plusHours(2), ReservationState.CANCELLED);
        Reservation rejected = persist(s, s.plusHours(2), ReservationState.REJECTED);
        Reservation expired = persist(s, s.plusHours(2), ReservationState.EXPIRED);

        assertThatThrownBy(() -> reservationService.cancelReservation(cancelled.getId()))
                .isInstanceOf(IllegalStateException.class).hasMessage("ALREADY_CANCELLED");
        assertThatThrownBy(() -> reservationService.cancelReservation(rejected.getId()))
                .isInstanceOf(IllegalStateException.class).hasMessage("INVALID_STATE_TRANSITION");
        assertThatThrownBy(() -> reservationService.cancelReservation(expired.getId()))
                .isInstanceOf(IllegalStateException.class).hasMessage("INVALID_STATE_TRANSITION");

        assertThat(committedState(cancelled)).isEqualTo("CANCELLED");
        assertThat(committedState(rejected)).isEqualTo("REJECTED");
        assertThat(committedState(expired)).isEqualTo("EXPIRED");
    }

    @Test
    @DisplayName("AC-02 over HTTP: POST /reservations/{id}/cancel inside the cut-off -> redirect with the cut-off message, still CONFIRMED; UI offers no cancel")
    void ac02_httpCancelInsideCutoffShowsMessageAndKeepsState() throws Exception {
        LocalDateTime s = NOW.plusHours(1);
        Reservation b = persist(s, s.plusHours(2), ReservationState.CONFIRMED);

        mockMvc.perform(post("/reservations/{id}/cancel", b.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("errorMessage", containsString(CUTOFF_MESSAGE)));
        assertThat(committedState(b)).isEqualTo("CONFIRMED");

        // List: the Cancel button for this row is disabled by the service-computed flag (fixed server clock).
        mockMvc.perform(get("/reservations"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cancellation window closed (confirmed reservations: 2 hours before start)")));
        // Detail: no cancel form at all.
        mockMvc.perform(get("/reservations/{id}", b.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("/reservations/" + b.getId() + "/cancel"))));
    }

    @Test
    @DisplayName("C09-R1: confirming a standard DRAFT over HTTP warns about the cut-off and commits CONFIRMED")
    void r1_confirmWarnsAboutCutoff() throws Exception {
        LocalDateTime s = NOW.plusDays(1);
        Reservation draft = persist(s, s.plusHours(2), ReservationState.DRAFT);

        mockMvc.perform(post("/reservations/{id}/confirm", draft.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("successMessage", containsString("less than 2 hours before its start")));
        assertThat(committedState(draft)).isEqualTo("CONFIRMED");

        // Outside the cut-off the cancel control is still offered on the detail page.
        mockMvc.perform(get("/reservations/{id}", draft.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/reservations/" + draft.getId() + "/cancel")));
    }

    // --- helpers ---

    private Reservation persist(LocalDateTime start, LocalDateTime end, ReservationState state) {
        return persist(start, end, state, null);
    }

    private Reservation persist(LocalDateTime start, LocalDateTime end, ReservationState state, LocalDateTime reviewDeadline) {
        return reservationRepository.save(Reservation.builder()
                .vehicle(r1).user(user).startTime(start).endTime(end)
                .state(state).createdAt(NOW.minusDays(1))
                .submittedAt(state == ReservationState.PENDING_APPROVAL ? NOW.minusHours(1) : null)
                .reviewDeadline(reviewDeadline)
                .build());
    }

    /** Independent oracle: committed row state via plain SQL, bypassing the JPA session. */
    private String committedState(Reservation r) {
        return jdbc.queryForObject("select state from reservations where id = ?", String.class, r.getId());
    }

    /** BR-02 blocking rows (CONFIRMED / PENDING_APPROVAL) of R1 overlapping [start, end), via plain SQL. */
    private int blockingRowsFor(LocalDateTime start, LocalDateTime end) {
        Integer count = jdbc.queryForObject(
                "select count(*) from reservations where vehicle_id = ? and state in ('CONFIRMED','PENDING_APPROVAL')"
                        + " and start_time < ? and end_time > ?",
                Integer.class, r1.getId(), end, start);
        return count == null ? 0 : count;
    }
}
