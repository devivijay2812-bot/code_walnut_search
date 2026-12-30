package com.codewalnut.search;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@Configuration
public class CatalogIndexConfig {
    @Bean
    ApplicationRunner createIndexes(MongoTemplate mongo) {
        return args -> {
            var products = mongo.indexOps("products");
            products.ensureIndex(new Index()
                .on("active", Sort.Direction.ASC)
                .on("nameKey", Sort.Direction.ASC)
                .on("_id", Sort.Direction.ASC));
            products.ensureIndex(new Index()
                .on("active", Sort.Direction.ASC)
                .on("category", Sort.Direction.ASC)
                .on("nameKey", Sort.Direction.ASC)
                .on("_id", Sort.Direction.ASC));
        };
    }
}
