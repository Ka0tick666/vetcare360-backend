package com.vetcare360.backend.citas.repository;
import com.vetcare360.backend.citas.entity.CitaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface CitaRepository extends JpaRepository<CitaEntity,Integer> {
    List<CitaEntity> findAllByOrderByFechaAscIdAsc();
    List<CitaEntity> findByPropietarioIdOrderByFechaAscIdAsc(String propietarioId);
    Optional<CitaEntity> findByIdAndPropietarioId(Integer id,String propietarioId);
}