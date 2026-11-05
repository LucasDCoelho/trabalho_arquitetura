package missaomarte.dominio;

/** Área jogável, inclusiva nas quatro bordas. */
public record Limites(int minX, int maxX, int minY, int maxY) {

    public Limites {
        if (minX > maxX || minY > maxY) {
            throw new IllegalArgumentException("Limites inválidos");
        }
    }

    /** Mapa quadrado centrado na origem: raio 5 gera de -5 a 5 nos dois eixos. */
    public static Limites centrado(int raio) {
        if (raio <= 0) {
            throw new IllegalArgumentException("O raio do mapa deve ser positivo");
        }
        return new Limites(-raio, raio, -raio, raio);
    }

    public boolean contem(Posicao p) {
        return p.x() >= minX && p.x() <= maxX && p.y() >= minY && p.y() <= maxY;
    }

    public int largura() {
        return maxX - minX + 1;
    }

    public int altura() {
        return maxY - minY + 1;
    }

    public int totalCelulas() {
        return largura() * altura();
    }
}
