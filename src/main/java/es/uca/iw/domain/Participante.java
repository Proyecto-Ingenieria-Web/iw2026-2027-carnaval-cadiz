package es.uca.iw.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Objects;

@Entity
@Table(name = "participantes")
public class Participante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Datos públicos (RN-05)
    @NotBlank
    @Column(nullable = false, length = 80)
    private String nombre;

    @NotBlank
    @Column(nullable = false, length = 120)
    private String apellidos;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RolParticipante rol;

    // Datos privados (solo visibles para Secretaría / Representante legal)
    @Column(length = 20)
    private String dni;

    @Column(length = 120)
    private String email;

    @Column(length = 20)
    private String telefono;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agrupacion_id", nullable = false)
    private Agrupacion agrupacion;

    public Participante() {
    }

    public Participante(String nombre, String apellidos, RolParticipante rol) {
        this.nombre = nombre;
        this.apellidos = apellidos;
        this.rol = rol;
    }

    public String getNombreCompletoPublico() {
        return nombre + " " + apellidos;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }
    public RolParticipante getRol() { return rol; }
    public void setRol(RolParticipante rol) { this.rol = rol; }
    public String getDni() { return dni; }
    public void setDni(String dni) { this.dni = dni; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public Agrupacion getAgrupacion() { return agrupacion; }
    public void setAgrupacion(Agrupacion agrupacion) { this.agrupacion = agrupacion; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Participante that)) return false;
        return id != null && Objects.equals(id, that.getId());
    }

    @Override
    public int hashCode() {
        return Participante.class.hashCode();
    }
}