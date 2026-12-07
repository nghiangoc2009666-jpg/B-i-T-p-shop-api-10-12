# shop-api — Mục 4 & 5 (REST + GraphQL + AJAX trên Thymeleaf)

Spring Boot 3.1.5 · Java 17+ · H2 (mặc định) hoặc SQL Server · Thymeleaf · Spring GraphQL · springdoc (Swagger 3)

## Chạy
```
mvn test            # chạy toàn bộ test
mvn spring-boot:run # http://localhost:8082
```

## Trang & endpoint
| Mục | URL |
|-----|-----|
| Home (GraphQL): tất cả SP giá thấp→cao, lọc theo category | `/` |
| Mục 4 – REST + AJAX | `/admin/rest/categories`, `/admin/rest/products` |
| Mục 5 – GraphQL + AJAX | `/admin/graphql/categories`, `/admin/graphql/products` |
| Swagger | `/swagger-ui/index.html` |
| GraphiQL | `/graphiql` (endpoint `/graphql`) |

REST: `/api/category`, `/api/category/search`, `/api/category/{add|update|delete}Category`, `/api/product`, `/api/product/search`, `/api/product/category/{id}`, `/api/product/{add|update|delete}Product`.

GraphQL: xem `src/main/resources/graphql/schema.graphqls`.

## Đổi sang SQL Server
Bỏ comment 3 dòng `spring.datasource.*` cho SQL Server trong `application.properties`.

## Ghi chú
- GraphQL không upload file: ở chế độ GraphQL, ô ảnh/icon nhập tên file đã có trong thư mục `uploads/` (upload qua REST).
- Không còn dùng `springfox` (không tương thích Spring Boot 3), chỉ cần `springdoc-openapi-starter-webmvc-ui`.
- Xóa Category còn sản phẩm sẽ bị chặn (400) thay vì xóa dây chuyền.
