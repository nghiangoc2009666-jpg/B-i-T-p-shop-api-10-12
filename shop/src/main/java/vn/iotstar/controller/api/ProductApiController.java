package vn.iotstar.controller.api;

import java.util.NoSuchElementException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import lombok.RequiredArgsConstructor;
import vn.iotstar.entity.Product;
import vn.iotstar.model.PageResult;
import vn.iotstar.model.ProductInput;
import vn.iotstar.model.Response;
import vn.iotstar.service.ProductService;
import vn.iotstar.service.StorageService;

@RestController
@RequestMapping("/api/product")
@RequiredArgsConstructor
public class ProductApiController {
    private final ProductService productService;
    private final StorageService storage;

    @GetMapping
    public ResponseEntity<Response> getAll() {
        return ResponseEntity.ok(new Response(true, "Thành công", productService.findAll()));
    }

    @GetMapping("/search")
    public ResponseEntity<Response> search(@RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "5") int size) {
        return ResponseEntity.ok(new Response(true, "Thành công",
                PageResult.of(productService.search(keyword, page, size))));
    }

    @GetMapping("/category/{categoryId}")
    public ResponseEntity<Response> byCategory(@PathVariable Long categoryId) {
        return ResponseEntity.ok(new Response(true, "Thành công", productService.findByCategory(categoryId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Response> getOne(@PathVariable Long id) {
        Product p = productService.findById(id).orElseThrow(() -> new NoSuchElementException("Không tìm thấy sản phẩm"));
        return ResponseEntity.ok(new Response(true, "Thành công", p));
    }

    @PostMapping("/addProduct")
    public ResponseEntity<Response> addProduct(@RequestParam("productName") String productName,
            @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
            @RequestParam("unitPrice") Double unitPrice,
            @RequestParam(value = "discount", defaultValue = "0") Double discount,
            @RequestParam(value = "description", defaultValue = "") String description,
            @RequestParam("categoryId") Long categoryId, @RequestParam("quantity") Integer quantity,
            @RequestParam(value = "status", defaultValue = "1") Integer status) {
        String file = storage.store(imageFile);
        try {
            ProductInput in = build(productName, unitPrice, discount, description, categoryId, quantity, status, file);
            return ResponseEntity.ok(new Response(true, "Thêm thành công", productService.create(in)));
        } catch (RuntimeException e) {
            storage.deleteQuietly(file);
            throw e;
        }
    }

    @PutMapping("/updateProduct")
    public ResponseEntity<Response> updateProduct(@RequestParam("productId") Long productId,
            @RequestParam(value = "productName", required = false) String productName,
            @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
            @RequestParam(value = "unitPrice", required = false) Double unitPrice,
            @RequestParam(value = "discount", required = false) Double discount,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "quantity", required = false) Integer quantity,
            @RequestParam(value = "status", required = false) Integer status) {
        String file = storage.store(imageFile);
        try {
            ProductInput in = build(productName, unitPrice, discount, description, categoryId, quantity, status, file);
            return ResponseEntity.ok(new Response(true, "Cập nhật thành công", productService.update(productId, in)));
        } catch (RuntimeException e) {
            storage.deleteQuietly(file);
            throw e;
        }
    }

    @DeleteMapping("/deleteProduct")
    public ResponseEntity<Response> deleteProduct(@RequestParam("productId") Long productId) {
        return ResponseEntity.ok(new Response(true, "Xóa thành công", productService.delete(productId)));
    }

    private static ProductInput build(String name, Double price, Double discount, String desc, Long categoryId,
            Integer quantity, Integer status, String image) {
        ProductInput in = new ProductInput();
        in.setProductName(name);
        in.setUnitPrice(price);
        in.setDiscount(discount);
        in.setDescription(desc);
        in.setCategoryId(categoryId);
        in.setQuantity(quantity);
        in.setStatus(status);
        in.setImages(image);
        return in;
    }
}
