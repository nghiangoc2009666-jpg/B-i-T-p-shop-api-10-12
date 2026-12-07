package vn.iotstar;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class ShopApplicationTests {
    @Test
    void contextLoads() {
        // Nếu schema.graphqls không khớp controller, context sẽ fail ở đây
    }
}
