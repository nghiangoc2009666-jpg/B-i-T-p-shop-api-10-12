package vn.iotstar.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import vn.iotstar.entity.Product;
import vn.iotstar.model.ProductInput;
import vn.iotstar.repository.CategoryRepository;
import vn.iotstar.repository.ProductRepository;

@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductRepository repo;
    private final CategoryRepository categoryRepo;

    public List<Product> findAll() {
        return repo.findAll(Sort.by("productId"));
    }

    /** Giá từ thấp đến cao (trang home). */
    public List<Product> findAllByPriceAsc() {
        return repo.findAllByOrderByUnitPriceAsc();
    }

    public List<Product> findByCategory(Long categoryId) {
        return repo.findByCategoryCategoryIdOrderByUnitPriceAsc(categoryId);
    }

    public Optional<Product> findById(Long id) {
        return repo.findById(id);
    }

    public Page<Product> search(String keyword, int page, int size) {
        return repo.findByProductNameContainingIgnoreCase(keyword == null ? "" : keyword.trim(),
                Paging.of(page, size, Sort.by("productId")));
    }

    @Transactional
    public Product create(ProductInput in) {
        Product p = new Product();
        apply(p, in);
        if (p.getProductName() == null || p.getProductName().isBlank()) {
            throw new IllegalArgumentException("Tên sản phẩm không được để trống");
        }
        if (repo.findByProductNameIgnoreCase(p.getProductName()).isPresent()) {
            throw new IllegalArgumentException("Sản phẩm này đã tồn tại trong hệ thống");
        }
        p.setCreateDate(LocalDateTime.now());
        return repo.save(p);
    }

    @Transactional
    public Product update(Long id, ProductInput in) {
        Product p = repo.findById(id).orElseThrow(() -> new NoSuchElementException("Không tìm thấy sản phẩm"));
        apply(p, in);
        if (p.getProductName() == null || p.getProductName().isBlank()) {
            throw new IllegalArgumentException("Tên sản phẩm không được để trống");
        }
        repo.findByProductNameIgnoreCase(p.getProductName()).ifPresent(other -> {
            if (!other.getProductId().equals(id)) {
                throw new IllegalArgumentException("Tên sản phẩm đã tồn tại trong hệ thống");
            }
        });
        return repo.save(p);
    }

    @Transactional
    public Product delete(Long id) {
        Product p = repo.findById(id).orElseThrow(() -> new NoSuchElementException("Không tìm thấy sản phẩm"));
        repo.delete(p);
        return p;
    }

    /** Chỉ ghi đè những trường khác null. */
    private void apply(Product p, ProductInput in) {
        if (in.getProductName() != null) {
            p.setProductName(in.getProductName().trim());
        }
        if (in.getQuantity() != null) {
            if (in.getQuantity() < 0) {
                throw new IllegalArgumentException("Số lượng không được âm");
            }
            p.setQuantity(in.getQuantity());
        }
        if (in.getUnitPrice() != null) {
            if (in.getUnitPrice() < 0) {
                throw new IllegalArgumentException("Giá không được âm");
            }
            p.setUnitPrice(in.getUnitPrice());
        }
        if (in.getDiscount() != null) {
            p.setDiscount(in.getDiscount());
        }
        if (in.getStatus() != null) {
            p.setStatus(in.getStatus());
        }
        if (in.getDescription() != null) {
            p.setDescription(in.getDescription());
        }
        if (in.getImages() != null && !in.getImages().isBlank()) {
            p.setImages(in.getImages());
        }
        if (in.getCategoryId() != null) {
            p.setCategory(categoryRepo.findById(in.getCategoryId())
                    .orElseThrow(() -> new NoSuchElementException("Không tìm thấy Category")));
        }
    }
}
