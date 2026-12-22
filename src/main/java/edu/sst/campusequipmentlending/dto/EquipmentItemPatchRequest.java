package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Set;

/**
 * Partial update payload for an equipment item listing.
 * Omitted fields and explicit {@code null} values leave the stored value unchanged.
 */
public record EquipmentItemPatchRequest(
        @Size(max = 120, message = "assetName must be at most 120 characters")
        String assetName,

        @Size(max = 1000, message = "description must be at most 1000 characters")
        String description,

        @Size(min = 1, message = "categories must contain at least one category when provided")
        Set<@NotBlank(message = "category must not be blank")
                @Size(max = 60, message = "category must be at most 60 characters") String> categories,

        Long ownerId
) {
}
