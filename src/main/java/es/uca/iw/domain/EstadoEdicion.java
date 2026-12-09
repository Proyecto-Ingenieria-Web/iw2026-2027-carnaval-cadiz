package es.uca.iw.domain;

public enum EstadoEdicion {
    PLANIFICACION("En planificación"),
    INSCRIPCION_ABIERTA("Inscripción abierta"),
    EN_CURSO("En curso"),
    FINALIZADA("Finalizada");

    private final String etiqueta;

    EstadoEdicion(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}