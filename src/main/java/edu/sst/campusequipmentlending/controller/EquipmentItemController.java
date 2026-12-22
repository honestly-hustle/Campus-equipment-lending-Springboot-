package edu.sst.campusequipmentlending.controller;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.service.EquipmentItemService;
import jakarta.validation.Valid;
import java.util.List;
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
    public List<EquipmentItemResponse> findAll() {
        return itemService.findAll();
    }

    @GetMapping("/{id}")
    public EquipmentItemResponse findById(@PathVariable Long id) {
        return itemService.findById(id);
    }

    @PutMapping("/{id}")
    public EquipmentItemResponse replace(@PathVariable Long id,
                                         @Valid @RequestBody EquipmentItemReplaceRequest request) {
        return itemService.replace(id, request);
    }

    @PatchMapping("/{id}")
    public EquipmentItemResponse patch(@PathVariable Long id,
                                       @Valid @RequestBody EquipmentItemPatchRequest request) {
        return itemService.patch(id, request);
    }

    @GetMapping("/search")
    public List<EquipmentItemResponse> searchByTag(@RequestParam(name = "tag") String tag) {
        return itemService.searchByTag(tag);
    }

    @GetMapping("/by-owner/{ownerId}")
    public List<EquipmentItemResponse> findByOwnerId(@PathVariable Long ownerId) {
        return itemService.findByOwnerId(ownerId);
    }
}
