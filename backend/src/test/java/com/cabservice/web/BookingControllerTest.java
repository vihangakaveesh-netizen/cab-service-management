package com.cabservice.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cabservice.config.DemoDataSeeder;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BookingControllerTest {

    private static final String DEMO_PASSWORD = "Demo@12345";
    private static final String BOOKING_JSON = """
            {"vehicleType":"Car","pickupLat":6.9271,"pickupLng":79.8612,
             "dropoffLat":6.9022,"dropoffLng":79.9000}
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    private String login(String email, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return mapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private long createBooking(String token) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/bookings")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BOOKING_JSON))
                .andExpect(status().isCreated())
                .andReturn();
        return mapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void loginRejectsWrongPassword() throws Exception {
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + DemoDataSeeder.CUSTOMER_EMAIL + "\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void bookingsRequireAuthentication() throws Exception {
        mvc.perform(get("/api/v1/bookings")).andExpect(status().isUnauthorized());
    }

    @Test
    void customerBookingAutoAssignsNearestCar() throws Exception {
        String token = login(DemoDataSeeder.CUSTOMER_EMAIL, DEMO_PASSWORD);
        mvc.perform(post("/api/v1/bookings")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BOOKING_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.driver.name").value("Kamal Perera"))
                .andExpect(jsonPath("$.currency").value("LKR"));
    }

    @Test
    void dispatcherDrivesBookingThroughLifecycle() throws Exception {
        String customer = login(DemoDataSeeder.CUSTOMER_EMAIL, DEMO_PASSWORD);
        String dispatcher = login(DemoDataSeeder.DISPATCHER_EMAIL, DEMO_PASSWORD);
        long id = createBooking(customer);

        mvc.perform(patch("/api/v1/bookings/" + id + "/status")
                        .header("Authorization", "Bearer " + dispatcher)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        mvc.perform(patch("/api/v1/bookings/" + id + "/status")
                        .header("Authorization", "Bearer " + dispatcher)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mvc.perform(patch("/api/v1/bookings/" + id + "/status")
                        .header("Authorization", "Bearer " + dispatcher)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void customerCanOnlyCancelAndCannotListDrivers() throws Exception {
        String customer = login(DemoDataSeeder.CUSTOMER_EMAIL, DEMO_PASSWORD);
        long id = createBooking(customer);

        mvc.perform(patch("/api/v1/bookings/" + id + "/status")
                        .header("Authorization", "Bearer " + customer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/drivers").header("Authorization", "Bearer " + customer))
                .andExpect(status().isForbidden());

        mvc.perform(patch("/api/v1/bookings/" + id + "/status")
                        .header("Authorization", "Bearer " + customer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void publicFareAndHealthContractsStayAvailable() throws Exception {
        mvc.perform(get("/api/v1/fare").param("vehicleType", "Car").param("distanceKm", "12.5").param("peak", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFareLkr").value(1687.5));
        mvc.perform(get("/api/v1/fare").param("vehicleType", "Spaceship").param("distanceKm", "5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
        mvc.perform(get("/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ok"));
        mvc.perform(get("/api/v1/metrics")).andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("cab-service"));
    }

    @Test
    void soapContractReturnsWsdlAndQuote() throws Exception {
        mvc.perform(get("/soap/fare").param("wsdl", ""))
                .andExpect(status().isOk());
        String envelope = "<soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\" "
                + "xmlns:tns=\"http://cabservice.com/soap/fare\"><soapenv:Body><tns:FareQuoteRequest>"
                + "<vehicleType>Car</vehicleType><distanceKm>12.5</distanceKm><peak>true</peak>"
                + "</tns:FareQuoteRequest></soapenv:Body></soapenv:Envelope>";
        MvcResult result = mvc.perform(post("/soap/fare")
                        .contentType("text/xml; charset=UTF-8")
                        .header("SOAPAction", "GetFareQuote")
                        .content(envelope))
                .andExpect(status().isOk())
                .andReturn();
        String body = result.getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertTrue(body.contains("<totalFareLkr>2109.38</totalFareLkr>"), body);
    }
}
