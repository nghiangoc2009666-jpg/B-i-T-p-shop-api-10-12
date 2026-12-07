package vn.iotstar;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** Kiểm tra các template Thymeleaf render được và gắn đúng chế độ REST/GraphQL. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PageTests {
    @Autowired MockMvc mvc;

    @Test
    void home_renders() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/js/home.js")));
    }

    @Test
    void rest_pages_render() throws Exception {
        for (String p : new String[] { "categories", "products" }) {
            mvc.perform(get("/admin/rest/" + p)).andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("data-mode=\"rest\"")));
        }
    }

    @Test
    void graphql_pages_render() throws Exception {
        for (String p : new String[] { "categories", "products" }) {
            mvc.perform(get("/admin/graphql/" + p)).andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("data-mode=\"graphql\"")));
        }
    }
}
