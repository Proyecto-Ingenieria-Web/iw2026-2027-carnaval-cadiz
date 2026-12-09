package es.uca.iw.domain;

public enum RolParticipante {
    COMPONENTE("Componente", true),
    AUTOR_LETRA("Autor/a de letra", false),
    AUTOR_MUSICA("Autor/a de música", false),
    AUTOR_LETRA_Y_MUSICA("Autor/a de letra y música", false),
    DIRECTOR("Director/a", true),
    REPRESENTANTE_LEGAL("Representante legal", false);

    private final String etiqueta;
    private final boolean cuentaEnEscena;

    RolParticipante(String etiqueta, boolean cuentaEnEscena) {
        this.etiqueta = etiqueta;
        this.cuentaEnEscena = cuentaEnEscena;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public boolean isCuentaEnEscena() {
        return cuentaEnEscena;
    }
}