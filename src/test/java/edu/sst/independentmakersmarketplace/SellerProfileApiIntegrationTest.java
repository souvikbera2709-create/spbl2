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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
    void paginatesProfilesAndSearchesByTagWithAccurateCounts() throws Exception {
        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        Long firstId = createProfile("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", "[\"ceramics\", \"Ceramics\"]");
        Long secondId = createProfile("Loom Works", "loom@example.test", "Handwoven linen napkins", "[\"textiles\"]");
        Long thirdId = createProfile("Kiln House", "kiln@example.test", "Wheel-thrown stoneware bowls", "[\"ceramics\", \"stoneware\"]");

        mockMvc.perform(get("/api/profiles").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id").value(firstId))
                .andExpect(jsonPath("$.content[1].id").value(secondId))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        mockMvc.perform(get("/api/profiles").param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(thirdId))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get("/api/profiles").param("page", "5").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page").value(5))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get("/api/profiles/search").param("tag", "CeRaMiCs").param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(firstId))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        mockMvc.perform(get("/api/profiles/search").param("tag", "woodwork"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void patchRejectsExplicitNullClearsEmptyTagsPreservesOmittedAndAllowsEmptyNoOp() throws Exception {
        Long id = createProfile("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", "[\"ceramics\"]");

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.shopName").value("Clay Studio"))
                .andExpect(jsonPath("$.email").value("clay@example.test"))
                .andExpect(jsonPath("$.description").value("Makes ceramic kitchenware"))
                .andExpect(jsonPath("$.categories", contains("ceramics")));

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Clay & Kiln"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Clay & Kiln"))
                .andExpect(jsonPath("$.description").value("Makes ceramic kitchenware"))
                .andExpect(jsonPath("$.categories", contains("ceramics")));

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/profiles/" + id))
                .andExpect(jsonPath("$.errors.description").exists());

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categories": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.categories").exists());

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categories": []
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories", hasSize(0)))
                .andExpect(jsonPath("$.description").value("Makes ceramic kitchenware"));

        mockMvc.perform(get("/api/profiles/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Clay & Kiln"))
                .andExpect(jsonPath("$.description").value("Makes ceramic kitchenware"))
                .andExpect(jsonPath("$.categories", hasSize(0)));
    }

    @Test
    void validatesBodyParametersConflictNotFoundMalformedAndFrameworkStatuses() throws Exception {
        Long id = createProfile("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", "[\"ceramics\"]");

        // Body validation on POST (trimmed sizes, invalid email, blank tag, >10 tags)
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "  a  ",
                                  "email": "not-an-email",
                                  "description": " hi ",
                                  "categories": ["ok", "   "]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors.shopName").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.description").exists())
                .andExpect(jsonPath("$.errors['categories[1]']").exists());

        // Missing required categories array on PUT
        mockMvc.perform(put("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Clay Studio",
                                  "email": "clay@example.test",
                                  "description": "Makes ceramic kitchenware"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.categories").exists());

        // >10 tags rejected
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Too Many Tags",
                                  "email": "many@example.test",
                                  "description": "Has eleven category tags",
                                  "categories": ["t1","t2","t3","t4","t5","t6","t7","t8","t9","t10","t11"]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.categories").exists());

        // Duplicate email (409)
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Duplicate Shop",
                                  "email": "CLAY@example.test",
                                  "description": "Duplicate email check",
                                  "categories": ["ceramics"]
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors").isEmpty());

        // Missing profile (404)
        mockMvc.perform(get("/api/profiles/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/api/profiles/9999"))
                .andExpect(jsonPath("$.errors").isEmpty());

        // Invalid path and query params (400)
        mockMvc.perform(get("/api/profiles/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        mockMvc.perform(get("/api/profiles/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        mockMvc.perform(get("/api/profiles").param("page", "-1").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").exists())
                .andExpect(jsonPath("$.errors.size").exists());

        mockMvc.perform(get("/api/profiles/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());

        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());

        mockMvc.perform(get("/api/profiles/search").param("tag", "x".repeat(41)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());

        // Malformed JSON (400)
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").isEmpty());

        // Framework HTTP statuses preserved (405, 415)
        mockMvc.perform(delete("/api/profiles"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("plain text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));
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
