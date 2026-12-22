package edu.sst.campusequipmentlending.dto;

import java.util.List;

public record EquipmentItemResponse(
        Long id,
        String assetName,
        String description,
        List<String> categories,
        Long ownerId
) {
}
