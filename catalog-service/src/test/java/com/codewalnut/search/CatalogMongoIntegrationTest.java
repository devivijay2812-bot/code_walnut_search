package com.codewalnut.search;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.containers.MongoDBContainer;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CatalogMongoIntegrationTest {
    @Container
    private static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7.0");

    @DynamicPropertySource
    static void mongoProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", MONGO::getReplicaSetUrl);
    }

    @Autowired
    private MongoTemplate mongo;

    @Autowired
    private TestRestTemplate http;

    @LocalServerPort
    private int port;

    @Value("${app.jwt-secret}")
    private String secret;

    @BeforeEach
    void seedFixtures() {
        mongo.remove(new Query(), Product.class);
        mongo.insertAll(List.of(
            new Product("FIX-001", "Alpha Drill", "alpha drill", "TOOLS", 10000, true),
            new Product("FIX-002", "Alpha Drill", "alpha drill", "TOOLS", 12000, true),
            new Product("FIX-003", "Alpha Driver", "alpha driver", "TOOLS", 9000, true),
            new Product("FIX-004", "Alpha Hidden", "alpha hidden", "TOOLS", 8000, false),
            new Product("FIX-005", "A+B Adapter", "a+b adapter", "ELECTRONICS", 7000, true),
            new Product("FIX-006", "AB Adapter", "ab adapter", "ELECTRONICS", 6000, true),
            new Product("FIX-007", "Alpha Notebook", "alpha notebook", "OFFICE", 5000, true)));
    }

    @Test
    void alphaSearchFiltersActiveCategoryAndPaginatesExactly() {
        SearchResponse page0 = search("q=+ALPHA+&category=TOOLS&size=2&page=0");
        SearchResponse page1 = search("q=alpha&category=TOOLS&size=2&page=1");
        SearchResponse page2 = search("q=alpha&category=TOOLS&size=2&page=2");

        assertEquals(List.of("FIX-001", "FIX-002"),
            page0.items().stream().map(SearchResponse.ProductView::id).toList());
        assertEquals(3L, page0.total());
        assertEquals(2L, page0.totalPages());
        assertEquals(List.of("FIX-003"),
            page1.items().stream().map(SearchResponse.ProductView::id).toList());
        assertTrue(page2.items().isEmpty());
        assertEquals(3L, page2.total());
    }

    @Test
    void regexMetacharactersAreLiteralAndOfficeFilterIsExact() {
        SearchResponse literalPlus = search("q=A%2BB");
        SearchResponse regexCharacters = search("q=.%2A");
        SearchResponse office = search("q=alpha&category=OFFICE");
        SearchResponse noMatches = search("q=missing");

        assertEquals(List.of("FIX-005"),
            literalPlus.items().stream().map(SearchResponse.ProductView::id).toList());
        assertEquals(0L, regexCharacters.total());
        assertEquals(0L, regexCharacters.totalPages());
        assertEquals(0L, noMatches.total());
        assertEquals(0L, noMatches.totalPages());
        assertEquals(List.of("FIX-007"),
            office.items().stream().map(SearchResponse.ProductView::id).toList());
    }

    @Test
    void invalidInputsAreBadRequestsAndSearchUsesCreatedIndexes() {
        assertEquals(400, get("q=alpha&category=TO").getStatusCode().value());
        assertEquals(400, get("page=-1").getStatusCode().value());
        assertEquals(400, get("page=1001").getStatusCode().value());
        assertEquals(400, get("size=0").getStatusCode().value());
        assertEquals(400, get("size=101").getStatusCode().value());
        assertEquals(400, get("size=not-a-number").getStatusCode().value());

        Set<String> names = mongo.indexOps("products").getIndexInfo().stream()
            .map(index -> index.getName())
            .collect(Collectors.toSet());
        assertTrue(names.contains("active_1_nameKey_1__id_1"));
        assertTrue(names.contains("active_1_category_1_nameKey_1__id_1"));
    }

    @Test
    void adminCanHideAndRestoreWhileViewerCannotUpdate() {
        assertEquals(403, patch("FIX-001", false, token("VIEWER")).getStatusCode().value());
        assertEquals(204, patch("FIX-001", false, token("ADMIN")).getStatusCode().value());
        assertEquals(2L, search("q=alpha&category=TOOLS").total());
        assertEquals(404, patch("missing", false, token("ADMIN")).getStatusCode().value());
        assertEquals(204, patch("FIX-001", true, token("ADMIN")).getStatusCode().value());
        assertEquals(3L, search("q=alpha&category=TOOLS").total());
    }

    private SearchResponse search(String query) {
        ResponseEntity<SearchResponse> response = http.exchange(
            URI.create(baseUrl() + "/api/products/search?" + query),
            HttpMethod.GET, authorized(token("VIEWER")), SearchResponse.class);
        assertEquals(200, response.getStatusCode().value());
        return response.getBody();
    }

    private ResponseEntity<String> get(String query) {
        return http.exchange(
            URI.create(baseUrl() + "/api/products/search?" + query),
            HttpMethod.GET, authorized(token("VIEWER")), String.class);
    }

    private ResponseEntity<Void> patch(String id, boolean active, String jwt) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwt);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return http.exchange(
            URI.create(baseUrl() + "/api/products/" + id + "/visibility"),
            HttpMethod.PATCH, new HttpEntity<>("{\"active\":" + active + "}", headers), Void.class);
    }

    private HttpEntity<Void> authorized(String jwt) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwt);
        return new HttpEntity<>(headers);
    }

    private String token(String role) {
        Instant now = Instant.now();
        var encoder = new NimbusJwtEncoder(new ImmutableSecret<>(
            new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        var claims = JwtClaimsSet.builder()
            .issuer("codewalnut-catalog")
            .subject("integration-test")
            .issuedAt(now)
            .expiresAt(now.plusSeconds(1800))
            .claim("roles", List.of(role))
            .build();
        return encoder.encode(JwtEncoderParameters.from(
            JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    private String baseUrl() {
        return "http://localhost:" + port;
    }
}
