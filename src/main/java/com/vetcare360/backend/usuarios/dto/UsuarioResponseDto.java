package com.vetcare360.backend.usuarios.dto;

public record UsuarioResponseDto(
        String id, String email, String nombre,
        String rol, String estado, boolean habilitado) {}