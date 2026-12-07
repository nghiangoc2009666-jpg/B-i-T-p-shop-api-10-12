package vn.iotstar.model;

import lombok.Data;

/** Dùng cho GraphQL input ProductInput và cho REST (service dùng chung). Giá trị null = không đổi khi update. */
@Data
public class ProductInput {
    private String productName;
    private Integer quantity;
    private Double unitPrice;
    private Double discount;
    private Integer status;
    private String images;
    private String description;
    private Long categoryId;
}
