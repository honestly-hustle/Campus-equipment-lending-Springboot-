package edu.sst.campusequipmentlending.controller;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.service.LendingDeskProfileService;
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
    public List<LendingDeskProfileResponse> findAll() {
        return profileService.findAll();
    }

    @GetMapping("/{id}")
    public LendingDeskProfileResponse findById(@PathVariable Long id) {
        return profileService.findById(id);
    }

    @PutMapping("/{id}")
    public LendingDeskProfileResponse replace(@PathVariable Long id,
                                              @Valid @RequestBody LendingDeskProfileReplaceRequest request) {
        return profileService.replace(id, request);
    }

    @PatchMapping("/{id}")
    public LendingDeskProfileResponse patch(@PathVariable Long id,
                                            @Valid @RequestBody LendingDeskProfilePatchRequest request) {
        return profileService.patch(id, request);
    }

    @GetMapping("/search")
    public List<LendingDeskProfileResponse> searchByTag(@RequestParam(name = "tag") String tag) {
        return profileService.searchByTag(tag);
    }
}
