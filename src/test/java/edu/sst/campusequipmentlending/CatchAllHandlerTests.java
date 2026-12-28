package edu.sst.campusequipmentlending;

import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.anEmptyMap;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.sst.campusequipmentlending.service.LendingDeskProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Simulates an unexpected failure deep in the service layer (e.g. the database going away) and
 * checks that {@code GlobalExceptionHandler.catchAll} returns a safe 500 without leaking details.
 */
@SpringBootTest
class CatchAllHandlerTests {

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private LendingDeskProfileService profileService;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void unexpectedServiceFailureReturnsGeneric500() throws Exception {
        given(profileService.findAll(anyInt(), anyInt()))
                .willThrow(new DataAccessResourceFailureException("Connection refused: db-internal-host:5432"));

        mvc.perform(get("/api/profiles"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$", aMapWithSize(4)))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors", anEmptyMap()))
                .andExpect(content().string(not(containsString("db-internal-host"))));
    }

    @Test
    void unexpectedRuntimeExceptionReturnsGeneric500() throws Exception {
        given(profileService.findById(1L)).willThrow(new NullPointerException("boom"));

        mvc.perform(get("/api/profiles/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(content().string(not(containsString("boom"))));
    }
}
