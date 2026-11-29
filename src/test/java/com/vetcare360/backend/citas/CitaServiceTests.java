package com.vetcare360.backend.citas;

import com.vetcare360.backend.citas.dto.*;
import com.vetcare360.backend.citas.entity.CitaEntity;
import com.vetcare360.backend.citas.repository.CitaRepository;
import com.vetcare360.backend.citas.service.CitaService;
import com.vetcare360.backend.mascotas.dto.MascotaResponseDto;
import com.vetcare360.backend.mascotas.service.MascotaService;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CitaServiceTests {
    private final CitaRepository repo = mock(CitaRepository.class);
    private final MascotaService mascotas = mock(MascotaService.class);
    private final CitaService service = new CitaService(repo, mascotas);
    private LocalDate futuro() { return LocalDate.now(ZoneId.of("America/Santiago")).plusDays(2); }
    private CitaEntity cita(String estado) {
        var c = new CitaEntity();
        c.setEstado(estado); c.setMascotaId(1); c.setMascota("Max");
        c.setPropietarioId("cliente"); c.setPropietario("Carlos");
        c.setFecha(futuro()); c.setHora("10:00"); c.setMotivo("Control");
        return c;
    }
    @Test void agendarCitaPropia() {
        when(mascotas.obtener(1,"cliente",false)).thenReturn(new MascotaResponseDto(1,"Max","Perro",null,3,"Carlos","cliente"));
        when(repo.save(any(CitaEntity.class))).thenAnswer(i -> i.getArgument(0));
        var r = service.crear(new CitaRequestDto(1,futuro(),"10:00","Control",null),"cliente",false);
        assertEquals("Pendiente",r.estado());
        assertEquals("cliente",r.propietarioId());
    }
    @Test void rechazaFechaPasada() {
        var r = new CitaRequestDto(1,futuro().minusDays(5),"10:00","Control",null);
        assertEquals(400,assertThrows(ResponseStatusException.class,()->service.crear(r,"cliente",false)).getStatusCode().value());
        verifyNoInteractions(repo,mascotas);
    }
    @Test void clienteNoConsultaAjena() {
        when(repo.findByIdAndPropietarioId(1,"cliente")).thenReturn(Optional.empty());
        assertEquals(404,assertThrows(ResponseStatusException.class,()->service.obtener(1,"cliente",false)).getStatusCode().value());
    }
    @Test void clienteNoConfirma() {
        when(repo.findByIdAndPropietarioId(1,"cliente")).thenReturn(Optional.of(cita("Pendiente")));
        assertEquals(403,assertThrows(ResponseStatusException.class,()->service.cambiarEstado(1,"Confirmada","cliente",false)).getStatusCode().value());
    }
    @Test void clienteCancelaPropia() {
        when(repo.findByIdAndPropietarioId(1,"cliente")).thenReturn(Optional.of(cita("Pendiente")));
        when(repo.save(any(CitaEntity.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals("Cancelada",service.cambiarEstado(1,"Cancelada","cliente",false).estado());
    }
    @Test void personalConfirma() {
        when(repo.findById(1)).thenReturn(Optional.of(cita("Pendiente")));
        when(repo.save(any(CitaEntity.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals("Confirmada",service.cambiarEstado(1,"Confirmada","vet",true).estado());
    }
    @Test void personalFinalizaConfirmada() {
        when(repo.findById(1)).thenReturn(Optional.of(cita("Confirmada")));
        when(repo.save(any(CitaEntity.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals("Finalizada",service.cambiarEstado(1,"Finalizada","vet",true).estado());
    }
    @Test void noReabreCancelada() {
        when(repo.findById(1)).thenReturn(Optional.of(cita("Cancelada")));
        assertEquals(409,assertThrows(ResponseStatusException.class,()->service.cambiarEstado(1,"Confirmada","vet",true)).getStatusCode().value());
    }
    @Test void clienteNoEdita() {
        assertEquals(403,assertThrows(ResponseStatusException.class,()->service.actualizar(1,null,"cliente",false)).getStatusCode().value());
    }
}