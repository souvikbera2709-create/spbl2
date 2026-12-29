package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class SellerProfileService {

    private final SellerProfileRepository sellerProfileRepository;

    public SellerProfileService(SellerProfileRepository sellerProfileRepository) {
        this.sellerProfileRepository = sellerProfileRepository;
    }

    @Transactional
    public SellerProfileResponse create(SellerProfileCreateRequest request) {
        SellerProfileCreateRequest body = ServiceValidation.requireBody(request, "Request body is required");
        String shopName = ServiceValidation.requireText(body.shopName(), "shopName", ServiceValidation.MAX_NAME_LENGTH);
        String email = ServiceValidation.requireEmail(body.email());
        String description = ServiceValidation.normalizeOptionalText(
                body.description(), "description", ServiceValidation.MAX_DESCRIPTION_LENGTH);
        Set<String> categories = ServiceValidation.normalizeTags(body.categories(), "categories");

        ensureEmailAvailable(email, null);

        SellerProfile profile = new SellerProfile(shopName, email, description, categories);
        return toResponse(saveWithConflictHandling(profile));
    }

    public List<SellerProfileResponse> findAll() {
        return sellerProfileRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public SellerProfileResponse findById(Long id) {
        return toResponse(getRequiredProfile(id));
    }

    @Transactional
    public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
        SellerProfile existing = getRequiredProfile(id);
        SellerProfileReplaceRequest body = ServiceValidation.requireBody(request, "Request body is required");

        String shopName = ServiceValidation.requireText(body.shopName(), "shopName", ServiceValidation.MAX_NAME_LENGTH);
        String email = ServiceValidation.requireEmail(body.email());
        String description = ServiceValidation.normalizeOptionalText(
                body.description(), "description", ServiceValidation.MAX_DESCRIPTION_LENGTH);
        Set<String> categories = ServiceValidation.normalizeTags(body.categories(), "categories");

        ensureEmailAvailable(email, existing.getId());

        existing.setShopName(shopName);
        existing.setEmail(email);
        existing.setDescription(description);
        existing.setCategories(categories);

        return toResponse(saveWithConflictHandling(existing));
    }

    @Transactional
    public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
        SellerProfile existing = getRequiredProfile(id);
        SellerProfilePatchRequest body = ServiceValidation.requireBody(request, "Request body is required");

        // Omitted fields and explicit null values both leave the stored field unchanged.
        if (body.shopName() != null) {
            existing.setShopName(ServiceValidation.requireText(
                    body.shopName(), "shopName", ServiceValidation.MAX_NAME_LENGTH));
        }
        if (body.email() != null) {
            String email = ServiceValidation.requireEmail(body.email());
            ensureEmailAvailable(email, existing.getId());
            existing.setEmail(email);
        }
        if (body.description() != null) {
            existing.setDescription(ServiceValidation.normalizeOptionalText(
                    body.description(), "description", ServiceValidation.MAX_DESCRIPTION_LENGTH));
        }
        if (body.categories() != null) {
            existing.setCategories(ServiceValidation.normalizeTags(body.categories(), "categories"));
        }

        return toResponse(saveWithConflictHandling(existing));
    }

    public List<SellerProfileResponse> searchByTag(String tag) {
        String normalizedTag = ServiceValidation.requireTagQuery(tag);
        return sellerProfileRepository.findDistinctByTag(normalizedTag).stream()
                .map(this::toResponse)
                .toList();
    }

    private SellerProfile getRequiredProfile(Long id) {
        Long validId = ServiceValidation.requirePositiveId(id, "id");
        return sellerProfileRepository.findById(validId)
                .orElseThrow(() -> ServiceValidation.notFound("Seller profile not found with id: " + validId));
    }

    private void ensureEmailAvailable(String email, Long currentProfileId) {
        sellerProfileRepository.findByEmailIgnoreCase(email).ifPresent(found -> {
            if (currentProfileId == null || !found.getId().equals(currentProfileId)) {
                throw ServiceValidation.conflict("Contact email is already in use: " + email);
            }
        });
    }

    private SellerProfile saveWithConflictHandling(SellerProfile profile) {
        try {
            return sellerProfileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw ServiceValidation.conflict("Contact email is already in use: " + profile.getEmail());
        }
    }

    private SellerProfileResponse toResponse(SellerProfile profile) {
        List<String> sortedCategories = profile.getCategories().stream()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
        return new SellerProfileResponse(
                profile.getId(),
                profile.getShopName(),
                profile.getEmail(),
                profile.getDescription(),
                sortedCategories
        );
    }
}
