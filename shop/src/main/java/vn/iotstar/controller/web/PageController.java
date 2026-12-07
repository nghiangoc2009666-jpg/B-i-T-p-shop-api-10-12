package vn.iotstar.controller.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    /** Trang home: dùng GraphQL (xem static/js/home.js). */
    @GetMapping("/")
    public String home() {
        return "home";
    }

    // Mục 4: quản trị bằng REST API + AJAX
    @GetMapping("/admin/rest/categories")
    public String restCategories(Model model) {
        model.addAttribute("mode", "rest");
        return "admin/category";
    }

    @GetMapping("/admin/rest/products")
    public String restProducts(Model model) {
        model.addAttribute("mode", "rest");
        return "admin/product";
    }

    // Mục 5: quản trị bằng GraphQL + AJAX
    @GetMapping("/admin/graphql/categories")
    public String gqlCategories(Model model) {
        model.addAttribute("mode", "graphql");
        return "admin/category";
    }

    @GetMapping("/admin/graphql/products")
    public String gqlProducts(Model model) {
        model.addAttribute("mode", "graphql");
        return "admin/product";
    }
}
