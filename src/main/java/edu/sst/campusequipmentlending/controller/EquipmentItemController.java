package edu.sst.campusequipmentlending.controller;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPageResponse;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.service.EquipmentItemService;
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
@RequestMapping("/api/listings")
public class EquipmentItemController {

    private final EquipmentItemService itemService;

    public EquipmentItemController(EquipmentItemService itemService) {
        this.itemService = itemService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EquipmentItemResponse create(@Valid @RequestBody EquipmentItemCreateRequest request) {
        return itemService.create(request);
    }

    @GetMapping
    public EquipmentItemPageResponse findAll(
            @RequestParam(name = "page", defaultValue = "0")
            @Min(value = 0, message = "must be greater than or equal to 0") int page,
            @RequestParam(name = "size", defaultValue = "10")
            @Min(value = 1, message = "must be between 1 and 100")
            @Max(value = 100, message = "must be between 1 and 100") int size) {
        return itemService.findAll(page, size);
    }

    @GetMapping("/{id}")
    public EquipmentItemResponse findById(
            @PathVariable("id") @Positive(message = "must be a positive integer") Long id) {
        return itemService.findById(id);
    }

    @PutMapping("/{id}")
    public EquipmentItemResponse replace(
            @PathVariable("id") @Positive(message = "must be a positive integer") Long id,
            @Valid @RequestBody EquipmentItemReplaceRequest request) {
        return itemService.replace(id, request);
    }

    @PatchMapping("/{id}")
    public EquipmentItemResponse patch(
            @PathVariable("id") @Positive(message = "must be a positive integer") Long id,
            @Valid @RequestBody EquipmentItemPatchRequest request) {
        return itemService.patch(id, request);
    }

    @GetMapping("/search")
    public EquipmentItemPageResponse searchByTag(
            @RequestParam(name = "tag") @NotNull(message = "is required")
            @TrimmedLength(min = 1, max = 40) String tag,
            @RequestParam(name = "page", defaultValue = "0")
            @Min(value = 0, message = "must be greater than or equal to 0") int page,
            @RequestParam(name = "size", defaultValue = "10")
            @Min(value = 1, message = "must be between 1 and 100")
            @Max(value = 100, message = "must be between 1 and 100") int size) {
        return itemService.searchByTag(tag, page, size);
    }

    @GetMapping("/by-owner/{ownerId}")
    public EquipmentItemPageResponse findByOwnerId(
            @PathVariable("ownerId") @Positive(message = "must be a positive integer") Long ownerId,
            @RequestParam(name = "page", defaultValue = "0")
            @Min(value = 0, message = "must be greater than or equal to 0") int page,
            @RequestParam(name = "size", defaultValue = "10")
            @Min(value = 1, message = "must be between 1 and 100")
            @Max(value = 100, message = "must be between 1 and 100") int size) {
        return itemService.findByOwnerId(ownerId, page, size);
    }
}
