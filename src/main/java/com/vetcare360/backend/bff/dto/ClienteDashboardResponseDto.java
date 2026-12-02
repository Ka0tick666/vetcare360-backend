package com.vetcare360.backend.bff.dto;

import com.vetcare360.backend.mascotas.dto.MascotaResponseDto;
import com.vetcare360.backend.citas.dto.CitaResponseDto;
import com.vetcare360.backend.compras.dto.CompraResponseDto;
import java.util.List;

public record ClienteDashboardResponseDto(
    List<MascotaResponseDto> mascotas,
    List<CitaResponseDto> citas,
    List<CompraResponseDto> compras
) {}
