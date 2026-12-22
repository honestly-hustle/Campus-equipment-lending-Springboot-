package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Set;

/**
 * Partial update payload for a lending desk profile.
 * Omitted fields and explicit {@code null} values leave the stored value unchanged.
 */
public record LendingDeskProfilePatchRequest(
        @Size(max = 120, message = "deskName must be at most 120 characters")
        String deskName,

        @Email(message = "email must be a valid email address")
        @Size(max = 255, message = "email must be at most 255 characters")
        String email,

        @Size(max = 1000, message = "equipmentSummary must be at most 1000 characters")
        String equipmentSummary,

        @Size(min = 1, message = "categories must contain at least one category when provided")
        Set<@NotBlank(message = "category must not be blank")
                @Size(max = 60, message = "category must be at most 60 characters") String> categories
) {
}
