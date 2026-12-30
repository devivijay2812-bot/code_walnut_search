package com.codewalnut.search;

import java.util.List;

public record SearchResponse(List<ProductView> items, int page, int size, long total, long totalPages) {
    public record ProductView(String id, String name, String category, long priceCents) {
        public static ProductView from(Product product) {
            return new ProductView(product.id(), product.name(), product.category(), product.priceCents());
        }
    }
}
