package edu.sst.independentmakersmarketplace.repository;

import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SellerProfileRepository extends JpaRepository<SellerProfile, Long> {

    Optional<SellerProfile> findByEmailIgnoreCase(String email);

    @Query(
        value = "SELECT DISTINCT s FROM SellerProfile s JOIN s.categories c WHERE LOWER(c) = LOWER(:tag)",
        countQuery = "SELECT COUNT(DISTINCT s.id) FROM SellerProfile s JOIN s.categories c WHERE LOWER(c) = LOWER(:tag)"
    )
    Page<SellerProfile> findDistinctByTag(@Param("tag") String tag, Pageable pageable);
}
