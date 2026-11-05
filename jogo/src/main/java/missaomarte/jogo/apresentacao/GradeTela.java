package missaomarte.jogo.apresentacao;

import missaomarte.dominio.Limites;

/** Converte coordenadas do mapa (células) em coordenadas de tela (pixels do mundo), centralizando a grade na área. */
public class GradeTela {
    private final Limites limites;
    private final float celula;
    private final float origemX;
    private final float origemY;

    public GradeTela(Limites limites, float areaX, float areaY, float areaLargura, float areaAltura) {
        this.limites = limites;
        this.celula = Math.min(areaLargura / limites.largura(), areaAltura / limites.altura());
        this.origemX = areaX + (areaLargura - celula * limites.largura()) / 2f;
        this.origemY = areaY + (areaAltura - celula * limites.altura()) / 2f;
    }

    /** Canto inferior esquerdo da célula. */
    public float telaX(float mapaX) {
        return origemX + (mapaX - limites.minX()) * celula;
    }

    public float telaY(float mapaY) {
        return origemY + (mapaY - limites.minY()) * celula;
    }

    public float getCelula() {
        return celula;
    }

    public float getLargura() {
        return celula * limites.largura();
    }

    public float getAltura() {
        return celula * limites.altura();
    }

    public float getOrigemX() {
        return origemX;
    }

    public float getOrigemY() {
        return origemY;
    }

    public Limites getLimites() {
        return limites;
    }
}
