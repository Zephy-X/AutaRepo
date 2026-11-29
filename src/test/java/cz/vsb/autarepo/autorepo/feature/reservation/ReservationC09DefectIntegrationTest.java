package cz.vsb.autarepo.autorepo.feature.reservation;

import cz.vsb.autarepo.autorepo.feature.user.User;
import cz.vsb.autarepo.autorepo.feature.user.UserRepository;
import cz.vsb.autarepo.autorepo.feature.vehicle.Vehicle;
import cz.vsb.autarepo.autorepo.feature.vehicle.VehicleRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * DEF-C09-02..04. The server clock is fixed at {@code NOW} = 2026-12-01 06:00 UTC. No test-level transaction;
 * the concurrency cases hold one transaction open while a second thread runs the competing operation.
 * In-memory H2 by default, the disposable PostgreSQL database when the C08_DB_* variables are set.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${C08_DB_URL:jdbc:h2:mem:c09defects;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_UPPER=false;LOCK_TIMEOUT=10000}",
        "spring.datasource.driver-class-name=${C08_DB_DRIVER:org.h2.Driver}",
        "spring.datasource.username=${C08_DB_USER:sa}",
        "spring.datasource.password=${C08_DB_PASSWORD:}",
        "spring.jpa.properties.hibernate.dialect=${C08_DB_DIALECT:org.hibernate.dialect.H2Dialect}",
        "autorepo.expiry-interval=3600000"
})
@ActiveProfiles("test")
@Import(ReservationC08BaselineIntegrationTest.FixedClockConfig.class)
class ReservationC09DefectIntegrationTest {

    private static final LocalDateTime NOW = ReservationC08BaselineIntegrationTest.NOW;

    @Autowired private ReservationService reservationService;
    @Autowired private ReservationRepository reservationRepository;
    @Autowired private VehicleRepository vehicleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private WebApplicationContext webApplicationContext;

    private final ExecutorService otherThread = Executors.newSingleThreadExecutor();
    private Vehicle vehicle;
    private User user;

    @BeforeEach
    void resetIsolatedStore() {
        reservationRepository.deleteAll();
        vehicleRepository.deleteAll();
        userRepository.deleteAll();

        user = userRepository.save(User.builder()
                .fullName("C09 Tester").email("c09@example.com").driverLicenseNumber("C09-001").build());
        vehicle = vehicleRepository.save(Vehicle.builder()
                .brand("Skoda").model("Superb").year(2024).vin("VIN-C09-R1").licensePlate("C09-R1")
                .isActive(true).requiresApproval(true).build());
    }

    @AfterEach
    void stopThread() {
        otherThread.shutdownNow();
    }

    @Test
    @DisplayName("DEF-C09-02: reject at the start time is refused and the request stays pending")
    void rejectAtStartTimeIsRefused() {
        Reservation pending = pending(NOW, NOW.plusDays(1));

        assertThatThrownBy(() -> reservationService.rejectReservation(pending.getId()))
                .hasMessage("REJECTION_WINDOW_CLOSED");
        assertThat(state(pending)).isEqualTo(ReservationState.PENDING_APPROVAL);
    }

    @Test
    @DisplayName("DEF-C09-03: draft for an inactive car re-renders the form with a readable message")
    void draftForInactiveCarShowsMessage() throws Exception {
        vehicle.setActive(false);
        vehicleRepository.save(vehicle);
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();

        for (boolean htmx : new boolean[]{true, false}) {
            var request = post("/reservations")
                    .param("vehicleId", vehicle.getId().toString())
                    .param("userId", user.getId().toString())
                    .param("startDate", "2026-12-05").param("startHour", "10")
                    .param("endDate", "2026-12-05").param("endHour", "12");
            if (htmx) {
                request.header("HX-Request", "true");
            }
            mockMvc.perform(request)
                    .andExpect(status().isOk())
                    .andExpect(view().name(htmx ? "feature/reservation/list :: section" : "feature/reservation/list"))
                    .andExpect(content().string(containsString("Vehicle is inactive and cannot be reserved.")));
        }
        assertThat(reservationRepository.findAll()).isEmpty();
    }

    @Test
    @DisplayName("DEF-C09-04: reject racing the expiry sweep waits for it and is refused")
    void rejectWaitsForRunningExpirySweep() throws Exception {
        Reservation pending = pending(NOW.plusDays(1), NOW.minusMinutes(1));

        Future<?> reject = runWhileHolding(
                reservationService::expireStaleReservations,
                () -> reservationService.rejectReservation(pending.getId()));

        assertThatThrownBy(() -> reject.get(10, TimeUnit.SECONDS))
                .isInstanceOf(ExecutionException.class)
                .hasRootCauseMessage("INVALID_STATE_TRANSITION");
        assertThat(state(pending)).isEqualTo(ReservationState.EXPIRED);
    }

    @Test
    @DisplayName("DEF-C09-04: expiry sweep racing a reject waits for it and leaves REJECTED")
    void expirySweepWaitsForRunningReject() throws Exception {
        Reservation pending = pending(NOW.plusDays(1), NOW.minusMinutes(1));

        Future<?> sweep = runWhileHolding(
                () -> reservationService.rejectReservation(pending.getId()),
                reservationService::expireStaleReservations);

        sweep.get(10, TimeUnit.SECONDS);
        assertThat(state(pending)).isEqualTo(ReservationState.REJECTED);
    }

    /** Runs {@code first} in an open transaction, starts {@code second} on another thread, then commits. */
    private Future<?> runWhileHolding(Runnable first, Runnable second) {
        return new TransactionTemplate(transactionManager).execute(tx -> {
            first.run();
            Future<?> future = otherThread.submit(second);
            // The competing operation must not finish while the first one is uncommitted.
            assertThatThrownBy(() -> future.get(700, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
            return future;
        });
    }

    private Reservation pending(LocalDateTime start, LocalDateTime reviewDeadline) {
        return reservationRepository.save(Reservation.builder()
                .vehicle(vehicle).user(user)
                .startTime(start).endTime(start.plusHours(2))
                .state(ReservationState.PENDING_APPROVAL)
                .createdAt(NOW.minusDays(2)).submittedAt(NOW.minusDays(2))
                .reviewDeadline(reviewDeadline)
                .build());
    }

    private ReservationState state(Reservation reservation) {
        return reservationRepository.findById(reservation.getId()).orElseThrow().getState();
    }
}
