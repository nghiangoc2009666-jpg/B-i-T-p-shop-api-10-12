package vn.iotstar.model;

import java.util.List;

import org.springframework.data.domain.Page;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Kết quả phân trang dùng chung cho REST và GraphQL. */
@Getter
@AllArgsConstructor
public class PageResult<T> {
    private List<T> content;
    private int totalPages;
    private long totalElements;
    private int number;

    public static <T> PageResult<T> of(Page<T> p) {
        return new PageResult<>(p.getContent(), p.getTotalPages(), p.getTotalElements(), p.getNumber());
    }
}
