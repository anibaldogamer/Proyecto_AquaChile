package cl.aquachile.backend.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import java.util.Map;

@Entity
@Table(name = "log_estado_solicitud")
public class LogEstadoSolicitud {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_log")
    private Long idLog;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_solicitud", nullable = false)
    private SolicitudEvaluacion solicitud;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_responsable", nullable = false)
    private Responsable responsable;

    @Column(name = "estado_anterior", nullable = false, length = 30)
    private String estadoAnterior;

    @Column(name = "estado_nuevo", nullable = false, length = 30)
    private String estadoNuevo;

    @Column(name = "fecha_cambio", nullable = false)
    private OffsetDateTime fechaCambio;

    @Column(name = "comentario_evaluador", nullable = false, columnDefinition = "text")
    private String comentarioEvaluador;

    @Column(name = "estado_analisis_ia", nullable = false, length = 24)
    private String estadoAnalisisIa = "PENDIENTE";

    @Column(name = "puntuacion_ia", precision = 2, scale = 1)
    private BigDecimal puntuacionIa;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "resultado_ia", columnDefinition = "jsonb")
    private Map<String, Object> resultadoIa;

    public LogEstadoSolicitud() {
    }

    public Long getIdLog() {
        return idLog;
    }

    public void setIdLog(Long idLog) {
        this.idLog = idLog;
    }

    public SolicitudEvaluacion getSolicitud() {
        return solicitud;
    }

    public void setSolicitud(SolicitudEvaluacion solicitud) {
        this.solicitud = solicitud;
    }

    public Responsable getResponsable() {
        return responsable;
    }

    public void setResponsable(Responsable responsable) {
        this.responsable = responsable;
    }

    public String getEstadoAnterior() {
        return estadoAnterior;
    }

    public void setEstadoAnterior(String estadoAnterior) {
        this.estadoAnterior = estadoAnterior;
    }

    public String getEstadoNuevo() {
        return estadoNuevo;
    }

    public void setEstadoNuevo(String estadoNuevo) {
        this.estadoNuevo = estadoNuevo;
    }

    public OffsetDateTime getFechaCambio() {
        return fechaCambio;
    }

    public void setFechaCambio(OffsetDateTime fechaCambio) {
        this.fechaCambio = fechaCambio;
    }

    public String getComentarioEvaluador() { return comentarioEvaluador; }
    public void setComentarioEvaluador(String comentarioEvaluador) { this.comentarioEvaluador = comentarioEvaluador; }
    public String getEstadoAnalisisIa() { return estadoAnalisisIa; }
    public void setEstadoAnalisisIa(String estadoAnalisisIa) { this.estadoAnalisisIa = estadoAnalisisIa; }
    public BigDecimal getPuntuacionIa() { return puntuacionIa; }
    public void setPuntuacionIa(BigDecimal puntuacionIa) { this.puntuacionIa = puntuacionIa; }
    public Map<String, Object> getResultadoIa() { return resultadoIa; }
    public void setResultadoIa(Map<String, Object> resultadoIa) { this.resultadoIa = resultadoIa; }
}
