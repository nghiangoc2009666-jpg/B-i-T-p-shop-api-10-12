package vn.iotstar.service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import vn.iotstar.entity.Category;
import vn.iotstar.repository.CategoryRepository;
import vn.iotstar.repository.ProductRepository;

@Service
@RequiredArgsConstructor
public class CategoryService {
    private final CategoryRepository repo;
    private final ProductRepository productRepo;

    public List<Category> findAll() {
        return repo.findAll(Sort.by("categoryId"));
    }

    public Optional<Category> findById(Long id) {
        return repo.findById(id);
    }

    public Page<Category> search(String keyword, int page, int size) {
        return repo.findByCategoryNameContainingIgnoreCase(keyword == null ? "" : keyword.trim(),
                Paging.of(page, size, Sort.by("categoryId")));
    }

    @Transactional
    public Category create(String name, String icon) {
        String n = requireName(name);
        if (repo.findByCategoryNameIgnoreCase(n).isPresent()) {
            throw new IllegalArgumentException("Category đã tồn tại trong hệ thống");
        }
        Category c = new Category();
        c.setCategoryName(n);
        c.setIcon(blankToNull(icon));
        return repo.save(c);
    }

    /** icon null/rỗng = giữ icon cũ. */
    @Transactional
    public Category update(Long id, String name, String icon) {
        Category c = repo.findById(id).orElseThrow(() -> new NoSuchElementException("Không tìm thấy Category"));
        String n = requireName(name);
        repo.findByCategoryNameIgnoreCase(n).ifPresent(other -> {
            if (!other.getCategoryId().equals(id)) {
                throw new IllegalArgumentException("Tên Category đã tồn tại trong hệ thống");
            }
        });
        c.setCategoryName(n);
        if (blankToNull(icon) != null) {
            c.setIcon(icon);
        }
        return repo.save(c);
    }

    @Transactional
    public Category delete(Long id) {
        Category c = repo.findById(id).orElseThrow(() -> new NoSuchElementException("Không tìm thấy Category"));
        if (productRepo.countByCategoryCategoryId(id) > 0) {
            throw new IllegalArgumentException("Category còn sản phẩm, hãy xóa/chuyển sản phẩm trước");
        }
        repo.delete(c);
        return c;
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Tên Category không được để trống");
        }
        return name.trim();
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
