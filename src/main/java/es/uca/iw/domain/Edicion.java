package es.uca.iw.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "ediciones")
public class Edicion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(nullable = false, unique = true)
    private Integer anio;

    @NotBlank
    @Column(nullable = false, length = 100)
    private String nombre;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EstadoEdicion estado = EstadoEdicion.PLANIFICACION;

    private LocalDate fechaInicioInscripcion;
    private LocalDate fechaFinInscripcion;

    @OneToMany(mappedBy = "edicion", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orden ASC")
    private List<Fase> fases = new ArrayList<>();

    public Edicion() {
    }

    public Edicion(Integer anio, String nombre) {
        this.anio = anio;
        this.nombre = nombre;
    }

    public void addFase(Fase fase) {
        fases.add(fase);
        fase.setEdicion(this);
    }

    public void removeFase(Fase fase) {
        fases.remove(fase);
        fase.setEdicion(null);
    }

    public boolean esEditablePorRepresentantes() {
        return this.estado == EstadoEdicion.INSCRIPCION_ABIERTA;
    }

    public Long getId() { return id; }
    public Integer getAnio() { return anio; }
    public void setAnio(Integer anio) { this.anio = anio; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public EstadoEdicion getEstado() { return estado; }
    public void setEstado(EstadoEdicion estado) { this.estado = estado; }
    public LocalDate getFechaInicioInscripcion() { return fechaInicioInscripcion; }
    public void setFechaInicioInscripcion(LocalDate fechaInicioInscripcion) { this.fechaInicioInscripcion = fechaInicioInscripcion; }
    public LocalDate getFechaFinInscripcion() { return fechaFinInscripcion; }
    public void setFechaFinInscripcion(LocalDate fechaFinInscripcion) { this.fechaFinInscripcion = fechaFinInscripcion; }
    public List<Fase> getFases() { return fases; }
    public void setFases(List<Fase> fases) { this.fases = fases; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Edicion edicion)) return false;
        return id != null && Objects.equals(id, edicion.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}