package com.vetcare360.backend.mascotas.repository;

import com.vetcare360.backend.mascotas.entity.MascotaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MascotaRepository
        extends JpaRepository<MascotaEntity, Integer> {

    List<MascotaEntity> findAllByOrderByIdAsc();

    List<MascotaEntity>
        findByPropietarioIdOrderByIdAsc(String propietarioId);

    Optional<MascotaEntity>
        findByIdAndPropietarioId(
            Integer id,
            String propietarioId
        );
}