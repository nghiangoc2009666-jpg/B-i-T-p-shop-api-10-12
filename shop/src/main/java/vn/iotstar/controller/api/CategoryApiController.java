package vn.iotstar.controller.api;

import java.util.NoSuchElementException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import lombok.RequiredArgsConstructor;
import vn.iotstar.entity.Category;
import vn.iotstar.model.PageResult;
import vn.iotstar.model.Response;
import vn.iotstar.service.CategoryService;
import vn.iotstar.service.StorageService;

@RestController
@RequestMapping("/api/category")
@RequiredArgsConstructor
public class CategoryApiController {
    private final CategoryService categoryService;
    private final StorageService storage;

    @GetMapping
    public ResponseEntity<Response> getAll() {
        return ResponseEntity.ok(new Response(true, "Thành công", categoryService.findAll()));
    }

    /** Tìm kiếm + phân trang: /api/category/search?keyword=&page=0&size=5 */
    @GetMapping("/search")
    public ResponseEntity<Response> search(@RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "5") int size) {
        return ResponseEntity.ok(new Response(true, "Thành công",
                PageResult.of(categoryService.search(keyword, page, size))));
    }

    @PostMapping("/getCategory")
    public ResponseEntity<Response> getCategory(@RequestParam("id") Long id) {
        Category c = categoryService.findById(id).orElseThrow(() -> new NoSuchElementException("Không tìm thấy Category"));
        return ResponseEntity.ok(new Response(true, "Thành công", c));
    }

    @PostMapping("/addCategory")
    public ResponseEntity<Response> addCategory(@RequestParam("categoryName") String categoryName,
            @RequestParam(value = "icon", required = false) MultipartFile icon) {
        String file = storage.store(icon);
        try {
            Category c = categoryService.create(categoryName, file);
            return ResponseEntity.ok(new Response(true, "Thêm thành công", c));
        } catch (RuntimeException e) {
            storage.deleteQuietly(file);
            throw e;
        }
    }

    @PutMapping("/updateCategory")
    public ResponseEntity<Response> updateCategory(@RequestParam("categoryId") Long categoryId,
            @RequestParam("categoryName") String categoryName,
            @RequestParam(value = "icon", required = false) MultipartFile icon) {
        String file = storage.store(icon);
        try {
            Category c = categoryService.update(categoryId, categoryName, file);
            return ResponseEntity.ok(new Response(true, "Cập nhật thành công", c));
        } catch (RuntimeException e) {
            storage.deleteQuietly(file);
            throw e;
        }
    }

    @DeleteMapping("/deleteCategory")
    public ResponseEntity<Response> deleteCategory(@RequestParam("categoryId") Long categoryId) {
        Category c = categoryService.delete(categoryId);
        return ResponseEntity.ok(new Response(true, "Xóa thành công", c));
    }
}
