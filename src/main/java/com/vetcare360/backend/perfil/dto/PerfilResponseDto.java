package com.vetcare360.backend.perfil.dto;
public record PerfilResponseDto(String nombre, String email, String telefono,
                                boolean telefonoVerificado, boolean verificacionPendiente) {}