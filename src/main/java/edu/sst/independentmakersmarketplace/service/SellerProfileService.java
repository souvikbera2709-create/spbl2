package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePageResponse;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.DuplicateSellerProfileEmailException;
import edu.sst.independentmakersmarketplace.exception.SellerProfileNotFoundException;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
        String shopName = ServiceValidation.requireText(
                body.shopName(), "shopName", ServiceValidation.MIN_NAME_LENGTH, ServiceValidation.MAX_NAME_LENGTH);
        String email = ServiceValidation.requireEmail(body.email());
        String description = ServiceValidation.requireText(
                body.description(), "description",
                ServiceValidation.MIN_DESCRIPTION_LENGTH, ServiceValidation.MAX_DESCRIPTION_LENGTH);
        Set<String> categories = ServiceValidation.requireAndNormalizeTags(body.categories(), "categories");

        ensureEmailAvailable(email, null);

        SellerProfile profile = new SellerProfile(shopName, email, description, categories);
        return toResponse(saveWithConflictHandling(profile));
    }

    public SellerProfilePageResponse findAll(int page, int size) {
        Pageable pageable = ServiceValidation.createPageable(page, size);
        return toPageResponse(sellerProfileRepository.findAll(pageable));
    }

    public SellerProfileResponse findById(Long id) {
        return toResponse(getRequiredProfile(id));
    }

    @Transactional
    public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
        SellerProfile existing = getRequiredProfile(id);
        SellerProfileReplaceRequest body = ServiceValidation.requireBody(request, "Request body is required");

        String shopName = ServiceValidation.requireText(
                body.shopName(), "shopName", ServiceValidation.MIN_NAME_LENGTH, ServiceValidation.MAX_NAME_LENGTH);
        String email = ServiceValidation.requireEmail(body.email());
        String description = ServiceValidation.requireText(
                body.description(), "description",
                ServiceValidation.MIN_DESCRIPTION_LENGTH, ServiceValidation.MAX_DESCRIPTION_LENGTH);
        Set<String> categories = ServiceValidation.requireAndNormalizeTags(body.categories(), "categories");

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

        boolean changed = false;
        if (body.hasShopName()) {
            existing.setShopName(ServiceValidation.requireText(
                    body.getShopName(), "shopName",
                    ServiceValidation.MIN_NAME_LENGTH, ServiceValidation.MAX_NAME_LENGTH));
            changed = true;
        }
        if (body.hasEmail()) {
            String email = ServiceValidation.requireEmail(body.getEmail());
            ensureEmailAvailable(email, existing.getId());
            existing.setEmail(email);
            changed = true;
        }
        if (body.hasDescription()) {
            existing.setDescription(ServiceValidation.requireText(
                    body.getDescription(), "description",
                    ServiceValidation.MIN_DESCRIPTION_LENGTH, ServiceValidation.MAX_DESCRIPTION_LENGTH));
            changed = true;
        }
        if (body.hasCategories()) {
            existing.setCategories(ServiceValidation.requireAndNormalizeTags(body.getCategories(), "categories"));
            changed = true;
        }

        return changed ? toResponse(saveWithConflictHandling(existing)) : toResponse(existing);
    }

    public SellerProfilePageResponse searchByTag(String tag, int page, int size) {
        String normalizedTag = ServiceValidation.requireTagQuery(tag);
        Pageable pageable = ServiceValidation.createPageable(page, size);
        return toPageResponse(sellerProfileRepository.findDistinctByTag(normalizedTag, pageable));
    }

    private SellerProfile getRequiredProfile(Long id) {
        Long validId = ServiceValidation.requirePositiveId(id, "id");
        return sellerProfileRepository.findById(validId)
                .orElseThrow(() -> new SellerProfileNotFoundException(
                        "Seller profile not found with id: " + validId));
    }

    private void ensureEmailAvailable(String email, Long currentProfileId) {
        sellerProfileRepository.findByEmailIgnoreCase(email).ifPresent(found -> {
            if (currentProfileId == null || !found.getId().equals(currentProfileId)) {
                throw new DuplicateSellerProfileEmailException(
                        "Contact email is already in use: " + email);
            }
        });
    }

    private SellerProfile saveWithConflictHandling(SellerProfile profile) {
        try {
            return sellerProfileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateSellerProfileEmailException(
                    "Contact email is already in use: " + profile.getEmail());
        }
    }

    private SellerProfilePageResponse toPageResponse(Page<SellerProfile> result) {
        List<SellerProfileResponse> content = result.getContent().stream()
                .map(this::toResponse)
                .toList();
        boolean empty = result.isEmpty();
        return new SellerProfilePageResponse(
                content,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                empty || result.isFirst(),
                empty || result.isLast()
        );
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
