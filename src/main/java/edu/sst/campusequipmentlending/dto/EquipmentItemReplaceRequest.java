package edu.sst.campusequipmentlending.dto;

import edu.sst.campusequipmentlending.validation.TrimmedLength;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record EquipmentItemReplaceRequest(
        @NotNull(message = "is required")
        @TrimmedLength(min = 2, max = 100)
        String assetName,

        @NotNull(message = "is required")
        @TrimmedLength(min = 5, max = 1000)
        String description,

        @NotNull(message = "is required")
        @Size(max = 10, message = "must contain at most 10 tags")
        List<@NotNull(message = "tag must not be null")
             @TrimmedLength(min = 1, max = 40, message = "tag must be between {min} and {max} characters after trimming",
                     blankMessage = "tag must not be blank")
             String> categories,

        @NotNull(message = "is required")
        @Positive(message = "must be a positive integer")
        Long ownerId
) {
}
