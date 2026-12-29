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
class ProductApiIntegrationTest {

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
    void paginatesListingsSearchesCeramicsAndFindsByOwner() throws Exception {
        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        Long sellerId = createProfile("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", "[\"ceramics\"]");
        Long emptySellerId = createProfile("Quiet Studio", "quiet@example.test", "Opening soon with prints", "[\"prints\"]");

        Long p1 = createProduct("Glazed tea mug", "Handmade blue stoneware mug", "[\"ceramics\", \"drinkware\"]", sellerId);
        Long p2 = createProduct("Linen table runner", "Handwoven natural flax runner", "[\"textiles\"]", sellerId);
        Long p3 = createProduct("Speckled vase", "Tall ceramic bud vase", "[\"ceramics\", \"decor\"]", sellerId);

        mockMvc.perform(get("/api/listings").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id").value(p1))
                .andExpect(jsonPath("$.content[1].id").value(p2))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        mockMvc.perform(get("/api/listings/search").param("tag", "CeRaMiCs").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id").value(p1))
                .andExpect(jsonPath("$.content[1].id").value(p3))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", sellerId).param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(p3))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        // Existing owner with no listings returns 200 empty page with first=true, last=true
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", emptySellerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        // Out-of-range page returns 200 empty content with first=true, last=true and accurate totals
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", sellerId).param("page", "9").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void patchRejectsExplicitNullAllowsEmptyTagsAndPreservesOmittedFields() throws Exception {
        Long firstOwnerId = createProfile("Clay Studio", "clay@example.test", "Ceramics studio", "[\"ceramics\"]");
        Long secondOwnerId = createProfile("Kiln House", "kiln@example.test", "Stoneware studio", "[\"stoneware\"]");
        Long productId = createProduct("Glazed tea mug", "Handmade blue stoneware mug", "[\"drinkware\"]", firstOwnerId);

        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Glazed tea mug"))
                .andExpect(jsonPath("$.tags", contains("drinkware")));

        mockMvc.perform(put("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Speckled tea mug",
                                  "description": "Speckled matte stoneware mug",
                                  "tags": ["drinkware", "gift"],
                                  "ownerId": %d
                                }
                                """.formatted(secondOwnerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId))
                .andExpect(jsonPath("$.tags", contains("drinkware", "gift")))
                .andExpect(jsonPath("$.ownerId").value(secondOwnerId));

        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": null,
                                  "ownerId": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.ownerId").exists());

        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tags": []
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Speckled tea mug"))
                .andExpect(jsonPath("$.tags", hasSize(0)))
                .andExpect(jsonPath("$.ownerId").value(secondOwnerId));
    }

    @Test
    void validatesProductErrorsMissingResourcesAndInvalidParameters() throws Exception {
        Long ownerId = createProfile("Clay Studio", "clay@example.test", "Ceramics studio", "[\"ceramics\"]");

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Orphan mug",
                                  "description": "No owner exists",
                                  "tags": ["ceramics"],
                                  "ownerId": 9999
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.errors").isEmpty());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": " x ",
                                  "description": "1234",
                                  "tags": ["ok", ""],
                                  "ownerId": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.description").exists())
                .andExpect(jsonPath("$.errors['tags[1]']").exists())
                .andExpect(jsonPath("$.errors.ownerId").exists());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Missing ownerId",
                                  "description": "Valid description",
                                  "tags": ["ceramics"]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").exists());

        mockMvc.perform(get("/api/listings/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/api/listings/9999"));

        mockMvc.perform(get("/api/listings/by-owner/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/api/listings/by-owner/9999"));

        mockMvc.perform(get("/api/listings/by-owner/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").exists());

        mockMvc.perform(get("/api/listings/by-owner/notanumber"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").exists());

        mockMvc.perform(get("/api/listings").param("page", "0").param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.size").exists());

        mockMvc.perform(get("/api/listings/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());

        // Malformed PATCH value type
        Long productId = createProduct("Valid mug", "Valid stoneware mug", "[\"ceramics\"]", ownerId);
        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ownerId": "invalid"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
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

    private Long createProduct(String name, String description, String tagsJson, Long ownerId) throws Exception {
        String payload = """
                {
                  "name": "%s",
                  "description": "%s",
                  "tags": %s,
                  "ownerId": %d
                }
                """.formatted(name, description, tagsJson, ownerId);

        String response = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }
}
