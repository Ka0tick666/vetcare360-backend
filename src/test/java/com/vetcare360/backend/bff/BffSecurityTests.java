package com.vetcare360.backend.bff;

import com.vetcare360.backend.SecurityConfig;
import com.vetcare360.backend.bff.controller.BffController;
import com.vetcare360.backend.bff.service.BffService;
import com.vetcare360.backend.bff.dto.ClienteDashboardResponseDto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BffController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = {
    "app.cors.allowed-origins=http://localhost:5173",
    "COGNITO_ISSUER_URI=https://example.invalid",
    "COGNITO_CLIENT_ID=cliente-prueba",
    "DB_URL=jdbc:postgresql://localhost:5432/test",
    "DB_USERNAME=test",
    "DB_PASSWORD=test",
    "API_GATEWAY_SECRET=test-secret",
    "SNS_TOPIC_ARN=arn:aws:sns:us-east-1:000000000000:test",
    "AWS_REGION=us-east-1"
})
class BffSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BffService bffService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static final String RUTA =
        "/api/bff/cliente/dashboard";

    private String crearToken(String rol, String clienteId) {

        String token = "token-prueba-" + rol + "-" + clienteId;

        Jwt jwt = Jwt.withTokenValue(token)
            .header("alg", "RS256")
            .issuer("https://example.invalid")
            .subject(clienteId)
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(3600))
            .claim("cognito:groups", List.of(rol))
            .claim("token_use", "access")
            .claim("client_id", "cliente-prueba")
            .build();

        when(jwtDecoder.decode(token)).thenReturn(jwt);

        return token;
    }

    @ParameterizedTest
    @CsvSource({
        "Anonimo, 401",
        "Admin, 403",
        "Veterinario, 403"
    })
    void rechazarUsuariosNoAutorizados(
            String rol, int estadoEsperado) throws Exception {

        var peticion = get(RUTA);

        if (!rol.equals("Anonimo")) {
            peticion.header(
                "Authorization",
                "Bearer " + crearToken(rol, "usuario-prueba")
            );
        }

        mockMvc.perform(peticion)
            .andExpect(status().is(estadoEsperado));

        verifyNoInteractions(bffService);
    }

    @Test
    void clienteRecibeDashboardConSuIdentidad() throws Exception {

        String clienteId = "cliente-prueba-2";
        String token = crearToken("Cliente", clienteId);

        when(bffService.obtenerDashboard(clienteId))
            .thenReturn(new ClienteDashboardResponseDto(
                List.of(), List.of(), List.of()
            ));

        mockMvc.perform(
            get(RUTA)
                .param("clienteId", "otro-cliente")
                .header("Authorization", "Bearer " + token)
        )
            .andExpect(status().isOk())
            .andExpect(content().json("""
                {
                    "mascotas": [],
                    "citas": [],
                    "compras": []
                }
                """));

        verify(bffService).obtenerDashboard(clienteId);
        verifyNoMoreInteractions(bffService);
    }
}
