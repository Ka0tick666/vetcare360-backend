package com.vetcare360.backend.usuarios.controller;

import com.vetcare360.backend.usuarios.dto.UsuarioResponseDto;
import com.vetcare360.backend.usuarios.service.UsuarioService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api")
public class UsuarioController {
    private final UsuarioService service;
    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @GetMapping("/admin/usuarios")
    @PreAuthorize("hasRole('Admin')")
    public List<UsuarioResponseDto> listar() {
        return service.listar();
    }

    @GetMapping("/veterinario/clientes")
    @PreAuthorize("hasAnyRole('Admin','Veterinario')")
    public List<UsuarioResponseDto> clientes() {
        return service.listarClientes();
    }
}