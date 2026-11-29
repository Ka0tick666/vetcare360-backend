package com.vetcare360.backend.perfil.controller;
import com.vetcare360.backend.perfil.dto.*;
import com.vetcare360.backend.perfil.service.PerfilService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/perfil")
@PreAuthorize("hasAnyRole('Admin','Veterinario','Cliente')")
public class PerfilController {
    private final PerfilService service;
    public PerfilController(PerfilService service) { this.service = service; }
    @GetMapping
    public PerfilResponseDto obtener(@AuthenticationPrincipal Jwt jwt) {
        return service.obtener(jwt.getTokenValue());
    }
    @PutMapping
    public PerfilResponseDto actualizar(@AuthenticationPrincipal Jwt jwt, @RequestBody PerfilRequestDto datos) {
        return service.actualizar(jwt.getTokenValue(), datos);
    }
}