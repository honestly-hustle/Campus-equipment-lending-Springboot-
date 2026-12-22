package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import java.util.Comparator;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class LendingDeskProfileService {

    private final LendingDeskProfileRepository profileRepository;

    public LendingDeskProfileService(LendingDeskProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    public LendingDeskProfileResponse create(LendingDeskProfileCreateRequest request) {
        String normalizedEmail = InputRules.normalizeEmail(request.email());
        ensureEmailAvailable(normalizedEmail, null);

        LendingDeskProfile profile = new LendingDeskProfile();
        profile.setDeskName(InputRules.requireCleanText(request.deskName(), "deskName"));
        profile.setEmail(normalizedEmail);
        profile.setEquipmentSummary(InputRules.requireCleanText(request.equipmentSummary(), "equipmentSummary"));
        profile.setCategories(InputRules.normalizeCategories(request.categories()));

        return toResponse(persistProfile(profile));
    }

    @Transactional(readOnly = true)
    public List<LendingDeskProfileResponse> findAll() {
        return profileRepository.findAll().stream()
                .map(this::toResponse)
                .sorted(Comparator.comparing(LendingDeskProfileResponse::id))
                .toList();
    }

    @Transactional(readOnly = true)
    public LendingDeskProfileResponse findById(Long id) {
        return toResponse(loadProfileOrThrow(id));
    }

    public LendingDeskProfileResponse replace(Long id, LendingDeskProfileReplaceRequest request) {
        LendingDeskProfile profile = loadProfileOrThrow(id);
        String normalizedEmail = InputRules.normalizeEmail(request.email());
        ensureEmailAvailable(normalizedEmail, id);

        profile.setDeskName(InputRules.requireCleanText(request.deskName(), "deskName"));
        profile.setEmail(normalizedEmail);
        profile.setEquipmentSummary(InputRules.requireCleanText(request.equipmentSummary(), "equipmentSummary"));
        profile.setCategories(InputRules.normalizeCategories(request.categories()));

        return toResponse(persistProfile(profile));
    }

    public LendingDeskProfileResponse patch(Long id, LendingDeskProfilePatchRequest request) {
        LendingDeskProfile profile = loadProfileOrThrow(id);

        if (request.deskName() != null) {
            profile.setDeskName(InputRules.requireCleanText(request.deskName(), "deskName"));
        }
        if (request.email() != null) {
            String normalizedEmail = InputRules.normalizeEmail(request.email());
            ensureEmailAvailable(normalizedEmail, id);
            profile.setEmail(normalizedEmail);
        }
        if (request.equipmentSummary() != null) {
            profile.setEquipmentSummary(InputRules.requireCleanText(request.equipmentSummary(), "equipmentSummary"));
        }
        if (request.categories() != null) {
            profile.setCategories(InputRules.normalizeCategories(request.categories()));
        }

        return toResponse(persistProfile(profile));
    }

    @Transactional(readOnly = true)
    public List<LendingDeskProfileResponse> searchByTag(String tag) {
        String searchTerm = InputRules.requireSearchTag(tag);
        return profileRepository.findDistinctByTag(searchTerm).stream()
                .map(this::toResponse)
                .sorted(Comparator.comparing(LendingDeskProfileResponse::id))
                .toList();
    }

    private LendingDeskProfile loadProfileOrThrow(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Lending desk profile " + id + " not found"));
    }

    private void ensureEmailAvailable(String normalizedEmail, Long currentProfileId) {
        profileRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(existing -> !existing.getId().equals(currentProfileId))
                .ifPresent(existing -> {
                    throw duplicateEmailException();
                });
    }

    /**
     * Flushes immediately so unique-constraint races surface as 409 Conflict inside this method.
     */
    private LendingDeskProfile persistProfile(LendingDeskProfile profile) {
        try {
            return profileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw duplicateEmailException();
        }
    }

    private static ResponseStatusException duplicateEmailException() {
        return new ResponseStatusException(
                HttpStatus.CONFLICT, "Contact email is already assigned to another lending desk profile");
    }

    private LendingDeskProfileResponse toResponse(LendingDeskProfile profile) {
        return new LendingDeskProfileResponse(
                profile.getId(),
                profile.getDeskName(),
                profile.getEmail(),
                profile.getEquipmentSummary(),
                InputRules.sortCategories(profile.getCategories())
        );
    }
}
