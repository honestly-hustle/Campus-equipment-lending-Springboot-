package edu.sst.campusequipmentlending.dto;

import java.util.List;

public record LendingDeskProfileResponse(
        Long id,
        String deskName,
        String email,
        String equipmentSummary,
        List<String> categories
) {
}
