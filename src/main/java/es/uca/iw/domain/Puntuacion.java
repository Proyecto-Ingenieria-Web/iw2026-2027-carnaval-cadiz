package es.uca.iw.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.persistence.FetchType;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "puntuaciones", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"agrupacion_id", "fase_id", "jurado_username"})
})
public class Puntuacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agrupacion_id", nullable = false)
    private Agrupacion agrupacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fase_id", nullable = false)
    private Fase fase;

    @NotNull
    @Column(name = "jurado_username", nullable = false, length = 80)
    private String juradoUsername;

    @DecimalMin("0.0") @DecimalMax("100.0")
    @Column(nullable = false)
    private double presentacion = 0.0;

    @DecimalMin("0.0") @DecimalMax("100.0")
    @Column(nullable = false)
    private double pasodobles = 0.0;

    @DecimalMin("0.0") @DecimalMax("100.0")
    @Column(nullable = false)
    private double cuples = 0.0;

    @DecimalMin("0.0") @DecimalMax("100.0")
    @Column(nullable = false)
    private double popurri = 0.0;

    @DecimalMin("0.0") @DecimalMax("100.0")
    @Column(nullable = false)
    private double tipo = 0.0;

    @Column(length = 500)
    private String observaciones;

    @Column(nullable = false)
    private boolean publicada = false;

    @Column(nullable = false)
    private LocalDateTime fechaActualizacion = LocalDateTime.now();

    public Puntuacion() {
    }

    public Puntuacion(Agrupacion agrupacion, Fase fase, String juradoUsername) {
        this.agrupacion = agrupacion;
        this.fase = fase;
        this.juradoUsername = juradoUsername;
    }

    public double getTotal() {
        return Math.round((presentacion + pasodobles + cuples + popurri + tipo) * 100.0) / 100.0;
    }

    public Long getId() { return id; }
    public Long getVersion() { return version; }
    public Agrupacion getAgrupacion() { return agrupacion; }
    public void setAgrupacion(Agrupacion agrupacion) { this.agrupacion = agrupacion; }
    public Fase getFase() { return fase; }
    public void setFase(Fase fase) { this.fase = fase; }
    public String getJuradoUsername() { return juradoUsername; }
    public void setJuradoUsername(String juradoUsername) { this.juradoUsername = juradoUsername; }
    public double getPresentacion() { return presentacion; }
    public void setPresentacion(double presentacion) { this.presentacion = presentacion; }
    public double getPasodobles() { return pasodobles; }
    public void setPasodobles(double pasodobles) { this.pasodobles = pasodobles; }
    public double getCuples() { return cuples; }
    public void setCuples(double cuples) { this.cuples = cuples; }
    public double getPopurri() { return popurri; }
    public void setPopurri(double popurri) { this.popurri = popurri; }
    public double getTipo() { return tipo; }
    public void setTipo(double tipo) { this.tipo = tipo; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public boolean isPublicada() { return publicada; }
    public void setPublicada(boolean publicada) { this.publicada = publicada; }
    public LocalDateTime getFechaActualizacion() { return fechaActualizacion; }
    public void setFechaActualizacion(LocalDateTime fechaActualizacion) { this.fechaActualizacion = fechaActualizacion; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Puntuacion that)) return false;
        return id != null && Objects.equals(id, that.getId());
    }

    @Override
    public int hashCode() {
        return Puntuacion.class.hashCode();
    }
}