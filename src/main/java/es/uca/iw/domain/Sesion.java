package es.uca.iw.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "sesiones")
public class Sesion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @NotBlank
    @Column(nullable = false, length = 150)
    private String nombre;

    @NotNull
    @Column(nullable = false)
    private LocalDate fecha;

    @NotNull
    @Column(nullable = false)
    private LocalTime hora;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "edicion_id", nullable = false)
    private Edicion edicion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fase_id")
    private Fase fase;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "sesion_agrupaciones",
            joinColumns = @JoinColumn(name = "sesion_id"),
            inverseJoinColumns = @JoinColumn(name = "agrupacion_id")
    )
    private List<Agrupacion> agrupaciones = new ArrayList<>();

    public Sesion() {
    }

    public Sesion(String nombre, LocalDate fecha, LocalTime hora, Edicion edicion, Fase fase) {
        this.nombre = nombre;
        this.fecha = fecha;
        this.hora = hora;
        this.edicion = edicion;
        this.fase = fase;
    }

    public Long getId() { return id; }
    public Long getVersion() { return version; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public LocalTime getHora() { return hora; }
    public void setHora(LocalTime hora) { this.hora = hora; }
    public Edicion getEdicion() { return edicion; }
    public void setEdicion(Edicion edicion) { this.edicion = edicion; }
    public Fase getFase() { return fase; }
    public void setFase(Fase fase) { this.fase = fase; }
    public List<Agrupacion> getAgrupaciones() { return agrupaciones; }
    public void setAgrupaciones(List<Agrupacion> agrupaciones) { this.agrupaciones = agrupaciones; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Sesion that)) return false;
        return id != null && Objects.equals(id, that.getId());
    }

    @Override
    public int hashCode() {
        return Sesion.class.hashCode();
    }
}