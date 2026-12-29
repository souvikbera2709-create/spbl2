package edu.sst.independentmakersmarketplace.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import edu.sst.independentmakersmarketplace.validation.ValidSellerProfilePatch;

import java.util.List;

/**
 * Request body for partially updating a seller profile ({@code PATCH /api/profiles/{id}}).
 * Omitted fields remain unchanged, explicit {@code null} values are rejected with HTTP 400,
 * {@code []} clears {@code categories}, and {@code {}} is a valid no-op.
 */
@ValidSellerProfilePatch
public class SellerProfilePatchRequest {

    private String shopName;
    private boolean shopNamePresent;

    private String email;
    private boolean emailPresent;

    private String description;
    private boolean descriptionPresent;

    private List<String> categories;
    private boolean categoriesPresent;

    public SellerProfilePatchRequest() {
    }

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
        this.shopNamePresent = true;
    }

    @JsonIgnore
    public boolean hasShopName() {
        return shopNamePresent;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        this.emailPresent = true;
    }

    @JsonIgnore
    public boolean hasEmail() {
        return emailPresent;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        this.descriptionPresent = true;
    }

    @JsonIgnore
    public boolean hasDescription() {
        return descriptionPresent;
    }

    public List<String> getCategories() {
        return categories;
    }

    public void setCategories(List<String> categories) {
        this.categories = categories;
        this.categoriesPresent = true;
    }

    @JsonIgnore
    public boolean hasCategories() {
        return categoriesPresent;
    }
}
