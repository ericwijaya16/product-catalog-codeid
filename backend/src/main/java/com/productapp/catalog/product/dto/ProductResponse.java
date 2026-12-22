package com.productapp.catalog.product.dto;

import java.math.BigDecimal;
import java.util.Date;

import com.productapp.catalog.product.entity.Product;

public record ProductResponse(Integer id, String name, String description, BigDecimal price, Date createdAt) {

    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getDescription(), p.getPrice(), p.getCreatedAt());
    }
}
