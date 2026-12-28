package edu.sst.campusequipmentlending;

import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.anEmptyMap;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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

    /** A valid 254-character address: 64-char local part, 189-char domain with labels under 64. */
    private static final String EMAIL_254 = "a".repeat(64) + "@" + ("b".repeat(60) + ".").repeat(3) + "comabc";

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

    // ---------------------------------------------------------------- valid Lab 02 requests

    @Test
    void sampleWalkthroughReturnsPagedDtos() throws Exception {
        mvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", aMapWithSize(7)))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0]", aMapWithSize(5)))
                .andExpect(jsonPath("$.content[0].id").value(mediaProfileId))
                .andExpect(jsonPath("$.content[0].deskName").value("Media Lab Lending Desk"))
                .andExpect(jsonPath("$.content[0].email").value("media-desk@example.test"))
                .andExpect(jsonPath("$.content[0].equipmentSummary").value("Camera and audio equipment"))
                .andExpect(jsonPath("$.content[0].categories", contains("media")))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        mvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0]", aMapWithSize(5)))
                .andExpect(jsonPath("$.content[0].id").value(cameraItemId))
                .andExpect(jsonPath("$.content[0].assetName").value("Camera CAM-014"))
                .andExpect(jsonPath("$.content[0].categories", contains("camera")))
                .andExpect(jsonPath("$.content[0].ownerId").value(mediaProfileId))
                .andExpect(jsonPath("$.totalElements").value(1));

        // Single-record responses are unchanged from Lab 02.
        mvc.perform(get("/api/profiles/{id}", mediaProfileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", aMapWithSize(5)));
        mvc.perform(get("/api/listings/{id}", cameraItemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", aMapWithSize(5)))
                .andExpect(jsonPath("$.ownerId").value(mediaProfileId));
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
                .andExpect(jsonPath("$.categories", contains("support")))
                .andExpect(jsonPath("$.ownerId").value(secondDeskId));
    }

    @Test
    void createAcceptsBoundaryValuesAndTrimsText() throws Exception {
        String name100 = "n".repeat(100);
        String summary1000 = "s".repeat(1000);
        String tag40 = "t".repeat(40);
        List<String> tenTags = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            tenTags.add("\"tag" + i + "\"");
        }
        sendJson(post("/api/profiles"), """
                {"deskName":"  AB  ","email":"%s","equipmentSummary":"  Cams.  ","categories":[%s]}
                """.formatted(EMAIL_254, String.join(",", tenTags)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.deskName").value("AB"))
                .andExpect(jsonPath("$.equipmentSummary").value("Cams."))
                .andExpect(jsonPath("$.categories", hasSize(10)));

        // "  Cams  " trims to 4 characters, below the 5-character minimum.
        sendJson(post("/api/profiles"),
                "{\"deskName\":\"Desk\",\"email\":\"short@example.test\",\"equipmentSummary\":\"  Cams  \",\"categories\":[]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.equipmentSummary").exists());

        sendJson(post("/api/profiles"), """
                {"deskName":"%s","email":"boundary@example.test","equipmentSummary":"%s","categories":["%s"]}
                """.formatted(name100, summary1000, tag40))
                .andExpect(status().isCreated());

        // Tags may be an empty array on create.
        sendJson(post("/api/listings"), """
                {"assetName":"Mic","description":"USB microphone","categories":[],"ownerId":%d}
                """.formatted(mediaProfileId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.categories", empty()));
    }

    // ---------------------------------------------------------------- body validation

    @Test
    void invalidProfileCreateReturnsFieldErrorsAndStoresNothing() throws Exception {
        long before = profileRepository.count();

        sendJson(post("/api/profiles"),
                "{\"deskName\":\" A \",\"email\":\"invalid-email\",\"equipmentSummary\":\"abcd\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors.deskName").value("must be between 2 and 100 characters after trimming"))
                .andExpect(jsonPath("$.errors.email").value("must be a valid email address"))
                .andExpect(jsonPath("$.errors.equipmentSummary")
                        .value("must be between 5 and 1000 characters after trimming"))
                .andExpect(jsonPath("$.errors.categories").value("is required"));

        sendJson(post("/api/profiles"), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", aMapWithSize(4)));

        sendJson(post("/api/profiles"), """
                {"deskName":"   ","email":"%s@example.test","equipmentSummary":"%s","categories":["ok"]}
                """.formatted("e".repeat(250), "s".repeat(1001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.deskName").value("must not be blank"))
                .andExpect(jsonPath("$.errors.email").value(containsString("at most 254")))
                .andExpect(jsonPath("$.errors.equipmentSummary").exists());

        sendJson(post("/api/profiles"), """
                {"deskName":"%s","email":"a@example.test","equipmentSummary":"Valid summary","categories":["ok"]}
                """.formatted("n".repeat(101)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.deskName").exists());

        assertEquals(before, profileRepository.count());
    }

    @Test
    void invalidTagsAreRejected() throws Exception {
        String elevenTags = String.join(",", java.util.Collections.nCopies(11, "\"x\""));
        sendJson(post("/api/profiles"), """
                {"deskName":"Desk","email":"tags@example.test","equipmentSummary":"Valid summary","categories":[%s]}
                """.formatted(elevenTags))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.categories").value("must contain at most 10 tags"));

        sendJson(post("/api/listings"), """
                {"assetName":"Mic","description":"USB microphone","categories":["ok","  ","%s",null],"ownerId":%d}
                """.formatted("t".repeat(41), mediaProfileId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['categories[1]']").value("tag must not be blank"))
                .andExpect(jsonPath("$.errors['categories[2]']")
                        .value("tag must be between 1 and 40 characters after trimming"))
                .andExpect(jsonPath("$.errors['categories[3]']").value("tag must not be null"));
    }

    @Test
    void invalidListingCreateAndPutReturn400AndLeaveDataUnchanged() throws Exception {
        sendJson(post("/api/listings"),
                "{\"assetName\":\"Mic\",\"description\":\"USB mic\",\"categories\":[\"audio\"]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").value("is required"));
        for (String ownerId : new String[] {"0", "-4"}) {
            sendJson(post("/api/listings"),
                    "{\"assetName\":\"Mic\",\"description\":\"USB mic\",\"categories\":[],\"ownerId\":" + ownerId + "}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.ownerId").value("must be a positive integer"));
        }
        assertEquals(1, itemRepository.count());

        // Partial payload on PUT is rejected and nothing changes.
        sendJson(put("/api/profiles/{id}", mediaProfileId), "{\"deskName\":\"Incomplete\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("email")))
                .andExpect(jsonPath("$.errors", hasKey("equipmentSummary")))
                .andExpect(jsonPath("$.errors", hasKey("categories")));
        sendJson(put("/api/listings/{id}", cameraItemId), """
                {"assetName":"X","description":"Valid description","categories":["a"],"ownerId":%d}
                """.formatted(mediaProfileId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.assetName").exists());

        mvc.perform(get("/api/profiles/{id}", mediaProfileId))
                .andExpect(jsonPath("$.deskName").value("Media Lab Lending Desk"));
        mvc.perform(get("/api/listings/{id}", cameraItemId))
                .andExpect(jsonPath("$.assetName").value("Camera CAM-014"));
    }

    // ---------------------------------------------------------------- PATCH semantics

    @Test
    void patchChangesOnlySuppliedFields() throws Exception {
        sendJson(patch("/api/profiles/{id}", mediaProfileId), "{\"equipmentSummary\":\"Line one\\nLine two\"}")
                .andExpect(status().isOk());

        mvc.perform(get("/api/profiles/{id}", mediaProfileId))
                .andExpect(jsonPath("$.deskName").value("Media Lab Lending Desk"))
                .andExpect(jsonPath("$.email").value("media-desk@example.test"))
                .andExpect(jsonPath("$.equipmentSummary").value("Line one\nLine two"))
                .andExpect(jsonPath("$.categories", contains("media")));

        sendJson(patch("/api/listings/{id}", cameraItemId), "{\"assetName\":\"Camera CAM-015\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assetName").value("Camera CAM-015"))
                .andExpect(jsonPath("$.description").value("Mirrorless camera kit with battery and bag"))
                .andExpect(jsonPath("$.categories", contains("camera")))
                .andExpect(jsonPath("$.ownerId").value(mediaProfileId));
    }

    @Test
    void patchRejectsExplicitNullAndLeavesDataUnchanged() throws Exception {
        sendJson(patch("/api/profiles/{id}", mediaProfileId),
                "{\"equipmentSummary\":\"Changed summary\",\"deskName\":null,\"categories\":null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.deskName").value("must not be null"))
                .andExpect(jsonPath("$.errors.categories").value("must not be null"));

        sendJson(patch("/api/listings/{id}", cameraItemId), "{\"assetName\":\"Renamed\",\"ownerId\":null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").value("must not be null"));

        mvc.perform(get("/api/profiles/{id}", mediaProfileId))
                .andExpect(jsonPath("$.equipmentSummary").value("Camera and audio equipment"))
                .andExpect(jsonPath("$.deskName").value("Media Lab Lending Desk"));
        mvc.perform(get("/api/listings/{id}", cameraItemId))
                .andExpect(jsonPath("$.assetName").value("Camera CAM-014"));
    }

    @Test
    void patchEmptyArrayClearsTagsAndEmptyBodyIsNoOp() throws Exception {
        sendJson(patch("/api/listings/{id}", cameraItemId), "{\"categories\":[]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories", empty()));
        sendJson(patch("/api/profiles/{id}", mediaProfileId), "{\"categories\":[]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories", empty()));

        sendJson(patch("/api/profiles/{id}", mediaProfileId), "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deskName").value("Media Lab Lending Desk"))
                .andExpect(jsonPath("$.email").value("media-desk@example.test"));
        sendJson(patch("/api/listings/{id}", cameraItemId), "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assetName").value("Camera CAM-014"));
    }

    @Test
    void patchValidatesSuppliedValues() throws Exception {
        sendJson(patch("/api/profiles/{id}", mediaProfileId),
                "{\"deskName\":\"   \",\"email\":\"nope\",\"equipmentSummary\":\"abc\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.deskName").value("must not be blank"))
                .andExpect(jsonPath("$.errors.email").value("must be a valid email address"))
                .andExpect(jsonPath("$.errors.equipmentSummary").exists());
        sendJson(patch("/api/profiles/{id}", mediaProfileId), "{\"email\":\"  \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());
        sendJson(patch("/api/listings/{id}", cameraItemId), "{\"ownerId\":0,\"categories\":[\"\"]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").value("must be a positive integer"))
                .andExpect(jsonPath("$.errors['categories[0]']").value("tag must not be blank"));
    }

    @Test
    void controlCharactersAreRejectedByServiceWithInvalidRequest() throws Exception {
        String nulValue = "bad\\u0000value";
        sendJson(patch("/api/profiles/{id}", mediaProfileId), "{\"deskName\":\"" + nulValue + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.deskName").value("must not contain a NUL character"));
        sendJson(patch("/api/listings/{id}", cameraItemId), "{\"categories\":[\"" + nulValue + "\"]}")
                .andExpect(status().isBadRequest());
        sendJson(patch("/api/listings/{id}", cameraItemId), "{\"description\":\"\\u0085\\u0085\\u0085\\u0085\\u0085\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.description").value("must not be blank"));
        mvc.perform(get("/api/listings/search").param("tag", "a\0b"))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/listings/{id}", cameraItemId))
                .andExpect(jsonPath("$.categories", contains("camera")));
    }

    // ---------------------------------------------------------------- path / query validation

    @Test
    void invalidIdsReturn400WithParameterErrors() throws Exception {
        mvc.perform(get("/api/profiles/{id}", 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").value("must be a positive integer"))
                .andExpect(jsonPath("$.path").value("/api/profiles/0"));
        mvc.perform(get("/api/listings/{id}", -3))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").value("must be a positive integer"));
        mvc.perform(get("/api/listings/by-owner/{ownerId}", 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").value("must be a positive integer"));
        sendJson(put("/api/profiles/{id}", 0), PROFILE_JSON.formatted("zero@example.test"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());
        sendJson(patch("/api/listings/{id}", -1), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        // Invalid ID and invalid body together: both reported.
        sendJson(put("/api/listings/{id}", 0), "{\"assetName\":\"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists())
                .andExpect(jsonPath("$.errors.assetName").exists());

        // Wrong type.
        mvc.perform(get("/api/profiles/not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").value("must be a valid integer"));
        mvc.perform(get("/api/listings/by-owner/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").exists());
        mvc.perform(get("/api/listings/99999999999999999999"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidPagingReturns400() throws Exception {
        for (String route : new String[] {"/api/profiles", "/api/listings",
                "/api/profiles/search?tag=media", "/api/listings/search?tag=camera",
                "/api/listings/by-owner/" + mediaProfileId}) {
            mvc.perform(get(route).param("page", "-1"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.page").value("must be greater than or equal to 0"));
            mvc.perform(get(route).param("size", "0"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.size").value("must be between 1 and 100"));
            mvc.perform(get(route).param("size", "101"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.size").value("must be between 1 and 100"));
            mvc.perform(get(route).param("page", "abc"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.page").value("must be a valid integer"));
            mvc.perform(get(route).param("size", "1.5"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.size").exists());
        }
    }

    @Test
    void searchTagIsRequiredAndValidated() throws Exception {
        for (String route : new String[] {"/api/profiles/search", "/api/listings/search"}) {
            mvc.perform(get(route))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.tag").value("is required"));
            mvc.perform(get(route).param("tag", "   "))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.tag").value("must not be blank"));
            mvc.perform(get(route).param("tag", ""))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.tag").exists());
            mvc.perform(get(route).param("tag", "t".repeat(41)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.tag").value("must be between 1 and 40 characters after trimming"));
            mvc.perform(get(route).param("tag", "  " + "t".repeat(40) + "  "))
                    .andExpect(status().isOk());
        }
    }

    // ---------------------------------------------------------------- pagination

    @Test
    void searchMatchesCompleteTagCaseInsensitivelyWithDistinctTotals() throws Exception {
        sendJson(patch("/api/profiles/{id}", mediaProfileId),
                "{\"categories\":[\" Media \",\"MEDIA\",\"audio\",\"camera\"]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories", contains("audio", "camera", "media")));

        // A second camera listing with several tags: each listing must appear exactly once.
        long secondCamera = createAndReadId("/api/listings", """
                {"assetName":"Camera CAM-020","description":"Cinema camera body","categories":["Camera","video","audio"],"ownerId":%d}
                """.formatted(mediaProfileId));
        createAndReadId("/api/listings", """
                {"assetName":"Boom Mic","description":"Shotgun microphone","categories":["audio"],"ownerId":%d}
                """.formatted(mediaProfileId));

        mvc.perform(get("/api/listings/search").param("tag", " CAMERA "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id").value(cameraItemId))
                .andExpect(jsonPath("$.content[1].id").value(secondCamera))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1));

        mvc.perform(get("/api/listings/search").param("tag", "camera").param("size", "1").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(secondCamera))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        mvc.perform(get("/api/profiles/search").param("tag", "MeDiA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(mediaProfileId))
                .andExpect(jsonPath("$.totalElements").value(1));

        // Partial and unknown tags: 200 with an empty page.
        for (String tag : new String[] {"cam", "unknown"}) {
            mvc.perform(get("/api/listings/search").param("tag", tag))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", empty()))
                    .andExpect(jsonPath("$.totalElements").value(0))
                    .andExpect(jsonPath("$.totalPages").value(0))
                    .andExpect(jsonPath("$.first").value(true))
                    .andExpect(jsonPath("$.last").value(true));
        }
    }

    @Test
    void collectionsPaginateInIdOrderWithCorrectTotals() throws Exception {
        List<Long> profileIds = new ArrayList<>();
        profileIds.add(mediaProfileId);
        for (int i = 1; i < 25; i++) {
            profileIds.add(createAndReadId("/api/profiles", """
                    {"deskName":"Desk %d","email":"desk%d@example.test","equipmentSummary":"Assorted kit","categories":["bulk"]}
                    """.formatted(i, i)));
        }

        mvc.perform(get("/api/profiles").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(10)))
                .andExpect(jsonPath("$.content[0].id").value(profileIds.get(0)))
                .andExpect(jsonPath("$.content[9].id").value(profileIds.get(9)))
                .andExpect(jsonPath("$.totalElements").value(25))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        mvc.perform(get("/api/profiles").param("page", "2").param("size", "10"))
                .andExpect(jsonPath("$.content", hasSize(5)))
                .andExpect(jsonPath("$.content[0].id").value(profileIds.get(20)))
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        mvc.perform(get("/api/profiles/search").param("tag", "bulk").param("page", "1").param("size", "20"))
                .andExpect(jsonPath("$.content", hasSize(4)))
                .andExpect(jsonPath("$.totalElements").value(24))
                .andExpect(jsonPath("$.totalPages").value(2));

        mvc.perform(get("/api/profiles").param("size", "100"))
                .andExpect(jsonPath("$.content", hasSize(25)))
                .andExpect(jsonPath("$.size").value(100))
                .andExpect(jsonPath("$.totalPages").value(1));

        // Out-of-range page: 200, empty content, correct totals.
        mvc.perform(get("/api/profiles").param("page", "7").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", empty()))
                .andExpect(jsonPath("$.page").value(7))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(25))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        // Extremely large page number must still answer safely.
        mvc.perform(get("/api/profiles").param("page", String.valueOf(Integer.MAX_VALUE)).param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", empty()))
                .andExpect(jsonPath("$.totalElements").value(25));
    }

    @Test
    void ownerLookupPaginatesAndDistinguishesEmptyDeskFromUnknownOwner() throws Exception {
        long emptyDeskId = createAndReadId("/api/profiles", PROFILE_JSON.formatted("audio-desk@example.test"));
        for (int i = 0; i < 4; i++) {
            createAndReadId("/api/listings", """
                    {"assetName":"Light %d","description":"LED panel light","categories":["lighting"],"ownerId":%d}
                    """.formatted(i, mediaProfileId));
        }

        mvc.perform(get("/api/listings/by-owner/{ownerId}", mediaProfileId).param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id").value(cameraItemId))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3));

        mvc.perform(get("/api/listings/by-owner/{ownerId}", emptyDeskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", empty()))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        mvc.perform(get("/api/listings/by-owner/{ownerId}", UNKNOWN_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Lending desk profile with id 999999 was not found"))
                .andExpect(jsonPath("$.path").value("/api/listings/by-owner/999999"))
                .andExpect(jsonPath("$.errors", anEmptyMap()));
    }

    @Test
    void emptyCollectionsReturnEmptyPages() throws Exception {
        itemRepository.deleteAll();
        profileRepository.deleteAll();

        for (String route : new String[] {"/api/profiles", "/api/listings"}) {
            mvc.perform(get(route))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", empty()))
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.size").value(10))
                    .andExpect(jsonPath("$.totalElements").value(0))
                    .andExpect(jsonPath("$.totalPages").value(0))
                    .andExpect(jsonPath("$.first").value(true))
                    .andExpect(jsonPath("$.last").value(true));
        }
    }

    @Test
    void listingSearchWithNoMatchesOnLaterPageIsFirstAndLast() throws Exception {
        mvc.perform(get("/api/listings/search").param("tag", "unknown").param("page", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", empty()))
                .andExpect(jsonPath("$.page").value(3))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void profileSearchWithNoMatchesOnLaterPageIsFirstAndLast() throws Exception {
        mvc.perform(get("/api/profiles/search").param("tag", "unknown").param("page", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", empty()))
                .andExpect(jsonPath("$.page").value(3))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    // ---------------------------------------------------------------- 404 / 409

    @Test
    void missingRecordOrOwnerReturns404() throws Exception {
        mvc.perform(get("/api/profiles/{id}", UNKNOWN_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Lending desk profile with id 999999 was not found"))
                .andExpect(jsonPath("$.errors", anEmptyMap()));
        mvc.perform(get("/api/listings/{id}", UNKNOWN_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Equipment item with id 999999 was not found"));
        sendJson(put("/api/profiles/{id}", UNKNOWN_ID), PROFILE_JSON.formatted("missing@example.test"))
                .andExpect(status().isNotFound());
        sendJson(patch("/api/listings/{id}", UNKNOWN_ID), "{}").andExpect(status().isNotFound());
        sendJson(post("/api/listings"), LISTING_JSON.formatted(UNKNOWN_ID)).andExpect(status().isNotFound());
        sendJson(put("/api/listings/{id}", cameraItemId), LISTING_JSON.formatted(UNKNOWN_ID))
                .andExpect(status().isNotFound());
        sendJson(patch("/api/listings/{id}", cameraItemId), "{\"ownerId\":" + UNKNOWN_ID + ",\"assetName\":\"Moved\"}")
                .andExpect(status().isNotFound());

        assertEquals(1, itemRepository.count());
        mvc.perform(get("/api/listings/{id}", cameraItemId))
                .andExpect(jsonPath("$.assetName").value("Camera CAM-014"));
    }

    @Test
    void duplicateEmailIsRejectedCaseInsensitivelyWith409() throws Exception {
        long secondDeskId = createAndReadId("/api/profiles", PROFILE_JSON.formatted("other@example.test"));
        String collidingEmail = "MEDIA-DESK@example.test";

        sendJson(post("/api/profiles"), PROFILE_JSON.formatted(collidingEmail))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(containsString("already used by another lending desk profile")))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors", anEmptyMap()));
        sendJson(put("/api/profiles/{id}", secondDeskId), PROFILE_JSON.formatted(collidingEmail))
                .andExpect(status().isConflict());
        sendJson(patch("/api/profiles/{id}", secondDeskId),
                "{\"deskName\":\"Should not persist\",\"email\":\"" + collidingEmail + "\"}")
                .andExpect(status().isConflict());

        mvc.perform(get("/api/profiles/{id}", secondDeskId))
                .andExpect(jsonPath("$.email").value("other@example.test"))
                .andExpect(jsonPath("$.deskName").value("Media Lab Lending Desk"));

        // Updating a profile with its own email in a different case succeeds.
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
                    return sendJson(post("/api/profiles"), payload).andReturn().getResponse().getStatus();
                }));
            }
            ready.await();
            start.countDown();

            int created = 0;
            int conflicts = 0;
            for (Future<Integer> future : results) {
                int code = future.get();
                if (code == 201) {
                    created++;
                } else if (code == 409) {
                    conflicts++;
                }
            }
            assertEquals(1, created);
            assertEquals(threads - 1, conflicts);
        } finally {
            pool.shutdownNow();
        }
    }

    // ---------------------------------------------------------------- malformed / framework errors

    @Test
    void malformedRequestsReturn400() throws Exception {
        sendJson(post("/api/profiles"), "{not-valid-json")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Malformed or unreadable request body"))
                .andExpect(jsonPath("$.path").value("/api/profiles"));
        sendJson(post("/api/profiles"), "")
                .andExpect(status().isBadRequest());
        sendJson(patch("/api/profiles/{id}", mediaProfileId), "null")
                .andExpect(status().isBadRequest());
        sendJson(post("/api/profiles"), "[]")
                .andExpect(status().isBadRequest());

        // Wrong JSON value types for fields.
        sendJson(post("/api/listings"),
                "{\"assetName\":\"Mic\",\"description\":\"USB mic\",\"categories\":[],\"ownerId\":\"abc\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").exists());
        sendJson(post("/api/listings"),
                "{\"assetName\":\"Mic\",\"description\":\"USB mic\",\"categories\":[],\"ownerId\":1.5}")
                .andExpect(status().isBadRequest());
        sendJson(post("/api/listings"),
                "{\"assetName\":\"Mic\",\"description\":\"USB mic\",\"categories\":[],\"ownerId\":\"" + mediaProfileId + "\"}")
                .andExpect(status().isBadRequest());
        sendJson(post("/api/listings"),
                "{\"assetName\":\"Mic\",\"description\":\"USB mic\",\"categories\":\"audio\",\"ownerId\":" + mediaProfileId + "}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.categories").exists());
        sendJson(patch("/api/profiles/{id}", mediaProfileId), "{\"deskName\":12345}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.deskName").exists());

        assertEquals(1, itemRepository.count());
        mvc.perform(get("/api/profiles/{id}", mediaProfileId))
                .andExpect(jsonPath("$.deskName").value("Media Lab Lending Desk"));
    }

    @Test
    void frameworkHttpErrorsKeepTheirStatus() throws Exception {
        mvc.perform(delete("/api/profiles/{id}", mediaProfileId))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.errors", anEmptyMap()));

        mvc.perform(post("/api/profiles").contentType(MediaType.TEXT_PLAIN).content("hello"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));

        mvc.perform(get("/api/no-such-route"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void catchAllReturnsSafe500() throws Exception {
        mvc.perform(get("/api/diagnostics/unexpected-error"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$", aMapWithSize(4)))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.path").value("/api/diagnostics/unexpected-error"))
                .andExpect(jsonPath("$.errors", anEmptyMap()))
                .andExpect(jsonPath("$.message", not(containsString("secret"))));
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
