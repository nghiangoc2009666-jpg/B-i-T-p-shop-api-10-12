package vn.iotstar.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import vn.iotstar.entity.Product;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findByProductNameIgnoreCase(String name);

    Page<Product> findByProductNameContainingIgnoreCase(String name, Pageable pageable);

    List<Product> findAllByOrderByUnitPriceAsc();

    List<Product> findByCategoryCategoryIdOrderByUnitPriceAsc(Long categoryId);

    long countByCategoryCategoryId(Long categoryId);
}
