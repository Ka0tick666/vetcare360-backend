package com.vetcare360.backend.citas.dto;
import java.time.LocalDate;
public record CitaResponseDto(Integer id, Integer mascotaId, String mascota, String propietarioId, String propietario, LocalDate fecha, String hora, String motivo, String estado) {}