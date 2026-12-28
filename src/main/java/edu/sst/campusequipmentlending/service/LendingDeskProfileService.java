package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePageResponse;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.exception.DuplicateLendingDeskProfileEmailException;
import edu.sst.campusequipmentlending.exception.InvalidRequestException;
import edu.sst.campusequipmentlending.exception.LendingDeskProfileNotFoundException;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import java.util.Locale;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Every public method runs in a transaction, so any exception rolls back all changes and failed
 * requests leave stored data unchanged.
 */
@Service
@Transactional
public class LendingDeskProfileService {

    /** Name of the database unique constraint declared on {@code LendingDeskProfile.email}. */
    static final String EMAIL_UNIQUE_CONSTRAINT = "uk_lending_desk_email";

    private final LendingDeskProfileRepository profileRepository;

    public LendingDeskProfileService(LendingDeskProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    public LendingDeskProfileResponse create(LendingDeskProfileCreateRequest request) {
        requireBody(request);
        String deskName = InputRules.requireName(request.deskName(), "deskName");
        String email = InputRules.normalizeEmail(request.email());
        String summary = InputRules.requireSummary(request.equipmentSummary(), "equipmentSummary");
        Set<String> categories = InputRules.normalizeCategories(request.categories());
        ensureEmailAvailable(email, null);

        LendingDeskProfile profile = new LendingDeskProfile();
        profile.setDeskName(deskName);
        profile.setEmail(email);
        profile.setEquipmentSummary(summary);
        profile.setCategories(categories);
        return toResponse(persistProfile(profile));
    }

    @Transactional(readOnly = true)
    public LendingDeskProfilePageResponse findAll(int page, int size) {
        return toPageResponse(Paging.fetch(page, size, profileRepository::findAll));
    }

    @Transactional(readOnly = true)
    public LendingDeskProfileResponse findById(Long id) {
        return toResponse(loadProfileOrThrow(id));
    }

    public LendingDeskProfileResponse replace(Long id, LendingDeskProfileReplaceRequest request) {
        InputRules.requirePositiveId(id, "id");
        requireBody(request);
        String deskName = InputRules.requireName(request.deskName(), "deskName");
        String email = InputRules.normalizeEmail(request.email());
        String summary = InputRules.requireSummary(request.equipmentSummary(), "equipmentSummary");
        Set<String> categories = InputRules.normalizeCategories(request.categories());

        LendingDeskProfile profile = loadProfileOrThrow(id);
        ensureEmailAvailable(email, id);

        profile.setDeskName(deskName);
        profile.setEmail(email);
        profile.setEquipmentSummary(summary);
        profile.setCategories(categories);
        return toResponse(persistProfile(profile));
    }

    public LendingDeskProfileResponse patch(Long id, LendingDeskProfilePatchRequest request) {
        InputRules.requirePositiveId(id, "id");
        requireBody(request);
        if (!request.explicitNullFields().isEmpty()) {
            String field = request.explicitNullFields().iterator().next();
            throw new InvalidRequestException(field, "must not be null");
        }
        // Validate every supplied value before touching the entity.
        String deskName = request.deskName() == null ? null
                : InputRules.requireName(request.deskName(), "deskName");
        String email = request.email() == null ? null : InputRules.normalizeEmail(request.email());
        String summary = request.equipmentSummary() == null ? null
                : InputRules.requireSummary(request.equipmentSummary(), "equipmentSummary");
        Set<String> categories = request.categories() == null ? null
                : InputRules.normalizeCategories(request.categories());

        LendingDeskProfile profile = loadProfileOrThrow(id);
        if (email != null) {
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (deskName != null) {
            profile.setDeskName(deskName);
        }
        if (summary != null) {
            profile.setEquipmentSummary(summary);
        }
        if (categories != null) {
            profile.setCategories(categories);
        }
        return toResponse(persistProfile(profile));
    }

    @Transactional(readOnly = true)
    public LendingDeskProfilePageResponse searchByTag(String tag, int page, int size) {
        String searchTerm = InputRules.requireSearchTag(tag);
        return toPageResponse(Paging.fetch(page, size,
                pageable -> profileRepository.findDistinctByTag(searchTerm, pageable)));
    }

    private LendingDeskProfile loadProfileOrThrow(Long id) {
        InputRules.requirePositiveId(id, "id");
        return profileRepository.findById(id)
                .orElseThrow(() -> new LendingDeskProfileNotFoundException(id));
    }

    private void ensureEmailAvailable(String normalizedEmail, Long currentProfileId) {
        profileRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(existing -> !existing.getId().equals(currentProfileId))
                .ifPresent(existing -> {
                    throw new DuplicateLendingDeskProfileEmailException(normalizedEmail);
                });
    }

    /**
     * Flushes immediately so a concurrent insert that wins the race on the database unique
     * constraint surfaces here and is translated to {@link DuplicateLendingDeskProfileEmailException}.
     */
    private LendingDeskProfile persistProfile(LendingDeskProfile profile) {
        try {
            return profileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            if (isEmailUniqueViolation(ex)) {
                throw new DuplicateLendingDeskProfileEmailException(profile.getEmail(), ex);
            }
            throw ex;
        }
    }

    private static boolean isEmailUniqueViolation(DataIntegrityViolationException ex) {
        for (Throwable t = ex; t != null; t = t.getCause()) {
            if (t instanceof org.hibernate.exception.ConstraintViolationException cve
                    && cve.getConstraintName() != null
                    && cve.getConstraintName().toLowerCase(Locale.ROOT).contains(EMAIL_UNIQUE_CONSTRAINT)) {
                return true;
            }
            String message = t.getMessage();
            if (message != null && message.toLowerCase(Locale.ROOT).contains(EMAIL_UNIQUE_CONSTRAINT)) {
                return true;
            }
        }
        return false;
    }

    private static void requireBody(Object request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
    }

    private LendingDeskProfilePageResponse toPageResponse(Page<LendingDeskProfile> page) {
        return new LendingDeskProfilePageResponse(
                page.getContent().stream().map(this::toResponse).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst() || page.getTotalElements() == 0,
                page.isLast() || page.getTotalElements() == 0
        );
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
