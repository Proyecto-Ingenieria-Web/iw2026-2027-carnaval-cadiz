package es.uca.iw.domain;

public enum Premio {
    PRIMERO("Primer premio"),
    SEGUNDO("Segundo premio"),
    TERCERO("Tercer premio"),
    CUARTO("Cuarto premio"),
    ACCESIT("Accésit");

    private final String etiqueta;

    Premio(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
