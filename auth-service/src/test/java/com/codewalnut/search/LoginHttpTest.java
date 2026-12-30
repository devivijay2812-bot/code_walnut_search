package com.codewalnut.search;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = LoginController.class)
@Import(SecurityConfig.class)
class LoginHttpTest {
    @Autowired
    private MockMvc mvc;

    @MockBean
    private UserRepository users;

    @Test
    void rejectsBlankCredentialsAndUnknownAccounts() throws Exception {
        mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\" \",\"password\":\"secret\"}"))
            .andExpect(status().isBadRequest());

        when(users.findById("missing")).thenReturn(Optional.empty());
        mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"missing\",\"password\":\"secret\"}"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsWrongPasswordOverHttp() throws Exception {
        when(users.findById("viewer")).thenReturn(Optional.of(new UserAccount(
            "viewer", new BCryptPasswordEncoder().encode("right-password"), "VIEWER")));

        mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"viewer\",\"password\":\"wrong-password\"}"))
            .andExpect(status().isUnauthorized());
    }
}
