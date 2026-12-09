package es.uca.iw.domain;

public enum EstadoInscripcion {
    BORRADOR("Borrador"),
    PENDIENTE_REVISION("Pendiente de revisión"),
    ADMITIDA("Admitida"),
    RECHAZADA("Rechazada");

    private final String etiqueta;

    EstadoInscripcion(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}