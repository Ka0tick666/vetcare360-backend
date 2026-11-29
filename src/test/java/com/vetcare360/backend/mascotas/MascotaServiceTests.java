package com.vetcare360.backend.mascotas;

import com.vetcare360.backend.mascotas.dto.*;
import com.vetcare360.backend.mascotas.entity.MascotaEntity;
import com.vetcare360.backend.mascotas.repository.MascotaRepository;
import com.vetcare360.backend.mascotas.service.MascotaService;
import com.vetcare360.backend.usuarios.dto.UsuarioResponseDto;
import com.vetcare360.backend.usuarios.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MascotaServiceTests {
    private final MascotaRepository repo = mock(MascotaRepository.class);
    private final UsuarioService usuarios = mock(UsuarioService.class);
    private final MascotaService service = new MascotaService(repo, usuarios);
    private MascotaRequestDto request() {
        return new MascotaRequestDto("Max", "Perro", "Golden", 3, "Falso", "otro");
    }
    private MascotaEntity mascota() {
        var m = new MascotaEntity();
        m.setNombre("Max"); m.setEspecie("Perro");
        m.setPropietarioId("cliente"); m.setPropietario("Carlos");
        return m;
    }
    @Test void clienteSoloListaPropias() {
        when(repo.findByPropietarioIdOrderByIdAsc("cliente")).thenReturn(List.of(mascota()));
        assertEquals(1, service.listar("cliente", false).size());
        verify(repo, never()).findAllByOrderByIdAsc();
    }
    @Test void personalListaTodas() {
        when(repo.findAllByOrderByIdAsc()).thenReturn(List.of(mascota()));
        assertEquals(1, service.listar("admin", true).size());
    }
    @Test void clienteNoConsultaAjena() {
        when(repo.findByIdAndPropietarioId(1,"cliente")).thenReturn(Optional.empty());
        assertEquals(404, assertThrows(ResponseStatusException.class, () -> service.obtener(1,"cliente",false)).getStatusCode().value());
    }
    @Test void crearUsaPropietarioReal() {
        when(usuarios.validarCliente("cliente")).thenReturn(new UsuarioResponseDto("cliente","c@test.com","Carlos","Cliente","CONFIRMED",true));
        when(repo.save(any(MascotaEntity.class))).thenAnswer(i -> i.getArgument(0));
        var resultado = service.crear(request(),"cliente",false);
        assertEquals("cliente",resultado.propietarioId());
        assertEquals("Carlos",resultado.propietario());
        verify(usuarios,never()).validarCliente("otro");
    }
    @Test void editarConservaPropietario() {
        when(repo.findByIdAndPropietarioId(1,"cliente")).thenReturn(Optional.of(mascota()));
        when(repo.save(any(MascotaEntity.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals("cliente",service.actualizar(1,request(),"cliente",false).propietarioId());
    }
    @Test void eliminarConCitasDevuelveConflicto() {
        when(repo.findById(1)).thenReturn(Optional.of(mascota()));
        doThrow(new DataIntegrityViolationException("FK")).when(repo).flush();
        assertEquals(409,assertThrows(ResponseStatusException.class,()->service.eliminar(1)).getStatusCode().value());
    }
    @Test void edadNegativaRechazada() {
        var r = new MascotaRequestDto("Max","Perro",null,-1,null,null);
        assertEquals(400,assertThrows(ResponseStatusException.class,()->service.crear(r,"cliente",false)).getStatusCode().value());
        verifyNoInteractions(repo,usuarios);
    }
}