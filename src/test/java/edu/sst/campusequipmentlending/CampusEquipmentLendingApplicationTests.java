package edu.sst.campusequipmentlending;

import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class CampusEquipmentLendingApplicationTests {

    private static final String PROFILE_JSON = """
            {
              "deskName": "Media Lab Lending Desk",
              "email": "%s",
              "equipmentSummary": "Camera and audio equipment",
              "categories": ["media"]
            }
            """;

    private static final String LISTING_JSON = """
            {
              "assetName": "Camera CAM-014",
              "description": "Mirrorless camera kit with battery and bag",
              "categories": ["camera"],
              "ownerId": %d
            }
            """;

    private static final long UNKNOWN_ID = 999_999L;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private LendingDeskProfileRepository profileRepository;

    @Autowired
    private EquipmentItemRepository itemRepository;

    private MockMvc mvc;
    private long mediaProfileId;
    private long cameraItemId;

    @BeforeEach
    void seedSampleWalkthrough() throws Exception {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        itemRepository.deleteAll();
        profileRepository.deleteAll();

        mediaProfileId = createAndReadId("/api/profiles", PROFILE_JSON.formatted("media-desk@example.test"));
        cameraItemId = createAndReadId("/api/listings", LISTING_JSON.formatted(mediaProfileId));
    }

    @Test
    void sampleWalkthroughReturnsDtoFieldsOnly() throws Exception {
        mvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0]", aMapWithSize(5)))
                .andExpect(jsonPath("$[0].id").value(mediaProfileId))
                .andExpect(jsonPath("$[0].deskName").value("Media Lab Lending Desk"))
                .andExpect(jsonPath("$[0].email").value("media-desk@example.test"))
                .andExpect(jsonPath("$[0].equipmentSummary").value("Camera and audio equipment"))
                .andExpect(jsonPath("$[0].categories", contains("media")));

        mvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0]", aMapWithSize(5)))
                .andExpect(jsonPath("$[0].id").value(cameraItemId))
                .andExpect(jsonPath("$[0].assetName").value("Camera CAM-014"))
                .andExpect(jsonPath("$[0].description").value("Mirrorless camera kit with battery and bag"))
                .andExpect(jsonPath("$[0].categories", contains("camera")))
                .andExpect(jsonPath("$[0].ownerId").value(mediaProfileId));

        mvc.perform(get("/api/profiles/{id}", mediaProfileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", aMapWithSize(5)));

        mvc.perform(get("/api/listings/{id}", cameraItemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", aMapWithSize(5)))
                .andExpect(jsonPath("$.ownerId").value(mediaProfileId));
    }

    @Test
    void searchMatchesCompleteTagCaseInsensitivelyAndDeduplicates() throws Exception {
        sendJson(patch("/api/profiles/{id}", mediaProfileId),
                "{\"categories\":[\" Media \",\"MEDIA\",\"audio\"]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories", contains("audio", "media")));

        mvc.perform(get("/api/profiles/search").param("tag", "MeDiA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(mediaProfileId));

        mvc.perform(get("/api/listings/search").param("tag", "CAMERA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(cameraItemId));

        // Partial tags and unknown tags must return empty arrays with 200 OK.
        mvc.perform(get("/api/profiles/search").param("tag", "med"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/listings/search").param("tag", "cam"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/listings/search").param("tag", "unknown"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Missing or blank search terms return 400 Bad Request.
        mvc.perform(get("/api/profiles/search").param("tag", "   ")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/listings/search")).andExpect(status().isBadRequest());
    }

    @Test
    void ownerLookupDistinguishesEmptyDeskFromUnknownOwner() throws Exception {
        long emptyDeskId = createAndReadId("/api/profiles", PROFILE_JSON.formatted("audio-desk@example.test"));

        mvc.perform(get("/api/listings/by-owner/{ownerId}", mediaProfileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].assetName").value("Camera CAM-014"));

        mvc.perform(get("/api/listings/by-owner/{ownerId}", emptyDeskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mvc.perform(get("/api/listings/by-owner/{ownerId}", UNKNOWN_ID))
                .andExpect(status().isNotFound());
    }

    @Test
    void replaceUpdatesFullEditableStateAndPreservesId() throws Exception {
        long secondDeskId = createAndReadId("/api/profiles", PROFILE_JSON.formatted("av@example.test"));

        sendJson(put("/api/profiles/{id}", mediaProfileId), """
                {
                  "deskName": "AV Production Desk",
                  "email": "production@example.test",
                  "equipmentSummary": "Lighting and cinema rigs",
                  "categories": ["Lighting", "cinema"]
                }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(mediaProfileId))
                .andExpect(jsonPath("$.deskName").value("AV Production Desk"))
                .andExpect(jsonPath("$.email").value("production@example.test"))
                .andExpect(jsonPath("$.equipmentSummary").value("Lighting and cinema rigs"))
                .andExpect(jsonPath("$.categories", contains("cinema", "lighting")));

        sendJson(put("/api/listings/{id}", cameraItemId), """
                {
                  "assetName": "Tripod TRP-002",
                  "description": "Carbon fiber tripod with fluid head",
                  "categories": ["Support"],
                  "ownerId": %d
                }
                """.formatted(secondDeskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(cameraItemId))
                .andExpect(jsonPath("$.assetName").value("Tripod TRP-002"))
                .andExpect(jsonPath("$.description").value("Carbon fiber tripod with fluid head"))
                .andExpect(jsonPath("$.categories", contains("support")))
                .andExpect(jsonPath("$.ownerId").value(secondDeskId));

        // Partial payload on PUT must be rejected with 400 Bad Request.
        sendJson(put("/api/profiles/{id}", mediaProfileId), "{\"deskName\":\"Incomplete\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void patchChangesOnlySuppliedFieldsAndIgnoresExplicitNull() throws Exception {
        sendJson(patch("/api/profiles/{id}", mediaProfileId),
                "{\"equipmentSummary\":\"Line one\\nLine two\",\"deskName\":null}")
                .andExpect(status().isOk());

        mvc.perform(get("/api/profiles/{id}", mediaProfileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deskName").value("Media Lab Lending Desk"))
                .andExpect(jsonPath("$.email").value("media-desk@example.test"))
                .andExpect(jsonPath("$.equipmentSummary").value("Line one\nLine two"))
                .andExpect(jsonPath("$.categories", contains("media")));

        sendJson(patch("/api/listings/{id}", cameraItemId),
                "{\"assetName\":\"Camera CAM-015\",\"ownerId\":null}")
                .andExpect(status().isOk());

        mvc.perform(get("/api/listings/{id}", cameraItemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assetName").value("Camera CAM-015"))
                .andExpect(jsonPath("$.description").value("Mirrorless camera kit with battery and bag"))
                .andExpect(jsonPath("$.categories", contains("camera")))
                .andExpect(jsonPath("$.ownerId").value(mediaProfileId));
    }

    @Test
    void invalidInputAndControlCharactersReturn400() throws Exception {
        sendJson(post("/api/profiles"),
                "{\"deskName\":\"\",\"email\":\"invalid-email\",\"equipmentSummary\":\"x\",\"categories\":[]}")
                .andExpect(status().isBadRequest());
        sendJson(post("/api/profiles"), "{not-valid-json")
                .andExpect(status().isBadRequest());
        sendJson(post("/api/listings"),
                "{\"assetName\":\"Mic\",\"description\":\"USB mic\",\"categories\":[\"audio\"]}")
                .andExpect(status().isBadRequest());
        sendJson(patch("/api/profiles/{id}", mediaProfileId), "{\"deskName\":\"   \"}")
                .andExpect(status().isBadRequest());
        sendJson(patch("/api/listings/{id}", cameraItemId), "{\"categories\":[]}")
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/profiles/not-a-number")).andExpect(status().isBadRequest());

        // NUL and control-only values must be rejected with 400 Bad Request.
        String nulValue = "bad\\u0000value";
        for (String field : new String[] {"deskName", "equipmentSummary"}) {
            sendJson(patch("/api/profiles/{id}", mediaProfileId), "{\"" + field + "\":\"\\b\"}")
                    .andExpect(status().isBadRequest());
            sendJson(patch("/api/profiles/{id}", mediaProfileId), "{\"" + field + "\":\"" + nulValue + "\"}")
                    .andExpect(status().isBadRequest());
        }
        for (String field : new String[] {"assetName", "description"}) {
            sendJson(patch("/api/listings/{id}", cameraItemId), "{\"" + field + "\":\"\\b\"}")
                    .andExpect(status().isBadRequest());
            sendJson(patch("/api/listings/{id}", cameraItemId), "{\"" + field + "\":\"" + nulValue + "\"}")
                    .andExpect(status().isBadRequest());
        }
        sendJson(patch("/api/profiles/{id}", mediaProfileId), "{\"categories\":[\"" + nulValue + "\"]}")
                .andExpect(status().isBadRequest());
        sendJson(patch("/api/listings/{id}", cameraItemId), "{\"categories\":[\"" + nulValue + "\"]}")
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/profiles/search").param("tag", "a\0b")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/listings/search").param("tag", "a\0b")).andExpect(status().isBadRequest());
    }

    @Test
    void missingRecordOrOwnerReturns404() throws Exception {
        mvc.perform(get("/api/profiles/{id}", UNKNOWN_ID)).andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/{id}", UNKNOWN_ID)).andExpect(status().isNotFound());
        sendJson(put("/api/profiles/{id}", UNKNOWN_ID), PROFILE_JSON.formatted("missing@example.test"))
                .andExpect(status().isNotFound());
        sendJson(patch("/api/listings/{id}", UNKNOWN_ID), "{}").andExpect(status().isNotFound());
        sendJson(post("/api/listings"), LISTING_JSON.formatted(UNKNOWN_ID)).andExpect(status().isNotFound());
        sendJson(put("/api/listings/{id}", cameraItemId), LISTING_JSON.formatted(UNKNOWN_ID))
                .andExpect(status().isNotFound());
        sendJson(patch("/api/listings/{id}", cameraItemId), "{\"ownerId\":" + UNKNOWN_ID + "}")
                .andExpect(status().isNotFound());
    }

    @Test
    void duplicateEmailIsRejectedCaseInsensitivelyWith409() throws Exception {
        long secondDeskId = createAndReadId("/api/profiles", PROFILE_JSON.formatted("other@example.test"));
        String collidingEmail = "MEDIA-DESK@example.test";

        sendJson(post("/api/profiles"), PROFILE_JSON.formatted(collidingEmail))
                .andExpect(status().isConflict());
        sendJson(put("/api/profiles/{id}", secondDeskId), PROFILE_JSON.formatted(collidingEmail))
                .andExpect(status().isConflict());
        sendJson(patch("/api/profiles/{id}", secondDeskId), "{\"email\":\"" + collidingEmail + "\"}")
                .andExpect(status().isConflict());

        // Updating a profile with its own email in a different case must succeed.
        sendJson(patch("/api/profiles/{id}", mediaProfileId), "{\"email\":\"" + collidingEmail + "\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("media-desk@example.test"));
    }

    @Test
    void concurrentDuplicateEmailCreatesAllowExactlyOneWinner() throws Exception {
        int threads = 8;
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Future<Integer>> results = new ArrayList<>();
        String payload = PROFILE_JSON.formatted("race@example.test");

        try {
            for (int i = 0; i < threads; i++) {
                results.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    return sendJson(post("/api/profiles"), payload)
                            .andReturn()
                            .getResponse()
                            .getStatus();
                }));
            }
            ready.await();
            start.countDown();

            int createdCount = 0;
            int conflictCount = 0;
            for (Future<Integer> future : results) {
                int code = future.get();
                if (code == 201) {
                    createdCount++;
                } else if (code == 409) {
                    conflictCount++;
                }
            }

            assertEquals(1, createdCount);
            assertEquals(threads - 1, conflictCount);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void emptyListsReturnEmptyArray() throws Exception {
        itemRepository.deleteAll();
        profileRepository.deleteAll();

        mvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    private long createAndReadId(String path, String json) throws Exception {
        String body = sendJson(post(path), json)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.<Number>read(body, "$.id").longValue();
    }

    private ResultActions sendJson(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
