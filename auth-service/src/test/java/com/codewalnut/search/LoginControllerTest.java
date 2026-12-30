package com.codewalnut.search;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.web.server.ResponseStatusException;

class LoginControllerTest {
    private static final String SECRET = "a-local-test-secret-with-at-least-32-bytes";

    @Test
    void verifiesPasswordAndIssuesShortLivedRoleTokenWithoutCredentials() {
        UserRepository users = mock(UserRepository.class);
        String hash = new BCryptPasswordEncoder().encode("ViewerDemo123!");
        when(users.findById("viewer"))
            .thenReturn(Optional.of(new UserAccount("viewer", hash, "VIEWER")));
        LoginController controller = new LoginController(users, SECRET);

        var response = controller.login(
            new LoginController.LoginRequest(" viewer ", "ViewerDemo123!"));
        JwtDecoder decoder = NimbusJwtDecoder.withSecretKey(
                new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"))
            .macAlgorithm(MacAlgorithm.HS256)
            .build();
        Jwt token = decoder.decode(response.accessToken());

        assertEquals("VIEWER", response.role());
        assertEquals("viewer", token.getSubject());
        assertEquals("codewalnut-catalog", token.getClaimAsString("iss"));
        assertEquals(List.of("VIEWER"), token.getClaimAsStringList("roles"));
        assertEquals(1800, token.getExpiresAt().getEpochSecond() - token.getIssuedAt().getEpochSecond());
        assertFalse(token.getClaims().containsKey("password"));
        assertFalse(token.getClaims().containsKey("passwordHash"));
    }

    @Test
    void unknownUserAndWrongPasswordHaveSameUnauthorizedResponse() {
        UserRepository users = mock(UserRepository.class);
        when(users.findById("missing")).thenReturn(Optional.empty());
        when(users.findById("viewer")).thenReturn(Optional.of(new UserAccount(
            "viewer", new BCryptPasswordEncoder().encode("correct-password"), "VIEWER")));
        LoginController controller = new LoginController(users, SECRET);

        ResponseStatusException unknown = assertThrows(ResponseStatusException.class,
            () -> controller.login(new LoginController.LoginRequest("missing", "anything")));
        ResponseStatusException wrongPassword = assertThrows(ResponseStatusException.class,
            () -> controller.login(new LoginController.LoginRequest("viewer", "wrong-password")));

        assertEquals(HttpStatus.UNAUTHORIZED, unknown.getStatusCode());
        assertEquals(unknown.getReason(), wrongPassword.getReason());
    }
}
