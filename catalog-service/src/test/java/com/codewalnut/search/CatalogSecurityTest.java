package com.codewalnut.search;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

@WebMvcTest(controllers = CatalogSearchController.class)
@Import(SecurityConfig.class)
class CatalogSecurityTest {
    private static final String SECRET = "local-training-only-not-a-prod-secret-1234567890";

    @Autowired
    private MockMvc mvc;

    @MockBean
    private CatalogSearchService service;

    @Test
    void searchRequiresValidSignedToken() throws Exception {
        mvc.perform(get("/api/products/search"))
            .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/products/search")
                .header("Authorization", "Bearer " + token("VIEWER",
                    "another-local-test-secret-with-at-least-32-bytes", false)))
            .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/products/search")
                .header("Authorization", "Bearer " + token("VIEWER", SECRET, true)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void viewerCanSearchButCannotChangeVisibility() throws Exception {
        when(service.search(any())).thenReturn(new SearchResponse(List.of(), 0, 20, 0, 0));

        mvc.perform(get("/api/products/search")
                .header("Authorization", "Bearer " + token("VIEWER", SECRET)))
            .andExpect(status().isOk());
        mvc.perform(patch("/api/products/FIX-001/visibility")
                .header("Authorization", "Bearer " + token("VIEWER", SECRET))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\":false}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void adminCanUpdateVisibility() throws Exception {
        doNothing().when(service).setVisibility("FIX-001", false);

        mvc.perform(patch("/api/products/FIX-001/visibility")
                .header("Authorization", "Bearer " + token("ADMIN", SECRET))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\":false}"))
            .andExpect(status().isNoContent());
        verify(service).setVisibility("FIX-001", false);
    }

    @Test
    void visibilityRequiresBooleanAndUnknownProductsAreNotFound() throws Exception {
        mvc.perform(patch("/api/products/FIX-001/visibility")
                .header("Authorization", "Bearer " + token("ADMIN", SECRET, false))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\":\"false\"}"))
            .andExpect(status().isBadRequest());

        org.mockito.Mockito.doThrow(new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.NOT_FOUND))
            .when(service).setVisibility("missing", false);
        mvc.perform(patch("/api/products/missing/visibility")
                .header("Authorization", "Bearer " + token("ADMIN", SECRET, false))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\":false}"))
            .andExpect(status().isNotFound());
    }

    private static String token(String role, String secret) {
        return token(role, secret, false);
    }

    private static String token(String role, String secret, boolean expired) {
        Instant now = Instant.now();
        var encoder = new NimbusJwtEncoder(new ImmutableSecret<>(
            new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        var claims = JwtClaimsSet.builder()
            .issuer("codewalnut-catalog")
            .subject("test-user")
            .issuedAt(expired ? now.minusSeconds(3600) : now)
            .expiresAt(expired ? now.minusSeconds(1800) : now.plusSeconds(1800))
            .claim("roles", List.of(role))
            .build();
        return encoder.encode(JwtEncoderParameters.from(
            JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }
}
