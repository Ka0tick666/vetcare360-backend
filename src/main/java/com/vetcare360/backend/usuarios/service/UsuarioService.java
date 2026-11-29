package com.vetcare360.backend.usuarios.service;

import com.vetcare360.backend.usuarios.dto.UsuarioResponseDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.*;
import software.amazon.awssdk.core.exception.SdkException;
import java.util.*;

@Service
public class UsuarioService {
    private final CognitoIdentityProviderClient cognito;
    private final String pool;

    public UsuarioService(CognitoIdentityProviderClient cognito,
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuer) {
        this.cognito = cognito;
        this.pool = issuer.substring(issuer.lastIndexOf('/') + 1);
    }

    public List<UsuarioResponseDto> listar() {
        List<UsuarioResponseDto> usuarios = new ArrayList<>();
        for (String grupo : List.of("Admin", "Veterinario", "Cliente")) {
            usuarios.addAll(listarGrupo(grupo));
        }
        return usuarios;
    }

    public List<UsuarioResponseDto> listarClientes() {
        return listarGrupo("Cliente").stream()
                .filter(UsuarioResponseDto::habilitado).toList();
    }

    public UsuarioResponseDto validarCliente(String id) {
        if (id == null || id.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Propietario obligatorio");
        }
        return listarClientes().stream().filter(u -> id.equals(u.id()))
                .findFirst().orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Cliente no encontrado o deshabilitado"));
    }

    private List<UsuarioResponseDto> listarGrupo(String grupo) {
        List<UsuarioResponseDto> resultado = new ArrayList<>();
        try {
            String token = null;
            do {
                var respuesta = cognito.listUsersInGroup(ListUsersInGroupRequest.builder()
                        .userPoolId(pool).groupName(grupo).nextToken(token).build());
                for (UserType usuario : respuesta.users()) {
                    Map<String, String> atributos = new HashMap<>();
                    usuario.attributes().forEach(a -> atributos.put(a.name(), a.value()));
                    String id = atributos.get("sub");
                    if (id == null || id.isBlank()) continue;
                    String email = atributos.getOrDefault("email", "");
                    resultado.add(new UsuarioResponseDto(id, email,
                            atributos.getOrDefault("name", email), grupo,
                            usuario.userStatusAsString(), Boolean.TRUE.equals(usuario.enabled())));
                }
                token = respuesta.nextToken();
            } while (token != null && !token.isBlank());
            return resultado;
        } catch (SdkException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No fue posible consultar Cognito", e);
        }
    }
}