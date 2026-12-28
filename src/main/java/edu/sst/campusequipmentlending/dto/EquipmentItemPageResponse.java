package edu.sst.campusequipmentlending.dto;

import java.util.List;

/** One page of equipment item listings, sorted by generated ID ascending. */
public record EquipmentItemPageResponse(
        List<EquipmentItemResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}
