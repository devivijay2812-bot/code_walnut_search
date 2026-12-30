package com.codewalnut.search;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CatalogSearchService {
    private final MongoTemplate mongo;

    public CatalogSearchService(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    public SearchResponse search(SearchQuery search) {
        Criteria criteria = Criteria.where("active").is(true);
        if (!search.q().isEmpty()) {
            criteria = criteria.and("nameKey").gte(search.q()).lt(search.prefixUpperBound());
        }
        if (!search.category().isEmpty()) {
            criteria = criteria.and("category").is(search.category());
        }

        Query matching = Query.query(criteria);
        long total = mongo.count(matching, Product.class);
        Query pageQuery = Query.query(criteria)
            .with(Sort.by("nameKey").ascending().and(Sort.by("_id").ascending()))
            .skip((long) search.page() * search.size())
            .limit(search.size());
        List<Product> products = mongo.find(pageQuery, Product.class);
        long totalPages = total == 0 ? 0 : (total + search.size() - 1) / search.size();

        return new SearchResponse(
            products.stream().map(SearchResponse.ProductView::from).toList(),
            search.page(), search.size(), total, totalPages);
    }

    public void setVisibility(String id, boolean active) {
        Query query = Query.query(Criteria.where("_id").is(id));
        var result = mongo.updateFirst(query, Update.update("active", active), Product.class);
        if (result.getMatchedCount() == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "product not found");
        }
    }
}
