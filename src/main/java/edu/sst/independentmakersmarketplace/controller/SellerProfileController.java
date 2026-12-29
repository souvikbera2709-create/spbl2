package edu.sst.independentmakersmarketplace.controller;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePageResponse;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.service.SellerProfileService;
import edu.sst.independentmakersmarketplace.validation.TrimmedSize;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profiles")
public class SellerProfileController {

    private final SellerProfileService sellerProfileService;

    public SellerProfileController(SellerProfileService sellerProfileService) {
        this.sellerProfileService = sellerProfileService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SellerProfileResponse create(@Valid @RequestBody SellerProfileCreateRequest request) {
        return sellerProfileService.create(request);
    }

    @GetMapping
    public SellerProfilePageResponse findAll(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page must be at least 0") int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "size must be between 1 and 100")
            @Max(value = 100, message = "size must be between 1 and 100") int size
    ) {
        return sellerProfileService.findAll(page, size);
    }

    @GetMapping("/{id}")
    public SellerProfileResponse findById(
            @PathVariable @Positive(message = "id must be a positive integer") Long id
    ) {
        return sellerProfileService.findById(id);
    }

    @PutMapping("/{id}")
    public SellerProfileResponse replace(
            @PathVariable @Positive(message = "id must be a positive integer") Long id,
            @Valid @RequestBody SellerProfileReplaceRequest request
    ) {
        return sellerProfileService.replace(id, request);
    }

    @PatchMapping("/{id}")
    public SellerProfileResponse patch(
            @PathVariable @Positive(message = "id must be a positive integer") Long id,
            @Valid @RequestBody SellerProfilePatchRequest request
    ) {
        return sellerProfileService.patch(id, request);
    }

    @GetMapping("/search")
    public SellerProfilePageResponse searchByTag(
            @RequestParam("tag")
            @NotBlank(message = "tag must not be blank")
            @TrimmedSize(min = 1, max = 40, message = "tag must be between 1 and 40 characters after trimming")
            String tag,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page must be at least 0") int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "size must be between 1 and 100")
            @Max(value = 100, message = "size must be between 1 and 100") int size
    ) {
        return sellerProfileService.searchByTag(tag, page, size);
    }
}
