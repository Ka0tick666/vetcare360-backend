package com.vetcare360.backend.citas.controller;
import com.vetcare360.backend.citas.dto.*;
import com.vetcare360.backend.citas.service.CitaService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/citas")
@PreAuthorize("hasAnyRole('Admin','Veterinario','Cliente')")
public class CitaController {
    private final CitaService service;
    public CitaController(CitaService service) { this.service=service; }
    private boolean personal(Authentication a) { return a.getAuthorities().stream().anyMatch(x -> x.getAuthority().equals("ROLE_Admin") || x.getAuthority().equals("ROLE_Veterinario")); }
    @GetMapping
    public List<CitaResponseDto> listar(@AuthenticationPrincipal Jwt jwt,Authentication a) { return service.listar(jwt.getSubject(),personal(a)); }
    @GetMapping("/{id}")
    public CitaResponseDto obtener(@PathVariable Integer id,@AuthenticationPrincipal Jwt jwt,Authentication a) { return service.obtener(id,jwt.getSubject(),personal(a)); }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CitaResponseDto crear(@RequestBody CitaRequestDto r,@AuthenticationPrincipal Jwt jwt,Authentication a) { return service.crear(r,jwt.getSubject(),personal(a)); }
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('Admin','Veterinario')")
    public CitaResponseDto actualizar(@PathVariable Integer id,@RequestBody CitaRequestDto r,@AuthenticationPrincipal Jwt jwt,Authentication a) { return service.actualizar(id,r,jwt.getSubject(),personal(a)); }
    public record EstadoRequest(String estado) {}
    @PutMapping("/{id}/estado")
    public CitaResponseDto estado(@PathVariable Integer id,@RequestBody EstadoRequest r,@AuthenticationPrincipal Jwt jwt,Authentication a) { return service.cambiarEstado(id,r.estado(),jwt.getSubject(),personal(a)); }
}