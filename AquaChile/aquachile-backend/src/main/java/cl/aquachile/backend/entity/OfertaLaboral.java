package cl.aquachile.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "oferta_laboral")
public class OfertaLaboral {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_oferta")
    private Long idOferta;

    @Column(name = "cargo", nullable = false, length = 150)
    private String cargo;

    @Column(name = "familia_cargo", nullable = false, length = 120)
    private String familiaCargo;

    @Column(name = "ubicacion", nullable = false, length = 150)
    private String ubicacion;

    @Column(name = "modalidad", nullable = false, length = 20)
    private String modalidad;

    @Column(name = "fecha_publicacion", nullable = false)
    private LocalDate fechaPublicacion;

    @Column(name = "cupos", nullable = false)
    private Integer cupos;

    @Column(name = "descripcion", nullable = false, columnDefinition = "text")
    private String descripcion;

    @Column(name = "funciones", nullable = false, columnDefinition = "text")
    private String funciones;

    @Column(name = "requisitos", nullable = false, columnDefinition = "text")
    private String requisitos;

    @Column(name = "beneficios", nullable = false, columnDefinition = "text")
    private String beneficios;

    @Column(name = "renta_minima", precision = 12, scale = 2)
    private BigDecimal rentaMinima;

    @Column(name = "renta_maxima", precision = 12, scale = 2)
    private BigDecimal rentaMaxima;

    @Column(name = "publicada", nullable = false)
    private boolean publicada;

    public Long getIdOferta() { return idOferta; }
    public void setIdOferta(Long idOferta) { this.idOferta = idOferta; }
    public String getCargo() { return cargo; }
    public void setCargo(String cargo) { this.cargo = cargo; }
    public String getFamiliaCargo() { return familiaCargo; }
    public void setFamiliaCargo(String familiaCargo) { this.familiaCargo = familiaCargo; }
    public String getUbicacion() { return ubicacion; }
    public void setUbicacion(String ubicacion) { this.ubicacion = ubicacion; }
    public String getModalidad() { return modalidad; }
    public void setModalidad(String modalidad) { this.modalidad = modalidad; }
    public LocalDate getFechaPublicacion() { return fechaPublicacion; }
    public void setFechaPublicacion(LocalDate fechaPublicacion) { this.fechaPublicacion = fechaPublicacion; }
    public Integer getCupos() { return cupos; }
    public void setCupos(Integer cupos) { this.cupos = cupos; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getFunciones() { return funciones; }
    public void setFunciones(String funciones) { this.funciones = funciones; }
    public String getRequisitos() { return requisitos; }
    public void setRequisitos(String requisitos) { this.requisitos = requisitos; }
    public String getBeneficios() { return beneficios; }
    public void setBeneficios(String beneficios) { this.beneficios = beneficios; }
    public BigDecimal getRentaMinima() { return rentaMinima; }
    public void setRentaMinima(BigDecimal rentaMinima) { this.rentaMinima = rentaMinima; }
    public BigDecimal getRentaMaxima() { return rentaMaxima; }
    public void setRentaMaxima(BigDecimal rentaMaxima) { this.rentaMaxima = rentaMaxima; }
    public boolean isPublicada() { return publicada; }
    public void setPublicada(boolean publicada) { this.publicada = publicada; }
}
