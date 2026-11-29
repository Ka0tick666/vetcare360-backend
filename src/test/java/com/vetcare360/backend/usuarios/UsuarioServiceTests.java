package com.vetcare360.backend.usuarios;

import com.vetcare360.backend.usuarios.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsuarioServiceTests {
    private final CognitoIdentityProviderClient cognito = mock(CognitoIdentityProviderClient.class);
    private final UsuarioService service = new UsuarioService(cognito,"https://example.com/pool-test");
    private UserType usuario(String id, boolean activo) {
        return UserType.builder().username(id).enabled(activo).userStatus(UserStatusType.CONFIRMED)
            .attributes(AttributeType.builder().name("sub").value(id).build(),
                        AttributeType.builder().name("email").value(id+"@test.com").build()).build();
    }
    @Test void listaTresGrupos() {
        when(cognito.listUsersInGroup(any(ListUsersInGroupRequest.class))).thenAnswer(i -> {
            ListUsersInGroupRequest r = i.getArgument(0);
            return ListUsersInGroupResponse.builder().users(usuario(r.groupName(),true)).build();
        });
        assertEquals(3,service.listar().size());
        verify(cognito,times(3)).listUsersInGroup(any(ListUsersInGroupRequest.class));
    }
    @Test void excluyeDeshabilitados() {
        when(cognito.listUsersInGroup(any(ListUsersInGroupRequest.class))).thenReturn(ListUsersInGroupResponse.builder().users(usuario("a",true),usuario("b",false)).build());
        assertEquals(1,service.listarClientes().size());
    }
    @Test void validaClienteExistente() {
        when(cognito.listUsersInGroup(any(ListUsersInGroupRequest.class))).thenReturn(ListUsersInGroupResponse.builder().users(usuario("a",true)).build());
        assertEquals("a",service.validarCliente("a").id());
        assertEquals("a@test.com",service.validarCliente("a").nombre());
    }
    @Test void rechazaClienteInexistente() {
        when(cognito.listUsersInGroup(any(ListUsersInGroupRequest.class))).thenReturn(ListUsersInGroupResponse.builder().build());
        assertEquals(400,assertThrows(ResponseStatusException.class,()->service.validarCliente("x")).getStatusCode().value());
    }
    @Test void paginaResultados() {
        when(cognito.listUsersInGroup(any(ListUsersInGroupRequest.class))).thenReturn(
            ListUsersInGroupResponse.builder().users(usuario("a",true)).nextToken("pagina2").build(),
            ListUsersInGroupResponse.builder().users(usuario("b",true)).build());
        assertEquals(2,service.listarClientes().size());
    }
    @Test void errorCognitoDevuelve503() {
        when(cognito.listUsersInGroup(any(ListUsersInGroupRequest.class))).thenThrow(CognitoIdentityProviderException.builder().message("Error simulado").build());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->service.listarClientes()).getStatusCode().value());
    }
}