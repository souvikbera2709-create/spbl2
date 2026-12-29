package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final SellerProfileRepository sellerProfileRepository;

    public ProductService(ProductRepository productRepository,
                          SellerProfileRepository sellerProfileRepository) {
        this.productRepository = productRepository;
        this.sellerProfileRepository = sellerProfileRepository;
    }

    @Transactional
    public ProductResponse create(ProductCreateRequest request) {
        ProductCreateRequest body = ServiceValidation.requireBody(request, "Request body is required");
        String name = ServiceValidation.requireText(body.name(), "name", ServiceValidation.MAX_NAME_LENGTH);
        String description = ServiceValidation.normalizeOptionalText(
                body.description(), "description", ServiceValidation.MAX_DESCRIPTION_LENGTH);
        Set<String> tags = ServiceValidation.normalizeTags(body.tags(), "tags");
        SellerProfile owner = getRequiredOwner(body.ownerId());

        Product product = new Product(name, description, tags, owner);
        return toResponse(productRepository.saveAndFlush(product));
    }

    public List<ProductResponse> findAll() {
        return productRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public ProductResponse findById(Long id) {
        return toResponse(getRequiredProduct(id));
    }

    @Transactional
    public ProductResponse replace(Long id, ProductReplaceRequest request) {
        Product existing = getRequiredProduct(id);
        ProductReplaceRequest body = ServiceValidation.requireBody(request, "Request body is required");

        String name = ServiceValidation.requireText(body.name(), "name", ServiceValidation.MAX_NAME_LENGTH);
        String description = ServiceValidation.normalizeOptionalText(
                body.description(), "description", ServiceValidation.MAX_DESCRIPTION_LENGTH);
        Set<String> tags = ServiceValidation.normalizeTags(body.tags(), "tags");
        SellerProfile owner = getRequiredOwner(body.ownerId());

        existing.setName(name);
        existing.setDescription(description);
        existing.setTags(tags);
        existing.setOwner(owner);

        return toResponse(productRepository.saveAndFlush(existing));
    }

    @Transactional
    public ProductResponse patch(Long id, ProductPatchRequest request) {
        Product existing = getRequiredProduct(id);
        ProductPatchRequest body = ServiceValidation.requireBody(request, "Request body is required");

        // Omitted fields and explicit null values both leave the stored field unchanged.
        if (body.name() != null) {
            existing.setName(ServiceValidation.requireText(
                    body.name(), "name", ServiceValidation.MAX_NAME_LENGTH));
        }
        if (body.description() != null) {
            existing.setDescription(ServiceValidation.normalizeOptionalText(
                    body.description(), "description", ServiceValidation.MAX_DESCRIPTION_LENGTH));
        }
        if (body.tags() != null) {
            existing.setTags(ServiceValidation.normalizeTags(body.tags(), "tags"));
        }
        if (body.ownerId() != null) {
            existing.setOwner(getRequiredOwner(body.ownerId()));
        }

        return toResponse(productRepository.saveAndFlush(existing));
    }

    public List<ProductResponse> searchByTag(String tag) {
        String normalizedTag = ServiceValidation.requireTagQuery(tag);
        return productRepository.findDistinctByTag(normalizedTag).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<ProductResponse> findByOwnerId(Long ownerId) {
        Long validOwnerId = ServiceValidation.requirePositiveId(ownerId, "ownerId");
        if (!sellerProfileRepository.existsById(validOwnerId)) {
            throw ServiceValidation.notFound("Seller profile not found with id: " + validOwnerId);
        }
        return productRepository.findByOwner_Id(validOwnerId).stream()
                .map(this::toResponse)
                .toList();
    }

    private Product getRequiredProduct(Long id) {
        Long validId = ServiceValidation.requirePositiveId(id, "id");
        return productRepository.findById(validId)
                .orElseThrow(() -> ServiceValidation.notFound("Product listing not found with id: " + validId));
    }

    private SellerProfile getRequiredOwner(Long ownerId) {
        Long validOwnerId = ServiceValidation.requirePositiveId(ownerId, "ownerId");
        return sellerProfileRepository.findById(validOwnerId)
                .orElseThrow(() -> ServiceValidation.notFound("Seller profile not found with id: " + validOwnerId));
    }

    private ProductResponse toResponse(Product product) {
        List<String> sortedTags = product.getTags().stream()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                sortedTags,
                product.getOwner().getId()
        );
    }
}
