package edu.sst.independentmakersmarketplace;

import static org.hamcrest.Matchers.anEmptyMap;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Transactional
class Lab3ApiTests {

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
    void filterBeforePagingAndCountDistinctMatches() throws Exception {
        String tag = "uniqtag";
        long first = createSeller("s1@example.test", "[\"" + tag + "\", \"" + tag.toUpperCase() + "\"]");
        long second = createSeller("s2@example.test", "[\"" + tag + "\"]");
        long p1 = createListing(first, "Mug 1", "[\"" + tag + "\", \"" + tag.toUpperCase() + "\"]");
        long p2 = createListing(first, "Mug 2", "[\"" + tag + "\"]");

        mockMvc.perform(get("/api/profiles/search")
                .param("tag", "  UnIqTaG  ")
                .param("page", "1")
                .param("size", "1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].id").value(second))
            .andExpect(jsonPath("$.page").value(1))
            .andExpect(jsonPath("$.size").value(1))
            .andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.totalPages").value(2))
            .andExpect(jsonPath("$.first").value(false))
            .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get("/api/listings/search")
                .param("tag", tag)
                .param("page", "0")
                .param("size", "1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].id").value(p1))
            .andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.totalPages").value(2));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", first)
                .param("page", "1")
                .param("size", "1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].id").value(p2))
            .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get("/api/profiles/search").param("tag", tag).param("page", "9").param("size", "1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(0)))
            .andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.totalPages").value(2));

        mockMvc.perform(get("/api/listings/search").param("tag", "no-such-tag").param("page", "9"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(0)))
            .andExpect(jsonPath("$.totalElements").value(0))
            .andExpect(jsonPath("$.totalPages").value(0))
            .andExpect(jsonPath("$.first").value(true))
            .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void patchHandlesEmptyNoOpClearTagsAndRejectsNullWithoutMutation() throws Exception {
        long sellerId = createSeller("patch@example.test", "[\"ceramics\", \"home\"]");
        long listingId = createListing(sellerId, "Blue Mug", "[\"drinkware\"]");

        mockMvc.perform(patch("/api/profiles/{id}", sellerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.categories", hasSize(2)));

        mockMvc.perform(patch("/api/profiles/{id}", sellerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"shopName\":\"Changed\",\"categories\":null}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.categories").exists());

        mockMvc.perform(get("/api/profiles/{id}", sellerId))
            .andExpect(jsonPath("$.shopName").value("Clay Studio"))
            .andExpect(jsonPath("$.categories", hasSize(2)));

        mockMvc.perform(patch("/api/profiles/{id}", sellerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"categories\":[]}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.categories", hasSize(0)));

        mockMvc.perform(patch("/api/listings/{id}", listingId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"description\":\"Edited description\",\"ownerId\":0}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.ownerId").exists());

        mockMvc.perform(get("/api/listings/{id}", listingId))
            .andExpect(jsonPath("$.description").value("Kitchen pottery"))
            .andExpect(jsonPath("$.ownerId").value(sellerId));

        mockMvc.perform(patch("/api/listings/{id}", listingId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"tags\":[]}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tags", hasSize(0)));
    }

    @Test
    void fieldBoundariesAndStrictOwnerIdDeserialization() throws Exception {
        String longDesc = "d".repeat(1000);
        String tooLongDesc = "d".repeat(1001);
        String elevenDupes = IntStream.range(0, 11)
            .mapToObj(i -> "\"clay\"")
            .collect(Collectors.joining(",", "[", "]"));

        var sellerRes = mockMvc.perform(post("/api/profiles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"shopName":"  AB  ","email":"bound@example.test","description":"%s","categories":[]}
                    """.formatted(longDesc)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.shopName").value("AB"))
            .andExpect(jsonPath("$.description").value(longDesc))
            .andReturn();
        long sellerId = JsonPath.parse(sellerRes.getResponse().getContentAsString()).read("$.id", Long.class);

        mockMvc.perform(post("/api/profiles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"shopName":" A ","email":"bad@example.test","description":"%s","categories":%s}
                    """.formatted(tooLongDesc, elevenDupes)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.shopName").exists())
            .andExpect(jsonPath("$.errors.description").exists())
            .andExpect(jsonPath("$.errors.categories").exists());

        mockMvc.perform(post("/api/listings")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Bowl","description":"Handmade bowl","tags":["clay"],"ownerId":1.5}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.ownerId").exists());

        mockMvc.perform(post("/api/listings")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Bowl","description":"Handmade bowl","tags":["clay"],"ownerId":"%d"}
                    """.formatted(sellerId)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.ownerId").exists());

        mockMvc.perform(put("/api/profiles/{id}", sellerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"shopName":"Updated","email":"bound@example.test","description":"Valid desc"}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.categories").exists());
    }

    @Test
    void parameterMalformedAndFrameworkErrors() throws Exception {
        mockMvc.perform(get("/api/listings").param("page", "-1"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.page").exists());

        mockMvc.perform(get("/api/listings").param("size", "101"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.size").exists());

        mockMvc.perform(get("/api/listings").param("size", "abc"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.size").exists());

        mockMvc.perform(get("/api/listings/by-owner/0"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.ownerId").exists());

        mockMvc.perform(get("/api/profiles/0"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.id").exists());

        mockMvc.perform(get("/api/listings/search"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.tag").exists());

        mockMvc.perform(get("/api/listings/search").param("tag", "t".repeat(41)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.tag").exists());

        mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content("{bad"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(patch("/api/listings/1").contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(delete("/api/listings/1"))
            .andExpect(status().isMethodNotAllowed())
            .andExpect(jsonPath("$.status").value(405))
            .andExpect(jsonPath("$.errors", anEmptyMap()));

        mockMvc.perform(post("/api/listings").contentType(MediaType.TEXT_PLAIN).content("mug"))
            .andExpect(status().isUnsupportedMediaType())
            .andExpect(jsonPath("$.status").value(415))
            .andExpect(jsonPath("$.errors", anEmptyMap()));
    }

    private long createSeller(String email, String categoriesJson) throws Exception {
        String body = """
            {"shopName":" Clay Studio ","email":"%s","description":"Kitchen pottery","categories":%s}
            """.formatted(email, categoriesJson);
        var res = mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.shopName").value("Clay Studio"))
            .andReturn();
        return JsonPath.parse(res.getResponse().getContentAsString()).read("$.id", Long.class);
    }

    private long createListing(long ownerId, String name, String tagsJson) throws Exception {
        String body = """
            {"name":"%s","description":"Kitchen pottery","tags":%s,"ownerId":%d}
            """.formatted(name, tagsJson, ownerId);
        var res = mockMvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated())
            .andReturn();
        return JsonPath.parse(res.getResponse().getContentAsString()).read("$.id", Long.class);
    }
}
