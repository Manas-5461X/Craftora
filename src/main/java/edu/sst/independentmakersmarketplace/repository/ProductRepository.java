package edu.sst.independentmakersmarketplace.repository;

import edu.sst.independentmakersmarketplace.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @Query(
        value = "SELECT DISTINCT p FROM Product p JOIN p.tags t WHERE LOWER(t) = LOWER(:tag)",
        countQuery = "SELECT COUNT(DISTINCT p.id) FROM Product p JOIN p.tags t WHERE LOWER(t) = LOWER(:tag)"
    )
    Page<Product> findDistinctByTag(@Param("tag") String tag, Pageable pageable);

    Page<Product> findByOwner_Id(Long ownerId, Pageable pageable);
}
