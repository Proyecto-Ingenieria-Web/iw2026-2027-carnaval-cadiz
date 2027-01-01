package es.uca.iw.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "agrupaciones", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"edicion_id", "categoria", "modalidad", "nombre"})
})
public class Agrupacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @NotBlank
    @Column(nullable = false, length = 150)
    private String nombre;

    @NotBlank
    @Column(nullable = false, length = 100)
    private String localidad;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Categoria categoria;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Modalidad modalidad;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EstadoInscripcion estado = EstadoInscripcion.BORRADOR;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "edicion_id", nullable = false)
    private Edicion edicion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pena_id")
    private Pena pena;

    // Usuario que gestiona la inscripción; nulo si la dio de alta Secretaría
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "representante_id")
    private Usuario representante;

    private Integer ordenActuacion;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Premio premio;

    // Catalogada por Secretaría en una edición antigua, sin pasar por la inscripción.
    // Sus datos pueden estar incompletos, así que no se le exigen los límites de RN-06.
    @Column(nullable = false)
    private boolean historica = false;

    @OneToMany(mappedBy = "agrupacion", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Participante> participantes = new ArrayList<>();

    public Agrupacion() {
    }

    public Agrupacion(String nombre, String localidad, Categoria categoria, Modalidad modalidad, Edicion edicion) {
        this.nombre = nombre;
        this.localidad = localidad;
        this.categoria = categoria;
        this.modalidad = modalidad;
        this.edicion = edicion;
    }

    public void addParticipante(Participante participante) {
        participantes.add(participante);
        participante.setAgrupacion(this);
    }

    public void removeParticipante(Participante participante) {
        participantes.remove(participante);
        participante.setAgrupacion(null);
    }

    public long contarComponentesEnEscena() {
        return participantes.stream()
                .filter(p -> p.getRol().isCuentaEnEscena())
                .count();
    }

    public boolean cumpleLimitesModalidad() {
        if (modalidad == null) return false;
        long total = contarComponentesEnEscena();
        return total >= modalidad.getMinComponentes() && total <= modalidad.getMaxComponentes();
    }

    public Long getId() { return id; }
    public Long getVersion() { return version; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getLocalidad() { return localidad; }
    public void setLocalidad(String localidad) { this.localidad = localidad; }
    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }
    public Modalidad getModalidad() { return modalidad; }
    public void setModalidad(Modalidad modalidad) { this.modalidad = modalidad; }
    public EstadoInscripcion getEstado() { return estado; }
    public void setEstado(EstadoInscripcion estado) { this.estado = estado; }
    public Edicion getEdicion() { return edicion; }
    public void setEdicion(Edicion edicion) { this.edicion = edicion; }
    public Pena getPena() { return pena; }
    public void setPena(Pena pena) { this.pena = pena; }
    public Usuario getRepresentante() { return representante; }
    public void setRepresentante(Usuario representante) { this.representante = representante; }
    public Premio getPremio() { return premio; }
    public void setPremio(Premio premio) { this.premio = premio; }
    public boolean isHistorica() { return historica; }
    public void setHistorica(boolean historica) { this.historica = historica; }
    public Integer getOrdenActuacion() { return ordenActuacion; }
    public void setOrdenActuacion(Integer ordenActuacion) { this.ordenActuacion = ordenActuacion; }
    public List<Participante> getParticipantes() { return participantes; }
    public void setParticipantes(List<Participante> participantes) { this.participantes = participantes; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Agrupacion that)) return false;
        return id != null && Objects.equals(id, that.getId());
    }

    @Override
    public int hashCode() {
        return Agrupacion.class.hashCode();
    }
}