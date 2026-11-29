package com.vetcare360.backend.mascotas.service;

import com.vetcare360.backend.mascotas.dto.MascotaRequestDto;
import com.vetcare360.backend.mascotas.dto.MascotaResponseDto;
import com.vetcare360.backend.mascotas.entity.MascotaEntity;
import com.vetcare360.backend.mascotas.repository.MascotaRepository;

import com.vetcare360.backend.usuarios.service.UsuarioService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class MascotaService {

    private final MascotaRepository repository;

    private final UsuarioService usuarios;

    public MascotaService(MascotaRepository repository, UsuarioService usuarios) {
        this.repository = repository;
        this.usuarios = usuarios;
    }

    @Transactional(readOnly = true)
    public List<MascotaResponseDto> listar(
            String usuarioId, boolean personal) {

        validarUsuario(usuarioId);
        List<MascotaEntity> mascotas = personal
                ? repository.findAllByOrderByIdAsc()
                : repository.findByPropietarioIdOrderByIdAsc(usuarioId);

        return mascotas.stream()
                .map(this::convertir)
                .toList();
    }

    @Transactional(readOnly = true)
    public MascotaResponseDto obtener(
            Integer id, String usuarioId, boolean personal) {

        return convertir(buscar(id, usuarioId, personal));
    }

    public MascotaResponseDto crear(
            MascotaRequestDto request,
            String usuarioId,
            boolean personal) {

        validarUsuario(usuarioId);
        validar(request);

        MascotaEntity mascota = new MascotaEntity();

        actualizarDatos(mascota, request);

        String propietarioId = personal
                ? request.propietarioId()
                : usuarioId;

        if (propietarioId == null || propietarioId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe indicar un propietario"
            );
        }

        var cliente = usuarios.validarCliente(propietarioId);
        mascota.setPropietarioId(cliente.id());
        mascota.setPropietario(cliente.nombre());

        return convertir(repository.save(mascota));
    }

    public MascotaResponseDto actualizar(
            Integer id,
            MascotaRequestDto request,
            String usuarioId,
            boolean personal) {

        validarUsuario(usuarioId);
        validar(request);

        MascotaEntity mascota = buscar(
                id, usuarioId, personal
        );

        actualizarDatos(mascota, request);

        // El propietario original se conserva.
        // No se permite transferir mascotas mediante este endpoint.

        return convertir(repository.save(mascota));
    }

    public void eliminar(Integer id) {

        MascotaEntity mascota = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Mascota no encontrada"
                ));

        try {
            repository.delete(mascota);
            repository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede eliminar una mascota con registros asociados", e);
        }
    }

    private MascotaEntity buscar(
            Integer id, String usuarioId, boolean personal) {

        validarUsuario(usuarioId);
        return (personal
                ? repository.findById(id)
                : repository.findByIdAndPropietarioId(id, usuarioId))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Mascota no encontrada"
                ));
    }

    private void actualizarDatos(
            MascotaEntity mascota,
            MascotaRequestDto request) {

        mascota.setNombre(request.nombre().trim());
        mascota.setEspecie(request.especie().trim());

        mascota.setRaza(
                request.raza() == null
                        ? null
                        : request.raza().trim()
        );

        mascota.setEdad(request.edad());
    }

    private void validarUsuario(String usuarioId) {
        if (usuarioId == null || usuarioId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no identificado");
        }
    }

    private void validar(MascotaRequestDto request) {

        if (request == null || request.nombre() == null
                || request.nombre().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre es obligatorio"
            );
        }

        if (request.especie() == null
                || request.especie().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La especie es obligatoria"
            );
        }

        if (request.edad() != null && request.edad() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La edad no puede ser negativa"
            );
        }
    }

    private MascotaResponseDto convertir(MascotaEntity mascota) {

        return new MascotaResponseDto(
                mascota.getId(),
                mascota.getNombre(),
                mascota.getEspecie(),
                mascota.getRaza(),
                mascota.getEdad(),
                mascota.getPropietario(),
                mascota.getPropietarioId()
        );
    }
}