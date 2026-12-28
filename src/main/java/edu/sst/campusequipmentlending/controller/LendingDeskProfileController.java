package edu.sst.campusequipmentlending.controller;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePageResponse;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.service.LendingDeskProfileService;
import edu.sst.campusequipmentlending.validation.TrimmedLength;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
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

/**
 * Request bodies use {@code @Valid}; path variables and query parameters carry Jakarta constraints
 * that Spring MVC's built-in method validation enforces before the service is called.
 */
@RestController
@RequestMapping("/api/profiles")
public class LendingDeskProfileController {

    private final LendingDeskProfileService profileService;

    public LendingDeskProfileController(LendingDeskProfileService profileService) {
        this.profileService = profileService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LendingDeskProfileResponse create(@Valid @RequestBody LendingDeskProfileCreateRequest request) {
        return profileService.create(request);
    }

    @GetMapping
    public LendingDeskProfilePageResponse findAll(
            @RequestParam(name = "page", defaultValue = "0")
            @Min(value = 0, message = "must be greater than or equal to 0") int page,
            @RequestParam(name = "size", defaultValue = "10")
            @Min(value = 1, message = "must be between 1 and 100")
            @Max(value = 100, message = "must be between 1 and 100") int size) {
        return profileService.findAll(page, size);
    }

    @GetMapping("/{id}")
    public LendingDeskProfileResponse findById(
            @PathVariable("id") @Positive(message = "must be a positive integer") Long id) {
        return profileService.findById(id);
    }

    @PutMapping("/{id}")
    public LendingDeskProfileResponse replace(
            @PathVariable("id") @Positive(message = "must be a positive integer") Long id,
            @Valid @RequestBody LendingDeskProfileReplaceRequest request) {
        return profileService.replace(id, request);
    }

    @PatchMapping("/{id}")
    public LendingDeskProfileResponse patch(
            @PathVariable("id") @Positive(message = "must be a positive integer") Long id,
            @Valid @RequestBody LendingDeskProfilePatchRequest request) {
        return profileService.patch(id, request);
    }

    @GetMapping("/search")
    public LendingDeskProfilePageResponse searchByTag(
            @RequestParam(name = "tag") @NotNull(message = "is required")
            @TrimmedLength(min = 1, max = 40) String tag,
            @RequestParam(name = "page", defaultValue = "0")
            @Min(value = 0, message = "must be greater than or equal to 0") int page,
            @RequestParam(name = "size", defaultValue = "10")
            @Min(value = 1, message = "must be between 1 and 100")
            @Max(value = 100, message = "must be between 1 and 100") int size) {
        return profileService.searchByTag(tag, page, size);
    }
}
