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
    void walkthroughCreateSearchAndFindByOwner() throws Exception {
        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        Long sellerId = createProfile("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", "[\"ceramics\"]");
        Long emptySellerId = createProfile("Quiet Studio", "quiet@example.test", "Coming soon", "[\"prints\"]");

        Long productId = createProduct(
                "Glazed tea mug",
                "Handmade blue stoneware mug",
                "[\"drinkware\", \"Drinkware\"]",
                sellerId
        );

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(productId))
                .andExpect(jsonPath("$[0].name").value("Glazed tea mug"))
                .andExpect(jsonPath("$[0].description").value("Handmade blue stoneware mug"))
                .andExpect(jsonPath("$[0].tags", contains("drinkware")))
                .andExpect(jsonPath("$[0].ownerId").value(sellerId));

        mockMvc.perform(get("/api/listings/{id}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId))
                .andExpect(jsonPath("$.ownerId").value(sellerId));

        mockMvc.perform(get("/api/listings/search").param("tag", "DRINKWARE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(productId));

        mockMvc.perform(get("/api/listings/search").param("tag", "drink"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", sellerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(productId));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", emptySellerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void replaceAndPatchUpdateFieldsAndFollowNullPolicy() throws Exception {
        Long firstOwnerId = createProfile("Clay Studio", "clay@example.test", "Ceramics", "[\"ceramics\"]");
        Long secondOwnerId = createProfile("Kiln House", "kiln@example.test", "Stoneware", "[\"stoneware\"]");
        Long productId = createProduct("Glazed tea mug", "Handmade blue stoneware mug", "[\"drinkware\"]", firstOwnerId);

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
                .andExpect(jsonPath("$.name").value("Speckled tea mug"))
                .andExpect(jsonPath("$.description").value("Speckled matte stoneware mug"))
                .andExpect(jsonPath("$.tags", contains("drinkware", "gift")))
                .andExpect(jsonPath("$.ownerId").value(secondOwnerId));

        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "Updated description only",
                                  "name": null,
                                  "tags": null,
                                  "ownerId": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId))
                .andExpect(jsonPath("$.name").value("Speckled tea mug"))
                .andExpect(jsonPath("$.description").value("Updated description only"))
                .andExpect(jsonPath("$.tags", contains("drinkware", "gift")))
                .andExpect(jsonPath("$.ownerId").value(secondOwnerId));
    }

    @Test
    void returnsExpectedErrorStatusesForMissingOwnerAndInvalidInput() throws Exception {
        Long ownerId = createProfile("Clay Studio", "clay@example.test", "Ceramics", "[\"ceramics\"]");

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Orphan mug",
                                  "description": "No owner",
                                  "tags": ["drinkware"],
                                  "ownerId": 9999
                                }
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "   ",
                                  "description": "Blank name",
                                  "tags": ["drinkware"],
                                  "ownerId": %d
                                }
                                """.formatted(ownerId)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Missing ownerId",
                                  "description": "No ownerId",
                                  "tags": ["drinkware"]
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/listings/9999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/by-owner/9999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/by-owner/0"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/listings/search"))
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
