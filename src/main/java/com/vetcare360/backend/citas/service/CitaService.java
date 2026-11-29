package com.vetcare360.backend.citas.service;
import com.vetcare360.backend.citas.dto.*;
import com.vetcare360.backend.citas.entity.CitaEntity;
import com.vetcare360.backend.citas.repository.CitaRepository;
import com.vetcare360.backend.mascotas.service.MascotaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
@Service
@Transactional
public class CitaService {
    private final CitaRepository repo;
    private final MascotaService mascotas;
    public CitaService(CitaRepository repo, MascotaService mascotas) { this.repo=repo; this.mascotas=mascotas; }
    @Transactional(readOnly=true)
    public List<CitaResponseDto> listar(String sub, boolean personal) {
        return (personal ? repo.findAllByOrderByFechaAscIdAsc() : repo.findByPropietarioIdOrderByFechaAscIdAsc(sub)).stream().map(this::dto).toList();
    }
    private CitaEntity buscar(Integer id,String sub,boolean personal) {
        return (personal ? repo.findById(id) : repo.findByIdAndPropietarioId(id,sub)).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Cita no encontrada"));
    }
    @Transactional(readOnly=true)
    public CitaResponseDto obtener(Integer id,String sub,boolean personal) { return dto(buscar(id,sub,personal)); }
    public CitaResponseDto crear(CitaRequestDto r,String sub,boolean personal) {
        CitaEntity c=new CitaEntity();
        datos(c,r,sub,personal);
        c.setEstado("Pendiente");
        return dto(repo.save(c));
    }
    public CitaResponseDto actualizar(Integer id,CitaRequestDto r,String sub,boolean personal) {
        if(!personal) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        CitaEntity c=buscar(id,sub,true);
        if(!Set.of("Pendiente","Confirmada").contains(c.getEstado())) throw new ResponseStatusException(HttpStatus.CONFLICT,"Cita cerrada");
        datos(c,r,sub,true);
        return dto(repo.save(c));
    }
    public CitaResponseDto cambiarEstado(Integer id,String estado,String sub,boolean personal) {
        CitaEntity c=buscar(id,sub,personal);
        if(estado==null || !Set.of("Confirmada","Cancelada","Finalizada").contains(estado)) throw error("Estado invalido");
        if(!personal && !estado.equals("Cancelada")) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if(estado.equals(c.getEstado())) return dto(c);
        boolean permitido = ("Pendiente".equals(c.getEstado()) && Set.of("Confirmada","Cancelada").contains(estado)) || ("Confirmada".equals(c.getEstado()) && Set.of("Finalizada","Cancelada").contains(estado));
        if(!permitido) throw new ResponseStatusException(HttpStatus.CONFLICT,"Transicion no permitida");
        c.setEstado(estado);
        return dto(repo.save(c));
    }
    private void datos(CitaEntity c,CitaRequestDto r,String sub,boolean personal) {
        if(r==null || r.mascotaId()==null || r.fecha()==null || r.hora()==null || r.motivo()==null || r.motivo().isBlank() || r.motivo().length()>255) throw error("Datos de cita invalidos");
        LocalTime hora;
        try { hora=LocalTime.parse(r.hora(),DateTimeFormatter.ofPattern("HH:mm")); } catch(Exception e) { throw error("Hora debe tener formato HH:mm"); }
        if(LocalDateTime.of(r.fecha(),hora).isBefore(LocalDateTime.now(ZoneId.of("America/Santiago")))) throw error("La cita debe ser futura");
        var m=mascotas.obtener(r.mascotaId(),sub,personal);
        c.setMascotaId(m.id()); c.setMascota(m.nombre()); c.setPropietarioId(m.propietarioId()); c.setPropietario(m.propietario());
        c.setFecha(r.fecha()); c.setHora(hora.format(DateTimeFormatter.ofPattern("HH:mm"))); c.setMotivo(r.motivo().trim());
    }
    private ResponseStatusException error(String mensaje) { return new ResponseStatusException(HttpStatus.BAD_REQUEST,mensaje); }
    private CitaResponseDto dto(CitaEntity c) { return new CitaResponseDto(c.getId(), c.getMascotaId(), c.getMascota(), c.getPropietarioId(), c.getPropietario(), c.getFecha(), c.getHora(), c.getMotivo(), c.getEstado()); }
}