
package com.vetcare360.backend;

import com.vetcare360.backend.compras.controller.CompraController;
import com.vetcare360.backend.compras.service.CompraService;
import com.vetcare360.backend.compras.dto.CompraRequestDto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

@WebMvcTest(CompraController.class)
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
class CompraSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CompraService compraService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static final UUID COMPRA_ID =
        UUID.fromString("11111111-1111-4111-8111-111111111111");

    private static final String COMPRA_JSON = """
        {
            "items": [
                {
                    "productoId": 5,
                    "cantidad": 1
                }
            ]
        }
        """;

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

    @ParameterizedTest(name = "{0} - {1} debe responder {2}")
    @CsvSource({
        "Anonimo, HISTORIAL, 401",
        "Anonimo, DETALLE, 401",
        "Anonimo, CREAR, 401",

        "Veterinario, HISTORIAL, 403",
        "Veterinario, DETALLE, 403",
        "Veterinario, CREAR, 403",

        "Admin, HISTORIAL, 403",
        "Admin, DETALLE, 403",
        "Admin, CREAR, 403",

        "Cliente, HISTORIAL, 200",
        "Cliente, DETALLE, 200",
        "Cliente, CREAR, 202"
    })
    void verificarPermisos(
            String rol,
            String operacion,
            int estadoEsperado) throws Exception {

        String ruta = "/api/compras";

        HttpMethod metodo = HttpMethod.GET;

        if (operacion.equals("DETALLE")) {
            ruta += "/" + COMPRA_ID;
        }

        if (operacion.equals("CREAR")) {
            metodo = HttpMethod.POST;
        }

        MockHttpServletRequestBuilder peticion =
            request(metodo, ruta);

        if (operacion.equals("CREAR")) {
            peticion
                .header("Idempotency-Key", COMPRA_ID.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(COMPRA_JSON);
        }

        if (!rol.equals("Anonimo")) {

            String token = crearToken(
                rol,
                "usuario-prueba-" + rol
            );

            peticion.header(
                "Authorization",
                "Bearer " + token
            );
        }

        mockMvc.perform(peticion)
            .andExpect(status().is(estadoEsperado));

        if (estadoEsperado == 401 || estadoEsperado == 403) {
            verifyNoInteractions(compraService);
        }
    }

    @Test
    void historialUtilizaIdentidadDelToken() throws Exception {

        String clienteId = "cliente-prueba-2";
        String token = crearToken("Cliente", clienteId);

        when(compraService.obtenerHistorial(clienteId))
            .thenReturn(List.of());

        mockMvc.perform(
            get("/api/compras")
                .header("Authorization", "Bearer " + token)
        )
            .andExpect(status().isOk())
            .andExpect(content().json("[]"));

        verify(compraService).obtenerHistorial(clienteId);
    }

    @Test
    void consultaUtilizaIdentidadDelToken() throws Exception {

        String clienteId = "cliente-prueba-2";
        String token = crearToken("Cliente", clienteId);

        mockMvc.perform(
            get("/api/compras/" + COMPRA_ID)
                .header("Authorization", "Bearer " + token)
        )
            .andExpect(status().isOk());

        verify(compraService)
            .obtenerCompra(clienteId, COMPRA_ID);
    }

    @Test
    void compraAjenaDebeResponder404() throws Exception {

        String clienteId = "cliente-prueba-2";
        String token = crearToken("Cliente", clienteId);

        when(compraService.obtenerCompra(clienteId, COMPRA_ID))
            .thenThrow(
                new ResponseStatusException(HttpStatus.NOT_FOUND)
            );

        mockMvc.perform(
            get("/api/compras/" + COMPRA_ID)
                .header("Authorization", "Bearer " + token)
        )
            .andExpect(status().isNotFound());

        verify(compraService)
            .obtenerCompra(clienteId, COMPRA_ID);
    }

    @Test
    void crearCompraUtilizaIdentidadDelToken() throws Exception {

        String clienteId = "cliente-prueba-2";
        String token = crearToken("Cliente", clienteId);

        mockMvc.perform(
            post("/api/compras")
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", COMPRA_ID.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(COMPRA_JSON)
        )
            .andExpect(status().isAccepted());

        verify(compraService).crearCompra(
            eq(clienteId),
            eq(COMPRA_ID),
            any(CompraRequestDto.class)
        );
    }

    @Test
    void conflictoIdempotenciaDebeResponder409() throws Exception {

        String clienteId = "cliente-prueba-2";
        String token = crearToken("Cliente", clienteId);

        when(compraService.crearCompra(
            eq(clienteId),
            eq(COMPRA_ID),
            any(CompraRequestDto.class)
        )).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT)
        );

        mockMvc.perform(
            post("/api/compras")
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", COMPRA_ID.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(COMPRA_JSON)
        )
            .andExpect(status().isConflict());
    }

    @Test
    void compraSinClaveIdempotenciaDebeResponder400() throws Exception {

        String token = crearToken("Cliente", "cliente-prueba");

        mockMvc.perform(
            post("/api/compras")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(COMPRA_JSON)
        )
            .andExpect(status().isBadRequest());

        verifyNoInteractions(compraService);
    }

    @Test
    void compraConClaveInvalidaDebeResponder400() throws Exception {

        String token = crearToken("Cliente", "cliente-prueba");

        mockMvc.perform(
            post("/api/compras")
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", "uuid-invalido")
                .contentType(MediaType.APPLICATION_JSON)
                .content(COMPRA_JSON)
        )
            .andExpect(status().isBadRequest());

        verifyNoInteractions(compraService);
    }
}
