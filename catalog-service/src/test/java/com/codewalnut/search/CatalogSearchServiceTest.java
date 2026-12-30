package com.codewalnut.search;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

class CatalogSearchServiceTest {
    @Test
    void appliesExactPageAndTotalFromMongo() {
        MongoTemplate mongo = mock(MongoTemplate.class);
        Product fixture = new Product("FIX-001", "Alpha Drill", "alpha drill", "TOOLS", 10000, true);
        when(mongo.count(any(Query.class), eq(Product.class))).thenReturn(3L);
        when(mongo.find(any(Query.class), eq(Product.class))).thenReturn(List.of(fixture));

        CatalogSearchService service = new CatalogSearchService(mongo);
        SearchResponse response = service.search(new SearchQuery(" ALPHA ", "TOOLS", 0, 2));

        assertEquals(1, response.items().size());
        assertEquals("FIX-001", response.items().getFirst().id());
        assertEquals(3L, response.total());
        assertEquals(2L, response.totalPages());
    }

    @Test
    void asksMongoForTheSecondBoundedPageInDeterministicOrder() {
        MongoTemplate mongo = mock(MongoTemplate.class);
        when(mongo.count(any(Query.class), eq(Product.class))).thenReturn(3L);
        when(mongo.find(any(Query.class), eq(Product.class))).thenReturn(List.of());
        CatalogSearchService service = new CatalogSearchService(mongo);

        service.search(new SearchQuery("alpha", "TOOLS", 1, 2));

        ArgumentCaptor<Query> query = ArgumentCaptor.forClass(Query.class);
        verify(mongo).find(query.capture(), eq(Product.class));
        assertEquals(2L, query.getValue().getSkip());
        assertEquals(2, query.getValue().getLimit());
        assertEquals(new Document("nameKey", 1).append("_id", 1), query.getValue().getSortObject());
    }
}
