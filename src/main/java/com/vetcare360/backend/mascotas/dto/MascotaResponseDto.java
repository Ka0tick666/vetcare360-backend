package com.vetcare360.backend.mascotas.dto;

public record MascotaResponseDto(
        Integer id,
        String nombre,
        String especie,
        String raza,
        Integer edad,
        String propietario,
        String propietarioId
) {
}