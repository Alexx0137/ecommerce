package com.ecommerce.modules.user.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.ecommerce.modules.user.entity.Role;
import com.ecommerce.modules.user.entity.User;
import com.ecommerce.modules.user.service.JwtService;

@SpringBootTest(properties = {
    "app.jwt.secret=dGVzdC1zZWNyZXQtc29sby1wYXJhLXBydWViYXMtMDA=",
    "spring.datasource.password=no-se-usa"
})
@AutoConfigureMockMvc
@Testcontainers
class UserControllerIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Test
    void meSinTokenResponde401ConProblemDetail() throws Exception {
        mockMvc.perform(get("/api/users/me"))
            .andExpect(status().isUnauthorized())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail").value("Se requiere un token válido"));
    }

    @Test
    void meConFirmaAlteradaResponde401ConProblemDetail() throws Exception {
        User user = User.builder()
            .id(1L)
            .email("test@example.com")
            .role(Role.CUSTOMER)
            .build();

        String token = jwtService.generateToken(user);
        int medio = token.lastIndexOf('.') + 10;
        char original = token.charAt(medio);
        char distinto = (original == 'a') ? 'b' : 'a';
        String tokenAlterado = token.substring(0, medio) + distinto + token.substring(medio + 1);

        mockMvc.perform(get("/api/users/me")
            .header("Authorization", "Bearer " + tokenAlterado))
            .andExpect(status().isUnauthorized())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail").value("Se requiere un token válido"))
            .andExpect(header().string("WWW-Authenticate", containsString("invalid_token")));
    }
}
