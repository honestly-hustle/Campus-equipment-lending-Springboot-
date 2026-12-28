package edu.sst.campusequipmentlending.dto;

import java.util.List;

/** One page of lending desk profiles, sorted by generated ID ascending. */
public record LendingDeskProfilePageResponse(
        List<LendingDeskProfileResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}
