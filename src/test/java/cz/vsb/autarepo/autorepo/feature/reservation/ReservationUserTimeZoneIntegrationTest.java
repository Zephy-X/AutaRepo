package cz.vsb.autarepo.autorepo.feature.reservation;

import cz.vsb.autarepo.autorepo.common.time.UserTime;
import cz.vsb.autarepo.autorepo.feature.user.User;
import cz.vsb.autarepo.autorepo.feature.user.UserRepository;
import cz.vsb.autarepo.autorepo.feature.vehicle.Vehicle;
import cz.vsb.autarepo.autorepo.feature.vehicle.VehicleRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * DEF-C09-01: form times are entered and shown in the viewer's zone, stored and compared as UTC.
 * The server clock is fixed at {@code NOW} = 2026-12-01 06:00 UTC = 07:00 in Prague.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:usertimezone;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_UPPER=false",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "autorepo.expiry-interval=3600000"
})
@ActiveProfiles("test")
@Import(ReservationC08BaselineIntegrationTest.FixedClockConfig.class)
class ReservationUserTimeZoneIntegrationTest {

    @Autowired private ReservationRepository reservationRepository;
    @Autowired private VehicleRepository vehicleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;
    private Vehicle vehicle;
    private User user;

    @BeforeEach
    void resetIsolatedStore() {
        reservationRepository.deleteAll();
        vehicleRepository.deleteAll();
        userRepository.deleteAll();

        user = userRepository.save(User.builder()
                .fullName("Zone Tester").email("tz@example.com").driverLicenseNumber("TZ-001").build());
        vehicle = vehicleRepository.save(Vehicle.builder()
                .brand("Skoda").model("Octavia").year(2024).vin("VIN-TZ-R1").licensePlate("TZ-R1")
                .isActive(true).requiresApproval(false).build());
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void createStoresUtcAndShowsViewerTime() throws Exception {
        mockMvc.perform(create(15, 17).cookie(zone("Europe/Prague"))).andExpect(status().is3xxRedirection());

        Reservation saved = reservationRepository.findAll().get(0);
        assertThat(saved.getStartTime()).isEqualTo(LocalDateTime.of(2026, 12, 1, 14, 0));
        assertThat(saved.getEndTime()).isEqualTo(LocalDateTime.of(2026, 12, 1, 16, 0));

        mockMvc.perform(get("/reservations").cookie(zone("Europe/Prague")))
                .andExpect(content().string(containsString("01.12.2026 15:00")));
        mockMvc.perform(get("/reservations/{id}", saved.getId()).cookie(zone("Asia/Tokyo")))
                .andExpect(content().string(containsString("01.12.2026 23:00")));
        mockMvc.perform(get("/reservations/approvals").cookie(zone("Asia/Tokyo")))
                .andExpect(content().string(containsString("Times shown in Asia/Tokyo")));
    }

    @Test
    void withoutCookieTimesAreReadAsPrague() throws Exception {
        mockMvc.perform(create(15, 17)).andExpect(status().is3xxRedirection());

        assertThat(reservationRepository.findAll().get(0).getStartTime())
                .isEqualTo(LocalDateTime.of(2026, 12, 1, 14, 0));
    }

    @Test
    void pastCheckUsesTheViewersZone() throws Exception {
        // 07:00 Prague is exactly "now", so it is not in the future even though 07:00 UTC would be.
        mockMvc.perform(create(7, 9).cookie(zone("Europe/Prague"))).andExpect(status().isOk());

        assertThat(reservationRepository.findAll()).isEmpty();
    }

    @Test
    void availabilityCheckConvertsToUtc() throws Exception {
        reservationRepository.save(Reservation.builder()
                .vehicle(vehicle).user(user)
                .startTime(LocalDateTime.of(2026, 12, 1, 14, 0))
                .endTime(LocalDateTime.of(2026, 12, 1, 16, 0))
                .state(ReservationState.CONFIRMED)
                .createdAt(ReservationC08BaselineIntegrationTest.NOW)
                .build());

        // 17:00-18:00 Prague starts exactly when the booking ends; 16:00-17:00 Prague overlaps it.
        mockMvc.perform(availability(17, 18).cookie(zone("Europe/Prague")))
                .andExpect(content().string(containsString(">AVAILABLE<")));
        mockMvc.perform(availability(16, 17).cookie(zone("Europe/Prague")))
                .andExpect(content().string(containsString(">UNAVAILABLE<")));
    }

    private MockHttpServletRequestBuilder create(int startHour, int endHour) {
        return withForm(post("/reservations"), startHour, endHour);
    }

    private MockHttpServletRequestBuilder availability(int startHour, int endHour) {
        return withForm(post("/reservations/availability").header("HX-Request", "true"), startHour, endHour);
    }

    private MockHttpServletRequestBuilder withForm(MockHttpServletRequestBuilder request, int startHour, int endHour) {
        return request
                .param("vehicleId", vehicle.getId().toString())
                .param("userId", user.getId().toString())
                .param("startDate", "2026-12-01")
                .param("startHour", String.valueOf(startHour))
                .param("endDate", "2026-12-01")
                .param("endHour", String.valueOf(endHour));
    }

    private static Cookie zone(String name) {
        return new Cookie(UserTime.COOKIE, name);
    }
}
