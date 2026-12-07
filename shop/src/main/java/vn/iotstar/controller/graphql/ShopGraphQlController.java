package vn.iotstar.controller.graphql;

import java.util.List;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

import lombok.RequiredArgsConstructor;
import vn.iotstar.entity.Category;
import vn.iotstar.entity.Product;
import vn.iotstar.model.CategoryInput;
import vn.iotstar.model.PageResult;
import vn.iotstar.model.ProductInput;
import vn.iotstar.service.CategoryService;
import vn.iotstar.service.ProductService;

@Controller
@RequiredArgsConstructor
public class ShopGraphQlController {
    private final ProductService productService;
    private final CategoryService categoryService;
    private final vn.iotstar.repository.ProductRepository productRepository;

    // ---------- Query ----------
    /** Tất cả sản phẩm, giá thấp -> cao. */
    @QueryMapping
    public List<Product> products() {
        return productService.findAllByPriceAsc();
    }

    @QueryMapping
    public List<Product> productsByCategory(@Argument Long categoryId) {
        return productService.findByCategory(categoryId);
    }

    @QueryMapping
    public PageResult<Product> productsPage(@Argument String keyword, @Argument int page, @Argument int size) {
        return PageResult.of(productService.search(keyword, page, size));
    }

    @QueryMapping
    public Product productById(@Argument Long id) {
        return productService.findById(id).orElse(null);
    }

    @QueryMapping
    public List<Category> categories() {
        return categoryService.findAll();
    }

    @QueryMapping
    public PageResult<Category> categoriesPage(@Argument String keyword, @Argument int page, @Argument int size) {
        return PageResult.of(categoryService.search(keyword, page, size));
    }

    @QueryMapping
    public Category categoryById(@Argument Long id) {
        return categoryService.findById(id).orElse(null);
    }

    // Category.products (lazy) -> tự truy vấn, không phụ thuộc session
    @SchemaMapping(typeName = "Category", field = "products")
    public List<Product> categoryProducts(Category category) {
        return productRepository.findByCategoryCategoryIdOrderByUnitPriceAsc(category.getCategoryId());
    }

    // ---------- Mutation ----------
    @MutationMapping
    public Product createProduct(@Argument ProductInput product) {
        return productService.create(product);
    }

    @MutationMapping
    public Product updateProduct(@Argument Long id, @Argument ProductInput product) {
        return productService.update(id, product);
    }

    @MutationMapping
    public boolean deleteProduct(@Argument Long id) {
        productService.delete(id);
        return true;
    }

    @MutationMapping
    public Category createCategory(@Argument CategoryInput category) {
        return categoryService.create(category.getCategoryName(), category.getIcon());
    }

    @MutationMapping
    public Category updateCategory(@Argument Long id, @Argument CategoryInput category) {
        return categoryService.update(id, category.getCategoryName(), category.getIcon());
    }

    @MutationMapping
    public boolean deleteCategory(@Argument Long id) {
        categoryService.delete(id);
        return true;
    }
}
