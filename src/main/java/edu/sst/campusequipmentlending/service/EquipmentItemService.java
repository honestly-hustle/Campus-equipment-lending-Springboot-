package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPageResponse;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.exception.EquipmentItemNotFoundException;
import edu.sst.campusequipmentlending.exception.InvalidRequestException;
import edu.sst.campusequipmentlending.exception.LendingDeskProfileNotFoundException;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Every public method runs in a transaction, so any exception rolls back all changes and failed
 * requests leave stored data unchanged.
 */
@Service
@Transactional
public class EquipmentItemService {

    private final EquipmentItemRepository itemRepository;
    private final LendingDeskProfileRepository profileRepository;

    public EquipmentItemService(EquipmentItemRepository itemRepository,
                                LendingDeskProfileRepository profileRepository) {
        this.itemRepository = itemRepository;
        this.profileRepository = profileRepository;
    }

    public EquipmentItemResponse create(EquipmentItemCreateRequest request) {
        requireBody(request);
        String assetName = InputRules.requireName(request.assetName(), "assetName");
        String description = InputRules.requireSummary(request.description(), "description");
        Set<String> categories = InputRules.normalizeCategories(request.categories());
        LendingDeskProfile owner = loadOwnerOrThrow(request.ownerId());

        EquipmentItem item = new EquipmentItem();
        item.setAssetName(assetName);
        item.setDescription(description);
        item.setCategories(categories);
        item.setOwner(owner);
        return toResponse(itemRepository.save(item));
    }

    @Transactional(readOnly = true)
    public EquipmentItemPageResponse findAll(int page, int size) {
        return toPageResponse(Paging.fetch(page, size, itemRepository::findAll));
    }

    @Transactional(readOnly = true)
    public EquipmentItemResponse findById(Long id) {
        return toResponse(loadItemOrThrow(id));
    }

    public EquipmentItemResponse replace(Long id, EquipmentItemReplaceRequest request) {
        InputRules.requirePositiveId(id, "id");
        requireBody(request);
        String assetName = InputRules.requireName(request.assetName(), "assetName");
        String description = InputRules.requireSummary(request.description(), "description");
        Set<String> categories = InputRules.normalizeCategories(request.categories());

        EquipmentItem item = loadItemOrThrow(id);
        LendingDeskProfile owner = loadOwnerOrThrow(request.ownerId());

        item.setAssetName(assetName);
        item.setDescription(description);
        item.setCategories(categories);
        item.setOwner(owner);
        return toResponse(itemRepository.save(item));
    }

    public EquipmentItemResponse patch(Long id, EquipmentItemPatchRequest request) {
        InputRules.requirePositiveId(id, "id");
        requireBody(request);
        if (!request.explicitNullFields().isEmpty()) {
            String field = request.explicitNullFields().iterator().next();
            throw new InvalidRequestException(field, "must not be null");
        }
        // Validate every supplied value before touching the entity.
        String assetName = request.assetName() == null ? null
                : InputRules.requireName(request.assetName(), "assetName");
        String description = request.description() == null ? null
                : InputRules.requireSummary(request.description(), "description");
        Set<String> categories = request.categories() == null ? null
                : InputRules.normalizeCategories(request.categories());

        EquipmentItem item = loadItemOrThrow(id);
        LendingDeskProfile owner = request.ownerId() == null ? null : loadOwnerOrThrow(request.ownerId());

        if (assetName != null) {
            item.setAssetName(assetName);
        }
        if (description != null) {
            item.setDescription(description);
        }
        if (categories != null) {
            item.setCategories(categories);
        }
        if (owner != null) {
            item.setOwner(owner);
        }
        return toResponse(itemRepository.save(item));
    }

    @Transactional(readOnly = true)
    public EquipmentItemPageResponse searchByTag(String tag, int page, int size) {
        String searchTerm = InputRules.requireSearchTag(tag);
        return toPageResponse(Paging.fetch(page, size,
                pageable -> itemRepository.findDistinctByTag(searchTerm, pageable)));
    }

    /**
     * Listings for an existing owner. A well-formed owner ID that does not exist is a 404
     * ({@link LendingDeskProfileNotFoundException}), never an empty 200 page.
     */
    @Transactional(readOnly = true)
    public EquipmentItemPageResponse findByOwnerId(Long ownerId, int page, int size) {
        InputRules.requirePositiveId(ownerId, "ownerId");
        if (!profileRepository.existsById(ownerId)) {
            throw new LendingDeskProfileNotFoundException(ownerId);
        }
        return toPageResponse(Paging.fetch(page, size,
                pageable -> itemRepository.findByOwner_Id(ownerId, pageable)));
    }

    private EquipmentItem loadItemOrThrow(Long id) {
        InputRules.requirePositiveId(id, "id");
        return itemRepository.findById(id)
                .orElseThrow(() -> new EquipmentItemNotFoundException(id));
    }

    private LendingDeskProfile loadOwnerOrThrow(Long ownerId) {
        InputRules.requirePositiveId(ownerId, "ownerId");
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> new LendingDeskProfileNotFoundException(ownerId));
    }

    private static void requireBody(Object request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
    }

    private EquipmentItemPageResponse toPageResponse(Page<EquipmentItem> page) {
        return new EquipmentItemPageResponse(
                page.getContent().stream().map(this::toResponse).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst() || page.getTotalElements() == 0,
                page.isLast() || page.getTotalElements() == 0
        );
    }

    private EquipmentItemResponse toResponse(EquipmentItem item) {
        return new EquipmentItemResponse(
                item.getId(),
                item.getAssetName(),
                item.getDescription(),
                InputRules.sortCategories(item.getCategories()),
                item.getOwner().getId()
        );
    }
}
