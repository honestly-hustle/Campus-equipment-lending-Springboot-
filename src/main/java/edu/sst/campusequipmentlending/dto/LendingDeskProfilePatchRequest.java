package edu.sst.campusequipmentlending.dto;

import edu.sst.campusequipmentlending.validation.NoExplicitNulls;
import edu.sst.campusequipmentlending.validation.PatchRequest;
import edu.sst.campusequipmentlending.validation.TrimmedLength;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Partial update payload for a lending desk profile.
 *
 * <ul>
 *   <li>Omitted fields are left unchanged; an empty body {@code {}} is a valid no-op.</li>
 *   <li>Supplied fields are validated with the same rules as create.</li>
 *   <li>Explicit {@code null} is rejected for every field (all details are required).</li>
 *   <li>{@code "categories": []} clears all tags.</li>
 * </ul>
 */
@NoExplicitNulls
public class LendingDeskProfilePatchRequest extends PatchRequest {

    @TrimmedLength(min = 2, max = 100)
    private String deskName;

    @Email(message = "must be a valid email address")
    @Size(max = 254, message = "must be at most 254 characters")
    @TrimmedLength(min = 1)
    private String email;

    @TrimmedLength(min = 5, max = 1000)
    private String equipmentSummary;

    @Size(max = 10, message = "must contain at most 10 tags")
    private List<@NotNull(message = "tag must not be null")
                 @TrimmedLength(min = 1, max = 40, message = "tag must be between {min} and {max} characters after trimming",
                         blankMessage = "tag must not be blank")
                 String> categories;

    public LendingDeskProfilePatchRequest() {
    }

    public String deskName() {
        return deskName;
    }

    public void setDeskName(String deskName) {
        recordValue("deskName", deskName);
        this.deskName = deskName;
    }

    public String email() {
        return email;
    }

    public void setEmail(String email) {
        recordValue("email", email);
        this.email = email;
    }

    public String equipmentSummary() {
        return equipmentSummary;
    }

    public void setEquipmentSummary(String equipmentSummary) {
        recordValue("equipmentSummary", equipmentSummary);
        this.equipmentSummary = equipmentSummary;
    }

    public List<String> categories() {
        return categories;
    }

    public void setCategories(List<String> categories) {
        recordValue("categories", categories);
        this.categories = categories;
    }
}
