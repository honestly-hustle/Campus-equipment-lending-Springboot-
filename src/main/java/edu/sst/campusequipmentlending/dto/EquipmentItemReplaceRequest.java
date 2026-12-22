package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record EquipmentItemReplaceRequest(
        @NotBlank(message = "assetName must not be blank")
        @Size(max = 120, message = "assetName must be at most 120 characters")
        String assetName,

        @NotBlank(message = "description must not be blank")
        @Size(max = 1000, message = "description must be at most 1000 characters")
        String description,

        @NotEmpty(message = "categories must contain at least one category")
        Set<@NotBlank(message = "category must not be blank")
                @Size(max = 60, message = "category must be at most 60 characters") String> categories,

        @NotNull(message = "ownerId is required")
        Long ownerId
) {
}
