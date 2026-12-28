package edu.sst.campusequipmentlending.dto;

import edu.sst.campusequipmentlending.validation.NoExplicitNulls;
import edu.sst.campusequipmentlending.validation.PatchRequest;
import edu.sst.campusequipmentlending.validation.TrimmedLength;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Partial update payload for an equipment item listing.
 *
 * <ul>
 *   <li>Omitted fields are left unchanged; an empty body {@code {}} is a valid no-op.</li>
 *   <li>Supplied fields are validated with the same rules as create.</li>
 *   <li>Explicit {@code null} is rejected for every field (all details are required).</li>
 *   <li>{@code "categories": []} clears all tags.</li>
 * </ul>
 */
@NoExplicitNulls
public class EquipmentItemPatchRequest extends PatchRequest {

    @TrimmedLength(min = 2, max = 100)
    private String assetName;

    @TrimmedLength(min = 5, max = 1000)
    private String description;

    @Size(max = 10, message = "must contain at most 10 tags")
    private List<@NotNull(message = "tag must not be null")
                 @TrimmedLength(min = 1, max = 40, message = "tag must be between {min} and {max} characters after trimming",
                         blankMessage = "tag must not be blank")
                 String> categories;

    @Positive(message = "must be a positive integer")
    private Long ownerId;

    public EquipmentItemPatchRequest() {
    }

    public String assetName() {
        return assetName;
    }

    public void setAssetName(String assetName) {
        recordValue("assetName", assetName);
        this.assetName = assetName;
    }

    public String description() {
        return description;
    }

    public void setDescription(String description) {
        recordValue("description", description);
        this.description = description;
    }

    public List<String> categories() {
        return categories;
    }

    public void setCategories(List<String> categories) {
        recordValue("categories", categories);
        this.categories = categories;
    }

    public Long ownerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        recordValue("ownerId", ownerId);
        this.ownerId = ownerId;
    }
}
