package vn.iotstar;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;

import vn.iotstar.repository.CategoryRepository;
import vn.iotstar.repository.ProductRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RestApiTests {

    @Autowired MockMvc mvc;
    @Autowired ProductRepository productRepo;
    @Autowired CategoryRepository categoryRepo;

    @BeforeEach
    void clean() {
        productRepo.deleteAll();
        categoryRepo.deleteAll();
    }

    private static MockHttpServletRequestBuilder put(MockHttpServletRequestBuilder b) {
        return b.with(r -> { r.setMethod("PUT"); return r; });
    }

    private static MockMultipartFile png() {
        return new MockMultipartFile("icon", "a.png", "image/png", "fake-png".getBytes());
    }

    private long json(MvcResult r, String path) throws Exception {
        return ((Number) JsonPath.read(r.getResponse().getContentAsString(StandardCharsets.UTF_8), path)).longValue();
    }

    private long addCategory(String name) throws Exception {
        MvcResult r = mvc.perform(multipart("/api/category/addCategory").file(png()).param("categoryName", name))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andReturn();
        return json(r, "$.body.categoryId");
    }

    private long addProduct(String name, double price, long categoryId) throws Exception {
        MvcResult r = mvc.perform(multipart("/api/product/addProduct")
                        .file(new MockMultipartFile("imageFile", "p.jpg", "image/jpeg", "x".getBytes()))
                        .param("productName", name).param("unitPrice", String.valueOf(price))
                        .param("discount", "0").param("description", "mô tả")
                        .param("categoryId", String.valueOf(categoryId))
                        .param("quantity", "5").param("status", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andReturn();
        return json(r, "$.body.productId");
    }

    @Test
    void category_crud_flow() throws Exception {
        long id = addCategory("Laptop");

        // trùng tên -> 400
        mvc.perform(multipart("/api/category/addCategory").param("categoryName", "laptop"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false));

        // danh sách
        mvc.perform(get("/api/category"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body", hasSize(1)))
                .andExpect(jsonPath("$.body[0].categoryName").value("Laptop"));

        // update KHÔNG gửi icon -> giữ icon cũ
        mvc.perform(put(multipart("/api/category/updateCategory"))
                        .param("categoryId", String.valueOf(id)).param("categoryName", "Laptop Mới"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.categoryName").value("Laptop Mới"))
                .andExpect(jsonPath("$.body.icon", endsWith(".png")));

        // getCategory
        mvc.perform(post("/api/category/getCategory").param("id", String.valueOf(id)))
                .andExpect(status().isOk());
        mvc.perform(post("/api/category/getCategory").param("id", "999999"))
                .andExpect(status().isNotFound());

        // xóa
        mvc.perform(delete("/api/category/deleteCategory").param("categoryId", String.valueOf(id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true));
        mvc.perform(delete("/api/category/deleteCategory").param("categoryId", String.valueOf(id)))
                .andExpect(status().isNotFound());
    }

    @Test
    void category_search_and_paging() throws Exception {
        for (int i = 1; i <= 7; i++) {
            addCategory("Cat " + i);
        }
        addCategory("Khác");

        mvc.perform(get("/api/category/search").param("keyword", "cat").param("page", "0").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.content", hasSize(5)))
                .andExpect(jsonPath("$.body.totalElements").value(7))
                .andExpect(jsonPath("$.body.totalPages").value(2));

        mvc.perform(get("/api/category/search").param("keyword", "cat").param("page", "1").param("size", "5"))
                .andExpect(jsonPath("$.body.content", hasSize(2)));
    }

    @Test
    void product_crud_flow() throws Exception {
        long cat = addCategory("Điện thoại");
        long pid = addProduct("Iphone 6s", 6000000, cat);

        // trùng tên -> 400
        mvc.perform(multipart("/api/product/addProduct").param("productName", "IPHONE 6S")
                        .param("unitPrice", "1").param("categoryId", String.valueOf(cat)).param("quantity", "1"))
                .andExpect(status().isBadRequest());

        // lấy 1 + có kèm category
        mvc.perform(get("/api/product/" + pid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.productName").value("Iphone 6s"))
                .andExpect(jsonPath("$.body.category.categoryName").value("Điện thoại"))
                .andExpect(jsonPath("$.body.images", endsWith(".jpg")));

        // sản phẩm theo category
        mvc.perform(get("/api/product/category/" + cat))
                .andExpect(jsonPath("$.body", hasSize(1)));

        // update giá, không gửi ảnh -> giữ ảnh
        mvc.perform(put(multipart("/api/product/updateProduct"))
                        .param("productId", String.valueOf(pid)).param("unitPrice", "5500000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.unitPrice").value(5500000.0))
                .andExpect(jsonPath("$.body.productName").value("Iphone 6s"))
                .andExpect(jsonPath("$.body.images", endsWith(".jpg")));

        // không cho xóa category còn sản phẩm
        mvc.perform(delete("/api/category/deleteCategory").param("categoryId", String.valueOf(cat)))
                .andExpect(status().isBadRequest());

        // xóa sản phẩm rồi xóa category
        mvc.perform(delete("/api/product/deleteProduct").param("productId", String.valueOf(pid)))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/category/deleteCategory").param("categoryId", String.valueOf(cat)))
                .andExpect(status().isOk());
    }

    @Test
    void product_search_and_paging() throws Exception {
        long cat = addCategory("Laptop");
        for (int i = 1; i <= 6; i++) {
            addProduct("Laptop " + i, 1000 * i, cat);
        }
        addProduct("Chuột", 100, cat);

        mvc.perform(get("/api/product/search").param("keyword", "laptop").param("page", "0").param("size", "4"))
                .andExpect(jsonPath("$.body.content", hasSize(4)))
                .andExpect(jsonPath("$.body.totalElements").value(6))
                .andExpect(jsonPath("$.body.totalPages").value(2));
    }

    @Test
    void invalid_inputs_return_400() throws Exception {
        long cat = addCategory("X");
        mvc.perform(multipart("/api/product/addProduct").param("productName", "A").param("unitPrice", "-5")
                        .param("categoryId", String.valueOf(cat)).param("quantity", "1"))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/category/addCategory").param("categoryName", "   "))
                .andExpect(status().isBadRequest());
        // file không phải ảnh
        mvc.perform(multipart("/api/category/addCategory")
                        .file(new MockMultipartFile("icon", "evil.exe", "application/octet-stream", "x".getBytes()))
                        .param("categoryName", "Evil"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void uploaded_image_is_served() throws Exception {
        MvcResult r = mvc.perform(multipart("/api/category/addCategory").file(png()).param("categoryName", "Img"))
                .andReturn();
        String icon = JsonPath.read(r.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.body.icon");
        mvc.perform(get("/images/" + icon))
                .andExpect(status().isOk())
                .andExpect(content().bytes("fake-png".getBytes()));
        mvc.perform(get("/images/khong-ton-tai.png")).andExpect(status().isNotFound());
    }
}
