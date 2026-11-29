package com.vetcare360.backend.citas.entity;
import jakarta.persistence.*;
import java.time.LocalDate;
@Entity
@Table(name="citas")
public class CitaEntity {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Integer id;
    @Column(name="mascota_id", nullable=false)
    private Integer mascotaId;
    private String mascota;
    @Column(name="propietario_id", nullable=false)
    private String propietarioId;
    private String propietario;
    private LocalDate fecha;
    private String hora;
    private String motivo;
    private String estado;
    public Integer getId() { return id; }
    public void setId(Integer value) { this.id=value; }
    public Integer getMascotaId() { return mascotaId; }
    public void setMascotaId(Integer value) { this.mascotaId=value; }
    public String getMascota() { return mascota; }
    public void setMascota(String value) { this.mascota=value; }
    public String getPropietarioId() { return propietarioId; }
    public void setPropietarioId(String value) { this.propietarioId=value; }
    public String getPropietario() { return propietario; }
    public void setPropietario(String value) { this.propietario=value; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate value) { this.fecha=value; }
    public String getHora() { return hora; }
    public void setHora(String value) { this.hora=value; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String value) { this.motivo=value; }
    public String getEstado() { return estado; }
    public void setEstado(String value) { this.estado=value; }
}