package vn.iotstar;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import vn.iotstar.entity.Category;
import vn.iotstar.entity.Product;
import vn.iotstar.repository.CategoryRepository;
import vn.iotstar.repository.ProductRepository;

// RANDOM_PORT: Spring GraphQL trả kết quả bất đồng bộ nên test qua HTTP thật cho đơn giản
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class GraphQlApiTests {

    @Autowired TestRestTemplate http;
    @Autowired ObjectMapper om;
    @Autowired ProductRepository productRepo;
    @Autowired CategoryRepository categoryRepo;

    @BeforeEach
    void clean() {
        productRepo.deleteAll();
        categoryRepo.deleteAll();
    }

    private JsonNode gql(String query) throws Exception {
        return gql(query, Map.of());
    }

    private JsonNode gql(String query, Map<String, Object> variables) throws Exception {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.setAccept(List.of(MediaType.APPLICATION_JSON));
        String body = http.postForObject("/graphql",
                new HttpEntity<>(Map.of("query", query, "variables", variables), h), String.class);
        return om.readTree(body);
    }

    private List<String> texts(JsonNode array, String field) {
        return StreamSupport.stream(array.spliterator(), false).map(n -> n.get(field).asText()).toList();
    }

    private Category cat(String name) {
        Category c = new Category();
        c.setCategoryName(name);
        return categoryRepo.save(c);
    }

    private Product prod(String name, double price, Category c) {
        Product p = new Product();
        p.setProductName(name);
        p.setUnitPrice(price);
        p.setQuantity(3);
        p.setCategory(c);
        p.setCreateDate(LocalDateTime.now());
        return productRepo.save(p);
    }

    @Test
    void products_sorted_by_price_ascending() throws Exception {
        Category c = cat("Laptop");
        prod("C", 30, c);
        prod("A", 10, c);
        prod("B", 20, c);

        JsonNode r = gql("{ products { productName unitPrice } }");
        assertThat(r.has("errors")).as(r.toString()).isFalse();
        assertThat(texts(r.at("/data/products"), "productName")).containsExactly("A", "B", "C");
    }

    @Test
    void products_by_category() throws Exception {
        Category laptop = cat("Laptop");
        Category phone = cat("Phone");
        prod("L1", 20, laptop);
        prod("L2", 10, laptop);
        prod("P1", 5, phone);

        JsonNode r = gql("query($id: ID!) { productsByCategory(categoryId: $id) { productName } }",
                Map.of("id", String.valueOf(laptop.getCategoryId())));
        assertThat(r.has("errors")).as(r.toString()).isFalse();
        assertThat(texts(r.at("/data/productsByCategory"), "productName")).containsExactly("L2", "L1");
    }

    @Test
    void nested_category_and_reverse_products() throws Exception {
        Category c = cat("Laptop");
        prod("L1", 1, c);

        JsonNode r = gql("{ products { productName category { categoryName } } }");
        assertThat(r.at("/data/products/0/category/categoryName").asText()).isEqualTo("Laptop");

        JsonNode r2 = gql("{ categories { categoryName products { productName } } }");
        assertThat(r2.has("errors")).as(r2.toString()).isFalse();
        assertThat(r2.at("/data/categories/0/products/0/productName").asText()).isEqualTo("L1");
    }

    @Test
    void products_page_search_and_paging() throws Exception {
        Category c = cat("Laptop");
        for (int i = 1; i <= 5; i++) {
            prod("Laptop " + i, i, c);
        }
        prod("Chuột", 1, c);

        JsonNode r = gql("{ productsPage(keyword: \"laptop\", page: 0, size: 2) { totalPages totalElements number content { productName } } }");
        assertThat(r.has("errors")).as(r.toString()).isFalse();
        assertThat(r.at("/data/productsPage/content")).hasSize(2);
        assertThat(r.at("/data/productsPage/totalElements").asInt()).isEqualTo(5);
        assertThat(r.at("/data/productsPage/totalPages").asInt()).isEqualTo(3);

        // dùng giá trị mặc định page=0,size=5
        JsonNode r2 = gql("{ productsPage { content { productName } } }");
        assertThat(r2.at("/data/productsPage/content")).hasSize(5);
    }

    @Test
    void categories_page() throws Exception {
        for (int i = 1; i <= 7; i++) {
            cat("Cat " + i);
        }
        JsonNode r = gql("{ categoriesPage(keyword: \"cat\", page: 1, size: 5) { totalPages content { categoryName } } }");
        assertThat(r.at("/data/categoriesPage/content")).hasSize(2);
        assertThat(r.at("/data/categoriesPage/totalPages").asInt()).isEqualTo(2);
    }

    @Test
    void product_mutations_create_update_delete() throws Exception {
        Category c = cat("Laptop");
        String catId = String.valueOf(c.getCategoryId());

        JsonNode created = gql("""
                mutation($p: ProductInput!) {
                  createProduct(product: $p) { productId productName unitPrice category { categoryName } }
                }""",
                Map.of("p", Map.of("productName", "Laptop 6", "unitPrice", 100.5, "quantity", 2, "categoryId", catId)));
        assertThat(created.has("errors")).as(created.toString()).isFalse();
        String id = created.at("/data/createProduct/productId").asText();
        assertThat(created.at("/data/createProduct/category/categoryName").asText()).isEqualTo("Laptop");
        assertThat(productRepo.count()).isEqualTo(1);

        JsonNode updated = gql("""
                mutation($id: ID!, $p: ProductInput!) {
                  updateProduct(id: $id, product: $p) { productName unitPrice quantity }
                }""",
                Map.of("id", id, "p", Map.of("unitPrice", 200.0)));
        assertThat(updated.has("errors")).as(updated.toString()).isFalse();
        assertThat(updated.at("/data/updateProduct/unitPrice").asDouble()).isEqualTo(200.0);
        assertThat(updated.at("/data/updateProduct/productName").asText()).isEqualTo("Laptop 6"); // giữ nguyên
        assertThat(updated.at("/data/updateProduct/quantity").asInt()).isEqualTo(2);

        JsonNode one = gql("query($id: ID!) { productById(id: $id) { productName } }", Map.of("id", id));
        assertThat(one.at("/data/productById/productName").asText()).isEqualTo("Laptop 6");

        JsonNode deleted = gql("mutation($id: ID!) { deleteProduct(id: $id) }", Map.of("id", id));
        assertThat(deleted.at("/data/deleteProduct").asBoolean()).isTrue();
        assertThat(productRepo.count()).isZero();
    }

    @Test
    void category_mutations_and_business_errors() throws Exception {
        JsonNode created = gql("mutation { createCategory(category: {categoryName: \"Phone\"}) { categoryId categoryName } }");
        assertThat(created.has("errors")).as(created.toString()).isFalse();
        String id = created.at("/data/createCategory/categoryId").asText();

        // trùng tên -> lỗi có message rõ ràng
        JsonNode dup = gql("mutation { createCategory(category: {categoryName: \"phone\"}) { categoryId } }");
        assertThat(dup.at("/errors/0/message").asText()).contains("đã tồn tại");

        JsonNode upd = gql("mutation($id: ID!) { updateCategory(id: $id, category: {categoryName: \"Phone 2\"}) { categoryName } }",
                Map.of("id", id));
        assertThat(upd.at("/data/updateCategory/categoryName").asText()).isEqualTo("Phone 2");

        // category còn sản phẩm -> không cho xóa
        prod("P1", 1, categoryRepo.findById(Long.valueOf(id)).orElseThrow());
        JsonNode blocked = gql("mutation($id: ID!) { deleteCategory(id: $id) }", Map.of("id", id));
        assertThat(blocked.at("/errors/0/message").asText()).contains("còn sản phẩm");

        productRepo.deleteAll();
        JsonNode ok = gql("mutation($id: ID!) { deleteCategory(id: $id) }", Map.of("id", id));
        assertThat(ok.at("/data/deleteCategory").asBoolean()).isTrue();
    }

    @Test
    void schema_rejects_unknown_field() throws Exception {
        JsonNode r = gql("{ products { khongTonTai } }");
        assertThat(r.has("errors")).isTrue();
    }
}
