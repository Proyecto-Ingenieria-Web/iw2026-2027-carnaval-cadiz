package es.uca.iw.domain;

public enum Categoria {
    ADULTOS("Adultos"),
    JUVENILES("Juveniles"),
    INFANTILES("Infantiles");

    private final String etiqueta;

    Categoria(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}