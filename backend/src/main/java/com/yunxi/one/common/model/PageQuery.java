package com.yunxi.one.common.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public class PageQuery {

    @Min(1)
    @Max(500)
    private int page = 1;

    @Min(1)
    @Max(50)
    private int pageSize = 20;

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }

    public int offset() {
        return (page - 1) * pageSize;
    }
}
