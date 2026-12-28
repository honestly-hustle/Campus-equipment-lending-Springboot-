package edu.sst.campusequipmentlending.repository;

import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Paged queries use the inherited {@code findAll(Pageable)}; the service always supplies a
 * {@link Pageable} sorted by generated ID ascending.
 */
public interface LendingDeskProfileRepository extends JpaRepository<LendingDeskProfile, Long> {

    Optional<LendingDeskProfile> findByEmailIgnoreCase(String email);

    /**
     * Profiles having a category equal to {@code tag} (case-insensitive). The filter runs in the
     * database before LIMIT/OFFSET, and the explicit count query counts distinct profiles so
     * totals stay accurate even if the join produces several rows per profile.
     */
    @Query(
            value = "SELECT DISTINCT p FROM LendingDeskProfile p JOIN p.categories c WHERE LOWER(c) = LOWER(:tag)",
            countQuery = "SELECT COUNT(DISTINCT p.id) FROM LendingDeskProfile p JOIN p.categories c "
                    + "WHERE LOWER(c) = LOWER(:tag)"
    )
    Page<LendingDeskProfile> findDistinctByTag(@Param("tag") String tag, Pageable pageable);
}
