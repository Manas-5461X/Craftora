package edu.sst.independentmakersmarketplace;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Transactional
class Lab2ApiTests {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
            .apply(springSecurity())
            .build();
    }

    @Test
    void walkthroughAndSearchAndOwnerLookup() throws Exception {
        long sellerId = createProfile(
            "Clay Studio",
            "clay@example.test",
            "Makes ceramic kitchenware",
            "[\"ceramics\"]"
        );

        long productId = createListing(
            "Glazed tea mug",
            "Handmade blue stoneware mug",
            "[\"drinkware\"]",
            sellerId
        );

        mockMvc.perform(get("/api/profiles"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.id == " + sellerId + ")].shopName").value("Clay Studio"));

        mockMvc.perform(get("/api/profiles/{id}", sellerId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("clay@example.test"));

        mockMvc.perform(get("/api/listings/{id}", productId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Glazed tea mug"))
            .andExpect(jsonPath("$.ownerId").value(sellerId));

        // Mixed-case exact tag match should succeed; partial tag should return empty.
        mockMvc.perform(get("/api/profiles/search").param("tag", "CeRaMiCs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].id").value(sellerId));

        mockMvc.perform(get("/api/profiles/search").param("tag", "ceram"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/listings/search").param("tag", "DRINKWARE"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].id").value(productId));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", sellerId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].name").value("Glazed tea mug"));
    }

    @Test
    void putReplacesAndPatchPreservesFieldsAndHandlesExplicitNull() throws Exception {
        long sellerId = createProfile(
            "Clay Studio",
            "clay@example.test",
            "Makes ceramic kitchenware",
            "[\"ceramics\"]"
        );

        long productId = createListing(
            "Glazed tea mug",
            "Handmade blue stoneware mug",
            "[\"drinkware\"]",
            sellerId
        );

        mockMvc.perform(put("/api/profiles/{id}", sellerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "shopName": "Clay Studio Co",
                      "email": "studio@example.test",
                      "description": "Artisan pottery",
                      "categories": ["ceramics", "homeware"]
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(sellerId))
            .andExpect(jsonPath("$.shopName").value("Clay Studio Co"))
            .andExpect(jsonPath("$.email").value("studio@example.test"));

        // Explicit null on description keeps the existing description; only shopName changes.
        mockMvc.perform(patch("/api/profiles/{id}", sellerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "shopName": "Clay Works",
                      "description": null
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(sellerId))
            .andExpect(jsonPath("$.shopName").value("Clay Works"))
            .andExpect(jsonPath("$.email").value("studio@example.test"))
            .andExpect(jsonPath("$.description").value("Artisan pottery"));

        mockMvc.perform(patch("/api/listings/{id}", productId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "description": "Cobalt blue stoneware mug",
                      "name": null
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(productId))
            .andExpect(jsonPath("$.name").value("Glazed tea mug"))
            .andExpect(jsonPath("$.description").value("Cobalt blue stoneware mug"))
            .andExpect(jsonPath("$.ownerId").value(sellerId));
    }

    @Test
    void validationNotFoundAndConflictErrors() throws Exception {
        long sellerId = createProfile(
            "Clay Studio",
            "clay@example.test",
            "Makes ceramic kitchenware",
            "[\"ceramics\"]"
        );

        // Existing owner with zero listings returns 200 [].
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", sellerId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(0)));

        // Duplicate email (case-insensitive) -> 409 Conflict.
        mockMvc.perform(post("/api/profiles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "shopName": "Another Shop",
                      "email": "CLAY@example.test",
                      "description": "Other",
                      "categories": ["ceramics"]
                    }
                    """))
            .andExpect(status().isConflict());

        // Invalid input -> 400 Bad Request.
        mockMvc.perform(post("/api/profiles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "shopName": "",
                      "email": "not-an-email",
                      "categories": []
                    }
                    """))
            .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
            .andExpect(status().isBadRequest());

        // Missing record and unknown owner -> 404 Not Found.
        mockMvc.perform(get("/api/profiles/{id}", 999999L))
            .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/{id}", 999999L))
            .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 999999L))
            .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/listings")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "name": "Bowl",
                      "description": "Ceramic bowl",
                      "tags": ["kitchen"],
                      "ownerId": 999999
                    }
                    """))
            .andExpect(status().isNotFound());
    }

    private long createProfile(String shopName, String email, String description, String categoriesJson)
        throws Exception {
        String body = """
            {
              "shopName": "%s",
              "email": "%s",
              "description": "%s",
              "categories": %s
            }
            """.formatted(shopName, email, description, categoriesJson);

        MvcResult result = mockMvc.perform(post("/api/profiles")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andReturn();

        return JsonPath.parse(result.getResponse().getContentAsString()).read("$.id", Long.class);
    }

    private long createListing(String name, String description, String tagsJson, long ownerId)
        throws Exception {
        String body = """
            {
              "name": "%s",
              "description": "%s",
              "tags": %s,
              "ownerId": %d
            }
            """.formatted(name, description, tagsJson, ownerId);

        MvcResult result = mockMvc.perform(post("/api/listings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andReturn();

        return JsonPath.parse(result.getResponse().getContentAsString()).read("$.id", Long.class);
    }
}
