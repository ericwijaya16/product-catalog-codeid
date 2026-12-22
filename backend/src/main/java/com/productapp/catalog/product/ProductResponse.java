package com.productapp.catalog.product;

import java.math.BigDecimal;
import java.util.Date;

public record ProductResponse(Integer id, String name, String description, BigDecimal price, Date createdAt) {

    static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getDescription(), p.getPrice(), p.getCreatedAt());
    }
}
