package com.vetcare360.backend.perfil.service;

import com.vetcare360.backend.perfil.dto.*;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.*;
import software.amazon.awssdk.core.exception.SdkException;
import java.util.*;

@Service
public class PerfilService {
    private final CognitoIdentityProviderClient cognito;
    public PerfilService(CognitoIdentityProviderClient cognito) { this.cognito = cognito; }

    public PerfilResponseDto obtener(String token) { return leer(token, false); }

    private PerfilResponseDto leer(String token, boolean pendiente) {
        try {
            var respuesta = cognito.getUser(GetUserRequest.builder().accessToken(token).build());
            Map<String,String> datos = new HashMap<>();
            respuesta.userAttributes().forEach(a -> datos.put(a.name(), a.value()));
            return new PerfilResponseDto(datos.getOrDefault("name", ""),
                datos.getOrDefault("email", ""), datos.getOrDefault("phone_number", ""),
                "true".equals(datos.get("phone_number_verified")), pendiente);
        } catch (SdkException e) { throw traducir(e); }
    }

    public PerfilResponseDto actualizar(String token, PerfilRequestDto datos) {
        if (datos == null || datos.nombre() == null || datos.nombre().isBlank()
                || datos.nombre().trim().length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nombre invalido");
        }
        var actual = obtener(token);
        String telefono = datos.telefono() == null ? actual.telefono() : datos.telefono().trim();
        if (!telefono.equals(actual.telefono()) && !telefono.matches("\\+[1-9][0-9]{7,14}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Telefono invalido");
        }
        List<AttributeType> atributos = new ArrayList<>();
        atributos.add(AttributeType.builder().name("name").value(datos.nombre().trim()).build());
        if (!telefono.equals(actual.telefono())) {
            atributos.add(AttributeType.builder().name("phone_number").value(telefono).build());
        }
        try {
            var respuesta = cognito.updateUserAttributes(UpdateUserAttributesRequest.builder()
                .accessToken(token).userAttributes(atributos).build());
            return leer(token, !respuesta.codeDeliveryDetailsList().isEmpty());
        } catch (SdkException e) { throw traducir(e); }
    }

    private ResponseStatusException traducir(SdkException e) {
        if (e instanceof NotAuthorizedException) return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesion o permisos invalidos");
        if (e instanceof InvalidParameterException || e instanceof AliasExistsException)
            return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Datos invalidos o no disponibles");
        if (e instanceof TooManyRequestsException) return new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Intenta mas tarde");
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Cognito no disponible");
    }
}