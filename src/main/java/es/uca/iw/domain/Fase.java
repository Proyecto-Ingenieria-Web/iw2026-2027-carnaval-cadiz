package es.uca.iw.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Objects;

@Entity
@Table(name = "fases", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"edicion_id", "categoria", "orden"})
})
public class Fase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, length = 80)
    private String nombre;

    @NotNull
    @Min(1)
    @Column(nullable = false)
    private Integer orden;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Categoria categoria;

    @Column(nullable = false)
    private boolean conCriba = true;

    @Column(nullable = false)
    private boolean cerrada = false;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "edicion_id", nullable = false)
    private Edicion edicion;

    public Fase() {
    }

    public Fase(String nombre, Integer orden, Categoria categoria, boolean conCriba) {
        this.nombre = nombre;
        this.orden = orden;
        this.categoria = categoria;
        this.conCriba = conCriba;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public Integer getOrden() { return orden; }
    public void setOrden(Integer orden) { this.orden = orden; }
    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }
    public boolean isConCriba() { return conCriba; }
    public void setConCriba(boolean conCriba) { this.conCriba = conCriba; }
    public boolean isCerrada() { return cerrada; }
    public void setCerrada(boolean cerrada) { this.cerrada = cerrada; }
    public Edicion getEdicion() { return edicion; }
    public void setEdicion(Edicion edicion) { this.edicion = edicion; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Fase fase)) return false;
        return id != null && Objects.equals(id, fase.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}