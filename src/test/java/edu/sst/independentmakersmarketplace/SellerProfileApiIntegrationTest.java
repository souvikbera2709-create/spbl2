package edu.sst.independentmakersmarketplace;

import com.jayway.jsonpath.JsonPath;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SellerProfileApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SellerProfileRepository sellerProfileRepository;

    @BeforeEach
    void cleanDatabase() {
        productRepository.deleteAll();
        sellerProfileRepository.deleteAll();
    }

    @Test
    void createListRetrieveAndSearchProfiles() throws Exception {
        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        Long id = createProfile(
                "Clay Studio",
                "clay@example.test",
                "Makes ceramic kitchenware",
                "[\"ceramics\", \"Ceramics\"]"
        );

        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].shopName").value("Clay Studio"))
                .andExpect(jsonPath("$[0].email").value("clay@example.test"))
                .andExpect(jsonPath("$[0].description").value("Makes ceramic kitchenware"))
                .andExpect(jsonPath("$[0].categories", contains("ceramics")));

        mockMvc.perform(get("/api/profiles/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.shopName").value("Clay Studio"));

        mockMvc.perform(get("/api/profiles/search").param("tag", "CeRaMiCs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(id));

        mockMvc.perform(get("/api/profiles/search").param("tag", "ceramic"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/profiles/search").param("tag", "woodwork"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void replaceAndPatchPreserveIdAndFollowNullPolicy() throws Exception {
        Long clayId = createProfile(
                "Clay Studio",
                "clay@example.test",
                "Makes ceramic kitchenware",
                "[\"ceramics\"]"
        );
        createProfile(
                "Loom Works",
                "loom@example.test",
                "Handwoven linen",
                "[\"textiles\"]"
        );

        mockMvc.perform(put("/api/profiles/{id}", clayId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Clay & Kiln",
                                  "email": "CLAY@EXAMPLE.TEST",
                                  "description": "Wheel-thrown stoneware",
                                  "categories": ["ceramics", "stoneware"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(clayId))
                .andExpect(jsonPath("$.shopName").value("Clay & Kiln"))
                .andExpect(jsonPath("$.email").value("clay@example.test"))
                .andExpect(jsonPath("$.description").value("Wheel-thrown stoneware"))
                .andExpect(jsonPath("$.categories", contains("ceramics", "stoneware")));

        mockMvc.perform(patch("/api/profiles/{id}", clayId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Clay Studio Updated",
                                  "description": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(clayId))
                .andExpect(jsonPath("$.shopName").value("Clay Studio Updated"))
                .andExpect(jsonPath("$.email").value("clay@example.test"))
                .andExpect(jsonPath("$.description").value("Wheel-thrown stoneware"))
                .andExpect(jsonPath("$.categories", contains("ceramics", "stoneware")));

        mockMvc.perform(patch("/api/profiles/{id}", clayId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "LOOM@example.test"
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void returnsExpectedErrorStatusesForInvalidMissingAndDuplicateInputs() throws Exception {
        createProfile("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", "[\"ceramics\"]");

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Duplicate Shop",
                                  "email": "CLAY@example.test",
                                  "description": "Conflict test",
                                  "categories": ["ceramics"]
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "   ",
                                  "email": "valid@example.test",
                                  "description": "Invalid name",
                                  "categories": ["ceramics"]
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Bad Email",
                                  "email": "not-an-email",
                                  "description": "Invalid email",
                                  "categories": ["ceramics"]
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Bad Tag",
                                  "email": "tag@example.test",
                                  "description": "Blank tag",
                                  "categories": ["ceramics", "   "]
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/profiles/9999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/profiles/0"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/profiles/search"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest());
    }

    private Long createProfile(String shopName, String email, String description, String categoriesJson) throws Exception {
        String payload = """
                {
                  "shopName": "%s",
                  "email": "%s",
                  "description": "%s",
                  "categories": %s
                }
                """.formatted(shopName, email, description, categoriesJson);

        String response = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }
}
