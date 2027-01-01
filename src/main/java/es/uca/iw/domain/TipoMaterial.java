package es.uca.iw.domain;

public enum TipoMaterial {
    LETRA("Letra"),
    AUDIO("Audio"),
    VIDEO("Vídeo"),
    OTRO("Otro");

    private final String etiqueta;

    TipoMaterial(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
