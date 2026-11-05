package missaomarte.dominio;

/** Coordenada imutável no mapa. O eixo Y cresce para cima (comando "w"). */
public record Posicao(int x, int y) {

    public static final Posicao ORIGEM = new Posicao(0, 0);

    public Posicao deslocar(int dx, int dy) {
        return new Posicao(x + dx, y + dy);
    }
}
