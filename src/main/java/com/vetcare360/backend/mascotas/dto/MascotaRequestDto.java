package com.vetcare360.backend.mascotas.dto;

public record MascotaRequestDto(
        String nombre,
        String especie,
        String raza,
        Integer edad,
        String propietario,
        String propietarioId
) {
}