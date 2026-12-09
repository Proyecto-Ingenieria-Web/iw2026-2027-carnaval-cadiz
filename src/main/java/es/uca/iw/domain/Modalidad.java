package es.uca.iw.domain;

public enum Modalidad {
    CHIRIGOTA("Chirigota", 7, 12),
    COMPARSA("Comparsa", 10, 15),
    CORO("Coro", 18, 45),
    CUARTETO("Cuarteto", 3, 5);

    private final String etiqueta;
    private final int minComponentes;
    private final int maxComponentes;

    Modalidad(String etiqueta, int minComponentes, int maxComponentes) {
        this.etiqueta = etiqueta;
        this.minComponentes = minComponentes;
        this.maxComponentes = maxComponentes;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public int getMinComponentes() {
        return minComponentes;
    }

    public int getMaxComponentes() {
        return maxComponentes;
    }
}