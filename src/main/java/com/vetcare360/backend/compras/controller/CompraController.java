package com.vetcare360.backend.compras.controller;

import com.vetcare360.backend.compras.dto.CompraRequestDto;
import com.vetcare360.backend.compras.dto.CompraResponseDto;
import com.vetcare360.backend.compras.service.CompraService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/compras")
public class CompraController {

    private final CompraService compraService;

    public CompraController(CompraService compraService) {
        this.compraService = compraService;
    }

    @PostMapping
    public ResponseEntity<CompraResponseDto> crearCompra(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader("Idempotency-Key") UUID compraId,
            @RequestBody CompraRequestDto request) {

        String clienteId = obtenerClienteId(jwt);

        CompraResponseDto compra = compraService.crearCompra(
                clienteId,
                compraId,
                request
        );

        return ResponseEntity
                .status(HttpStatus.ACCEPTED)
                .body(compra);
    }

    @GetMapping
    public ResponseEntity<List<CompraResponseDto>> obtenerHistorial(
            @AuthenticationPrincipal Jwt jwt) {

        String clienteId = obtenerClienteId(jwt);

        return ResponseEntity.ok(
                compraService.obtenerHistorial(clienteId)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<CompraResponseDto> obtenerCompra(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("id") UUID id) {

        String clienteId = obtenerClienteId(jwt);

        return ResponseEntity.ok(
                compraService.obtenerCompra(clienteId, id)
        );
    }

    private String obtenerClienteId(Jwt jwt) {

        if (jwt == null
                || jwt.getSubject() == null
                || jwt.getSubject().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Cliente no autenticado"
            );
        }

        return jwt.getSubject();
    }
}