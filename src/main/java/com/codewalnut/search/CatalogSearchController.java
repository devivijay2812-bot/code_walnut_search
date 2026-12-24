package com.codewalnut.search;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
public class CatalogSearchController {
    private final CatalogSearchService service;

    public CatalogSearchController(CatalogSearchService service) {
        this.service = service;
    }

    @GetMapping("/search")
    public SearchResponse search(
        @RequestParam(defaultValue = "") String q,
        @RequestParam(defaultValue = "") String category,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size) {
        return service.search(new SearchQuery(q, category, page, size));
    }
}
