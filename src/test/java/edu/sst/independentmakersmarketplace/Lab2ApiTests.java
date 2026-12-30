package edu.sst.independentmakersmarketplace;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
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
        String email = uniqueEmail();
        String tag = "ceramics-" + shortId();
        String drinkTag = "drinkware-" + shortId();

        long sellerId = createProfile(
            "Clay Studio",
            email,
            "Makes ceramic kitchenware",
            "[\"" + tag + "\"]"
        );

        long productId = createListing(
            "Glazed tea mug",
            "Handmade blue stoneware mug",
            "[\"" + drinkTag + "\"]",
            sellerId
        );

        mockMvc.perform(get("/api/profiles").param("size", "100"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[?(@.id == " + sellerId + ")].shopName").value("Clay Studio"));

        mockMvc.perform(get("/api/profiles/{id}", sellerId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value(email));

        mockMvc.perform(get("/api/listings/{id}", productId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Glazed tea mug"))
            .andExpect(jsonPath("$.ownerId").value(sellerId));

        mockMvc.perform(get("/api/profiles/search").param("tag", tag.toUpperCase()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[*].id", hasItem((int) sellerId)));

        mockMvc.perform(get("/api/profiles/search").param("tag", tag.substring(0, 5)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(0)));

        mockMvc.perform(get("/api/listings/search").param("tag", drinkTag.toUpperCase()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[*].id", hasItem((int) productId)));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", sellerId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].name").value("Glazed tea mug"));
    }

    @Test
    void putReplacesAndPatchPreservesOmittedFieldsAndRejectsNull() throws Exception {
        String email = uniqueEmail();
        String replacedEmail = uniqueEmail();

        long sellerId = createProfile(
            "Clay Studio",
            email,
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
                      "email": "%s",
                      "description": "Artisan pottery",
                      "categories": ["ceramics", "homeware"]
                    }
                    """.formatted(replacedEmail)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(sellerId))
            .andExpect(jsonPath("$.shopName").value("Clay Studio Co"))
            .andExpect(jsonPath("$.email").value(replacedEmail));

        mockMvc.perform(patch("/api/profiles/{id}", sellerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "shopName": "Clay Works"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(sellerId))
            .andExpect(jsonPath("$.shopName").value("Clay Works"))
            .andExpect(jsonPath("$.email").value(replacedEmail))
            .andExpect(jsonPath("$.description").value("Artisan pottery"));

        mockMvc.perform(patch("/api/profiles/{id}", sellerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "description": null
                    }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.description").exists());

        mockMvc.perform(patch("/api/listings/{id}", productId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "description": "Cobalt blue stoneware mug"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(productId))
            .andExpect(jsonPath("$.name").value("Glazed tea mug"))
            .andExpect(jsonPath("$.description").value("Cobalt blue stoneware mug"))
            .andExpect(jsonPath("$.ownerId").value(sellerId));

        mockMvc.perform(patch("/api/listings/{id}", productId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "name": null
                    }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    void validationNotFoundAndConflictErrors() throws Exception {
        String email = uniqueEmail();
        long sellerId = createProfile(
            "Clay Studio",
            email,
            "Makes ceramic kitchenware",
            "[\"ceramics\"]"
        );

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", sellerId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(0)))
            .andExpect(jsonPath("$.first").value(true))
            .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(post("/api/profiles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "shopName": "Another Shop",
                      "email": "%s",
                      "description": "Other shop bio",
                      "categories": ["ceramics"]
                    }
                    """.formatted(email.toUpperCase())))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(post("/api/profiles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "shopName": "",
                      "email": "not-an-email",
                      "categories": []
                    }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.tag").exists());

        mockMvc.perform(get("/api/profiles/{id}", 999999L))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/listings/{id}", 999999L))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 999999L))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));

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
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }

    private String shortId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private String uniqueEmail() {
        return "lab2-" + shortId() + "@example.test";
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
