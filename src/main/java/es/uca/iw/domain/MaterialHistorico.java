package es.uca.iw.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.util.Objects;

/** Pieza del repertorio de una agrupación: una letra o un enlace a contenido externo (RN-10). */
@Entity
@Table(name = "materiales_historicos")
public class MaterialHistorico {

    public static final int MAX_TITULO = 150;
    public static final int MAX_TEXTO = 10000;
    public static final int MAX_ENLACE = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agrupacion_id", nullable = false)
    private Agrupacion agrupacion;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoMaterial tipo;

    @NotBlank
    @Column(nullable = false, length = MAX_TITULO)
    private String titulo;

    @Column(length = MAX_TEXTO)
    private String texto;

    @Column(length = MAX_ENLACE)
    private String enlace;

    protected MaterialHistorico() {
    }

    public MaterialHistorico(Agrupacion agrupacion, TipoMaterial tipo, String titulo, String texto, String enlace) {
        if (tipo == null || titulo == null || titulo.isBlank()) {
            throw new IllegalStateException("El tipo y el título son obligatorios.");
        }
        this.agrupacion = agrupacion;
        this.tipo = tipo;
        this.titulo = titulo.trim();
        this.texto = normalizar(texto);
        this.enlace = normalizar(enlace);
        if (this.texto == null && this.enlace == null) {
            throw new IllegalStateException("Indica el texto o un enlace.");
        }
        if (this.titulo.length() > MAX_TITULO
                || this.texto != null && this.texto.length() > MAX_TEXTO
                || this.enlace != null && this.enlace.length() > MAX_ENLACE) {
            throw new IllegalStateException("Algún campo supera la longitud permitida.");
        }
        if (this.enlace != null && !esEnlaceWeb(this.enlace)) {
            throw new IllegalStateException("El enlace debe ser una dirección web que empiece por http:// o https://.");
        }
    }

    private static String normalizar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    // Solo http(s): un enlace «javascript:» ejecutaría código en el navegador de quien lo pulsara
    private static boolean esEnlaceWeb(String valor) {
        try {
            URI uri = URI.create(valor);
            return uri.getHost() != null
                    && ("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    public Long getId() { return id; }
    public Agrupacion getAgrupacion() { return agrupacion; }
    public TipoMaterial getTipo() { return tipo; }
    public String getTitulo() { return titulo; }
    public String getTexto() { return texto; }
    public String getEnlace() { return enlace; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MaterialHistorico that)) return false;
        return id != null && Objects.equals(id, that.getId());
    }

    @Override
    public int hashCode() {
        return MaterialHistorico.class.hashCode();
    }
}
