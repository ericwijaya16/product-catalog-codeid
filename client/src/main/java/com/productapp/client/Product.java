package com.productapp.client;

import java.math.BigDecimal;

public record Product(Integer id, String name, String description, BigDecimal price, String createdAt) {
}
