package com.financial.analysis.common;

import lombok.Data;

import java.util.List;

/**
 * 分页返回结构。
 */
@Data
public class PageResult<T> {

    private long total;
    private int page;
    private int size;
    private List<T> list;

    public static <T> PageResult<T> of(long total, int page, int size, List<T> list) {
        PageResult<T> p = new PageResult<>();
        p.setTotal(total);
        p.setPage(page);
        p.setSize(size);
        p.setList(list);
        return p;
    }
}
