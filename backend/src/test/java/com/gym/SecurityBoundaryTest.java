package com.gym;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityBoundaryTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void plansEndpoint_isPubliclyAccessible() throws Exception {
        mockMvc.perform(get("/api/plans")).andExpect(status().isOk());
    }

    @Test
    void trainersEndpoint_isPubliclyAccessible() throws Exception {
        mockMvc.perform(get("/api/trainers")).andExpect(status().isOk());
    }

    @Test
    void adminSummary_withoutToken_isRejected() throws Exception {
        mockMvc.perform(get("/api/admin/summary")).andExpect(status().isForbidden());
    }

    @Test
    void listAllBookings_withoutToken_isRejected() throws Exception {
        // GET /api/booking now requires a logged-in user (see SecurityConfig).
        mockMvc.perform(get("/api/booking")).andExpect(status().isForbidden());
    }

    @Test
    void deletingATrainer_withoutAdminToken_isRejected() throws Exception {
        mockMvc.perform(delete("/api/admin/trainers/1")).andExpect(status().isForbidden());
    }
}
