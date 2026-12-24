package es.uca.iw.domain;

public enum RolUsuario {
    SECRETARIA("Secretaría"),
    REPRESENTANTE("Representante Legal"),
    JURADO("Jurado");

    private final String etiqueta;

    RolUsuario(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}