package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import java.util.Comparator;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
        LendingDeskProfile owner = loadOwnerOrThrow(request.ownerId());

        EquipmentItem item = new EquipmentItem();
        item.setAssetName(InputRules.requireCleanText(request.assetName(), "assetName"));
        item.setDescription(InputRules.requireCleanText(request.description(), "description"));
        item.setCategories(InputRules.normalizeCategories(request.categories()));
        item.setOwner(owner);

        return toResponse(itemRepository.save(item));
    }

    @Transactional(readOnly = true)
    public List<EquipmentItemResponse> findAll() {
        return itemRepository.findAll().stream()
                .map(this::toResponse)
                .sorted(Comparator.comparing(EquipmentItemResponse::id))
                .toList();
    }

    @Transactional(readOnly = true)
    public EquipmentItemResponse findById(Long id) {
        return toResponse(loadItemOrThrow(id));
    }

    public EquipmentItemResponse replace(Long id, EquipmentItemReplaceRequest request) {
        EquipmentItem item = loadItemOrThrow(id);
        LendingDeskProfile owner = loadOwnerOrThrow(request.ownerId());

        item.setAssetName(InputRules.requireCleanText(request.assetName(), "assetName"));
        item.setDescription(InputRules.requireCleanText(request.description(), "description"));
        item.setCategories(InputRules.normalizeCategories(request.categories()));
        item.setOwner(owner);

        return toResponse(itemRepository.save(item));
    }

    public EquipmentItemResponse patch(Long id, EquipmentItemPatchRequest request) {
        EquipmentItem item = loadItemOrThrow(id);

        if (request.assetName() != null) {
            item.setAssetName(InputRules.requireCleanText(request.assetName(), "assetName"));
        }
        if (request.description() != null) {
            item.setDescription(InputRules.requireCleanText(request.description(), "description"));
        }
        if (request.categories() != null) {
            item.setCategories(InputRules.normalizeCategories(request.categories()));
        }
        if (request.ownerId() != null) {
            item.setOwner(loadOwnerOrThrow(request.ownerId()));
        }

        return toResponse(itemRepository.save(item));
    }

    @Transactional(readOnly = true)
    public List<EquipmentItemResponse> searchByTag(String tag) {
        String searchTerm = InputRules.requireSearchTag(tag);
        return itemRepository.findDistinctByTag(searchTerm).stream()
                .map(this::toResponse)
                .sorted(Comparator.comparing(EquipmentItemResponse::id))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EquipmentItemResponse> findByOwnerId(Long ownerId) {
        if (!profileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Lending desk profile " + ownerId + " not found");
        }
        return itemRepository.findByOwner_Id(ownerId).stream()
                .map(this::toResponse)
                .sorted(Comparator.comparing(EquipmentItemResponse::id))
                .toList();
    }

    private EquipmentItem loadItemOrThrow(Long id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Equipment item " + id + " not found"));
    }

    private LendingDeskProfile loadOwnerOrThrow(Long ownerId) {
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Lending desk profile " + ownerId + " not found"));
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
