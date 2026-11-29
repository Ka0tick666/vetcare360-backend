package com.vetcare360.backend.citas.dto;
import java.time.LocalDate;
public record CitaRequestDto(Integer mascotaId, LocalDate fecha, String hora, String motivo, String estado) {}