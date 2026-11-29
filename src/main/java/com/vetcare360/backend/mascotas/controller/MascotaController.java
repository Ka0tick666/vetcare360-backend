package com.vetcare360.backend.mascotas.controller;

import com.vetcare360.backend.mascotas.dto.MascotaRequestDto;
import com.vetcare360.backend.mascotas.dto.MascotaResponseDto;
import com.vetcare360.backend.mascotas.service.MascotaService;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/mascotas")
public class MascotaController {

    private final MascotaService service;

    public MascotaController(MascotaService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('Admin','Veterinario','Cliente')")
    public List<MascotaResponseDto> listar(
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {

        return service.listar(
                jwt.getSubject(),
                esPersonal(authentication)
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('Admin','Veterinario','Cliente')")
    public MascotaResponseDto obtener(
            @PathVariable Integer id,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {

        return service.obtener(
                id,
                jwt.getSubject(),
                esPersonal(authentication)
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('Admin','Veterinario','Cliente')")
    public MascotaResponseDto crear(
            @RequestBody MascotaRequestDto request,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {

        return service.crear(
                request,
                jwt.getSubject(),
                esPersonal(authentication)
        );
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('Admin','Veterinario','Cliente')")
    public MascotaResponseDto actualizar(
            @PathVariable Integer id,
            @RequestBody MascotaRequestDto request,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {

        return service.actualizar(
                id,
                request,
                jwt.getSubject(),
                esPersonal(authentication)
        );
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('Admin')")
    public void eliminar(@PathVariable Integer id) {
        service.eliminar(id);
    }

    private boolean esPersonal(Authentication authentication) {

        return authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_Admin")
                        || authority.getAuthority().equals("ROLE_Veterinario")
                );
    }
}