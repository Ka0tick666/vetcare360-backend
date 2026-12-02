package com.vetcare360.backend.bff.service;

import com.vetcare360.backend.bff.dto.ClienteDashboardResponseDto;
import com.vetcare360.backend.mascotas.service.MascotaService;
import com.vetcare360.backend.citas.service.CitaService;
import com.vetcare360.backend.compras.service.CompraService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BffService {

    private final MascotaService mascotaService;
    private final CitaService citaService;
    private final CompraService compraService;

    public BffService(
            MascotaService mascotaService,
            CitaService citaService,
            CompraService compraService) {
        this.mascotaService = mascotaService;
        this.citaService = citaService;
        this.compraService = compraService;
    }

    @Transactional(readOnly = true)
    public ClienteDashboardResponseDto obtenerDashboard(String clienteId) {

        if (clienteId == null || clienteId.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Cliente no autenticado"
            );
        }

        return new ClienteDashboardResponseDto(
            mascotaService.listar(clienteId, false),
            citaService.listar(clienteId, false),
            compraService.obtenerHistorial(clienteId)
        );
    }
}
