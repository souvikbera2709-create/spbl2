package edu.sst.independentmakersmarketplace.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import edu.sst.independentmakersmarketplace.validation.ValidProductPatch;

import java.util.List;

/**
 * Request body for partially updating a product listing ({@code PATCH /api/listings/{id}}).
 * Omitted fields remain unchanged, explicit {@code null} values are rejected with HTTP 400,
 * {@code []} clears {@code tags}, and {@code {}} is a valid no-op.
 */
@ValidProductPatch
public class ProductPatchRequest {

    private String name;
    private boolean namePresent;

    private String description;
    private boolean descriptionPresent;

    private List<String> tags;
    private boolean tagsPresent;

    private Long ownerId;
    private boolean ownerIdPresent;

    public ProductPatchRequest() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.namePresent = true;
    }

    @JsonIgnore
    public boolean hasName() {
        return namePresent;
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

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
        this.tagsPresent = true;
    }

    @JsonIgnore
    public boolean hasTags() {
        return tagsPresent;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.ownerIdPresent = true;
    }

    @JsonIgnore
    public boolean hasOwnerId() {
        return ownerIdPresent;
    }
}
