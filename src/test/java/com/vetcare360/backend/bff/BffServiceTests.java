package com.vetcare360.backend.bff;

import com.vetcare360.backend.bff.service.BffService;
import com.vetcare360.backend.bff.dto.ClienteDashboardResponseDto;
import com.vetcare360.backend.mascotas.service.MascotaService;
import com.vetcare360.backend.mascotas.dto.MascotaResponseDto;
import com.vetcare360.backend.citas.service.CitaService;
import com.vetcare360.backend.citas.dto.CitaResponseDto;
import com.vetcare360.backend.compras.service.CompraService;
import com.vetcare360.backend.compras.dto.CompraResponseDto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BffServiceTests {

    @Mock
    private MascotaService mascotaService;

    @Mock
    private CitaService citaService;

    @Mock
    private CompraService compraService;

    @InjectMocks
    private BffService bffService;

    @Test
    void dashboardAgrupaLosTresServiciosDelCliente() {

        String clienteId = "cliente-prueba-1";

        var mascotas = List.of(mock(MascotaResponseDto.class));
        var citas = List.of(mock(CitaResponseDto.class));
        var compras = List.of(mock(CompraResponseDto.class));

        when(mascotaService.listar(clienteId, false))
            .thenReturn(mascotas);

        when(citaService.listar(clienteId, false))
            .thenReturn(citas);

        when(compraService.obtenerHistorial(clienteId))
            .thenReturn(compras);

        ClienteDashboardResponseDto resultado =
            bffService.obtenerDashboard(clienteId);

        assertEquals(mascotas, resultado.mascotas());
        assertEquals(citas, resultado.citas());
        assertEquals(compras, resultado.compras());

        verify(mascotaService).listar(clienteId, false);
        verify(citaService).listar(clienteId, false);
        verify(compraService).obtenerHistorial(clienteId);

        verifyNoMoreInteractions(
            mascotaService, citaService, compraService
        );
    }

    @Test
    void clienteSinRegistrosRecibeListasVacias() {

        String clienteId = "cliente-prueba-2";

        when(mascotaService.listar(clienteId, false))
            .thenReturn(List.of());

        when(citaService.listar(clienteId, false))
            .thenReturn(List.of());

        when(compraService.obtenerHistorial(clienteId))
            .thenReturn(List.of());

        var resultado = bffService.obtenerDashboard(clienteId);

        assertTrue(resultado.mascotas().isEmpty());
        assertTrue(resultado.citas().isEmpty());
        assertTrue(resultado.compras().isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void identidadInvalidaDebeResponder401(String clienteId) {

        var error = assertThrows(
            ResponseStatusException.class,
            () -> bffService.obtenerDashboard(clienteId)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());

        verifyNoInteractions(
            mascotaService, citaService, compraService
        );
    }
}
