package edu.sst.campusequipmentlending;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPageResponse;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.service.EquipmentItemService;
import edu.sst.campusequipmentlending.service.LendingDeskProfileService;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Verifies that persisted profiles and listings survive a full Spring Boot context restart
 * when backed by a disk-persisted relational database.
 */
class PersistenceRestartTests {

    @TempDir
    Path tempDir;

    @Test
    void recordsSurviveApplicationRestart() {
        String jdbcUrl = "jdbc:h2:file:" + tempDir.resolve("restart-check").toAbsolutePath()
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;AUTO_SERVER=FALSE";
        String[] args = {
                "--spring.main.web-application-type=none",
                "--spring.datasource.url=" + jdbcUrl,
                "--spring.datasource.username=sa",
                "--spring.datasource.password=",
                "--spring.jpa.hibernate.ddl-auto=update"
        };

        Long profileId;
        Long itemId;

        try (ConfigurableApplicationContext firstRun =
                new SpringApplicationBuilder(CampusEquipmentLendingApplication.class).run(args)) {
            LendingDeskProfileService profiles = firstRun.getBean(LendingDeskProfileService.class);
            EquipmentItemService items = firstRun.getBean(EquipmentItemService.class);

            LendingDeskProfileResponse createdProfile = profiles.create(new LendingDeskProfileCreateRequest(
                    "Media Lab Lending Desk",
                    "media-desk@example.test",
                    "Camera and audio equipment",
                    List.of("media")
            ));
            profileId = createdProfile.id();

            EquipmentItemResponse createdItem = items.create(new EquipmentItemCreateRequest(
                    "Camera CAM-014",
                    "Mirrorless camera kit with battery and bag",
                    List.of("camera"),
                    profileId
            ));
            itemId = createdItem.id();
        }

        try (ConfigurableApplicationContext secondRun =
                new SpringApplicationBuilder(CampusEquipmentLendingApplication.class).run(args)) {
            LendingDeskProfileService profiles = secondRun.getBean(LendingDeskProfileService.class);
            EquipmentItemService items = secondRun.getBean(EquipmentItemService.class);

            LendingDeskProfileResponse reloadedProfile = profiles.findById(profileId);
            assertEquals("Media Lab Lending Desk", reloadedProfile.deskName());
            assertEquals("media-desk@example.test", reloadedProfile.email());
            assertEquals(List.of("media"), reloadedProfile.categories());

            EquipmentItemPageResponse ownerPage = items.findByOwnerId(profileId, 0, 10);
            assertEquals(1, ownerPage.totalElements());
            List<EquipmentItemResponse> ownerItems = ownerPage.content();
            assertEquals(1, ownerItems.size());
            assertEquals(itemId, ownerItems.getFirst().id());
            assertEquals("Camera CAM-014", ownerItems.getFirst().assetName());
            assertEquals(List.of("camera"), ownerItems.getFirst().categories());
        }
    }
}
