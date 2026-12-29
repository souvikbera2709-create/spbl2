package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPageResponse;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.ProductNotFoundException;
import edu.sst.independentmakersmarketplace.exception.SellerProfileNotFoundException;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
        String name = ServiceValidation.requireText(
                body.name(), "name", ServiceValidation.MIN_NAME_LENGTH, ServiceValidation.MAX_NAME_LENGTH);
        String description = ServiceValidation.requireText(
                body.description(), "description",
                ServiceValidation.MIN_DESCRIPTION_LENGTH, ServiceValidation.MAX_DESCRIPTION_LENGTH);
        Set<String> tags = ServiceValidation.requireAndNormalizeTags(body.tags(), "tags");
        SellerProfile owner = getRequiredOwner(body.ownerId());

        Product product = new Product(name, description, tags, owner);
        return toResponse(productRepository.saveAndFlush(product));
    }

    public ProductPageResponse findAll(int page, int size) {
        Pageable pageable = ServiceValidation.createPageable(page, size);
        return toPageResponse(productRepository.findAll(pageable));
    }

    public ProductResponse findById(Long id) {
        return toResponse(getRequiredProduct(id));
    }

    @Transactional
    public ProductResponse replace(Long id, ProductReplaceRequest request) {
        Product existing = getRequiredProduct(id);
        ProductReplaceRequest body = ServiceValidation.requireBody(request, "Request body is required");

        String name = ServiceValidation.requireText(
                body.name(), "name", ServiceValidation.MIN_NAME_LENGTH, ServiceValidation.MAX_NAME_LENGTH);
        String description = ServiceValidation.requireText(
                body.description(), "description",
                ServiceValidation.MIN_DESCRIPTION_LENGTH, ServiceValidation.MAX_DESCRIPTION_LENGTH);
        Set<String> tags = ServiceValidation.requireAndNormalizeTags(body.tags(), "tags");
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

        boolean changed = false;
        if (body.hasName()) {
            existing.setName(ServiceValidation.requireText(
                    body.getName(), "name",
                    ServiceValidation.MIN_NAME_LENGTH, ServiceValidation.MAX_NAME_LENGTH));
            changed = true;
        }
        if (body.hasDescription()) {
            existing.setDescription(ServiceValidation.requireText(
                    body.getDescription(), "description",
                    ServiceValidation.MIN_DESCRIPTION_LENGTH, ServiceValidation.MAX_DESCRIPTION_LENGTH));
            changed = true;
        }
        if (body.hasTags()) {
            existing.setTags(ServiceValidation.requireAndNormalizeTags(body.getTags(), "tags"));
            changed = true;
        }
        if (body.hasOwnerId()) {
            existing.setOwner(getRequiredOwner(body.getOwnerId()));
            changed = true;
        }

        return changed ? toResponse(productRepository.saveAndFlush(existing)) : toResponse(existing);
    }

    public ProductPageResponse searchByTag(String tag, int page, int size) {
        String normalizedTag = ServiceValidation.requireTagQuery(tag);
        Pageable pageable = ServiceValidation.createPageable(page, size);
        return toPageResponse(productRepository.findDistinctByTag(normalizedTag, pageable));
    }

    public ProductPageResponse findByOwnerId(Long ownerId, int page, int size) {
        Long validOwnerId = ServiceValidation.requirePositiveId(ownerId, "ownerId");
        Pageable pageable = ServiceValidation.createPageable(page, size);
        if (!sellerProfileRepository.existsById(validOwnerId)) {
            throw new SellerProfileNotFoundException("Seller profile not found with id: " + validOwnerId);
        }
        return toPageResponse(productRepository.findByOwner_Id(validOwnerId, pageable));
    }

    private Product getRequiredProduct(Long id) {
        Long validId = ServiceValidation.requirePositiveId(id, "id");
        return productRepository.findById(validId)
                .orElseThrow(() -> new ProductNotFoundException("Product listing not found with id: " + validId));
    }

    private SellerProfile getRequiredOwner(Long ownerId) {
        Long validOwnerId = ServiceValidation.requirePositiveId(ownerId, "ownerId");
        return sellerProfileRepository.findById(validOwnerId)
                .orElseThrow(() -> new SellerProfileNotFoundException(
                        "Seller profile not found with id: " + validOwnerId));
    }

    private ProductPageResponse toPageResponse(Page<Product> result) {
        List<ProductResponse> content = result.getContent().stream()
                .map(this::toResponse)
                .toList();
        boolean empty = result.isEmpty();
        return new ProductPageResponse(
                content,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                empty || result.isFirst(),
                empty || result.isLast()
        );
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
