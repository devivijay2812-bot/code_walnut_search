package com.codewalnut.search;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.fasterxml.jackson.databind.JsonNode;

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

    @PatchMapping("/{id}/visibility")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.NO_CONTENT)
    public void visibility(@PathVariable String id, @RequestBody(required=false) JsonNode body) {
        if (body == null || !body.isObject() || !body.has("active")
                || body.get("active").isNull() || !body.get("active").isBoolean()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "active must be a boolean");
        }
        service.setVisibility(id, body.get("active").booleanValue());
    }
}
