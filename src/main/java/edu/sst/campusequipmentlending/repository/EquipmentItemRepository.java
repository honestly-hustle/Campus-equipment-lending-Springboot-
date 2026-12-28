package edu.sst.campusequipmentlending.repository;

import edu.sst.campusequipmentlending.entity.EquipmentItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Paged queries use the inherited {@code findAll(Pageable)}; the service always supplies a
 * {@link Pageable} sorted by generated ID ascending.
 */
public interface EquipmentItemRepository extends JpaRepository<EquipmentItem, Long> {

    /**
     * Listings having a category equal to {@code tag} (case-insensitive), filtered in the database
     * before pagination, with a distinct count query for accurate totals.
     */
    @Query(
            value = "SELECT DISTINCT e FROM EquipmentItem e JOIN e.categories c WHERE LOWER(c) = LOWER(:tag)",
            countQuery = "SELECT COUNT(DISTINCT e.id) FROM EquipmentItem e JOIN e.categories c "
                    + "WHERE LOWER(c) = LOWER(:tag)"
    )
    Page<EquipmentItem> findDistinctByTag(@Param("tag") String tag, Pageable pageable);

    Page<EquipmentItem> findByOwner_Id(Long ownerId, Pageable pageable);
}
