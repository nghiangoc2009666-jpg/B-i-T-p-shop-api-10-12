package vn.iotstar.config;

import java.time.LocalDateTime;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import vn.iotstar.entity.Category;
import vn.iotstar.entity.Product;
import vn.iotstar.repository.CategoryRepository;
import vn.iotstar.repository.ProductRepository;

/** Dữ liệu mẫu để demo (không chạy khi test). */
@Component
@Profile("!test")
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {
    private final CategoryRepository categoryRepo;
    private final ProductRepository productRepo;

    @Override
    public void run(String... args) {
        if (categoryRepo.count() > 0) {
            return;
        }
        Category laptop = cat("Laptop");
        Category phone = cat("Điện thoại");
        Category appliance = cat("Đồ gia dụng");
        prod("Laptop IBM W540", 15000000, 10, laptop);
        prod("Laptop Asus 334", 12000000, 20, laptop);
        prod("Iphone 6s", 6000000, 10, phone);
        prod("Samsung S8", 7500000, 10, phone);
        prod("Máy giặt LG 610", 9000000, 1, appliance);
        prod("Nồi cơm điện", 1200000, 30, appliance);
    }

    private Category cat(String name) {
        Category c = new Category();
        c.setCategoryName(name);
        return categoryRepo.save(c);
    }

    private void prod(String name, double price, int qty, Category c) {
        Product p = new Product();
        p.setProductName(name);
        p.setUnitPrice(price);
        p.setQuantity(qty);
        p.setDescription(name);
        p.setCategory(c);
        p.setCreateDate(LocalDateTime.now());
        productRepo.save(p);
    }
}
