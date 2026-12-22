package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record LendingDeskProfileReplaceRequest(
        @NotBlank(message = "deskName must not be blank")
        @Size(max = 120, message = "deskName must be at most 120 characters")
        String deskName,

        @NotBlank(message = "email must not be blank")
        @Email(message = "email must be a valid email address")
        @Size(max = 255, message = "email must be at most 255 characters")
        String email,

        @NotBlank(message = "equipmentSummary must not be blank")
        @Size(max = 1000, message = "equipmentSummary must be at most 1000 characters")
        String equipmentSummary,

        @NotEmpty(message = "categories must contain at least one category")
        Set<@NotBlank(message = "category must not be blank")
                @Size(max = 60, message = "category must be at most 60 characters") String> categories
) {
}
