package missaomarte.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NaveTest {
    private final Limites limites = Limites.centrado(1);

    @Test
    void moveNasQuatroDirecoes() {
        Nave nave = new Nave("A-1", Posicao.ORIGEM, 3);
        nave.mover(Direcao.CIMA, limites);
        assertEquals(new Posicao(0, 1), nave.getPosicao());
        nave.mover(Direcao.DIREITA, limites);
        assertEquals(new Posicao(1, 1), nave.getPosicao());
        nave.mover(Direcao.BAIXO, limites);
        nave.mover(Direcao.ESQUERDA, limites);
        assertEquals(Posicao.ORIGEM, nave.getPosicao());
    }

    @Test
    void bordaBloqueiaMovimento() {
        Nave nave = new Nave("A-1", new Posicao(1, 1), 3);
        assertFalse(nave.mover(Direcao.CIMA, limites));
        assertFalse(nave.mover(Direcao.DIREITA, limites));
        assertEquals(new Posicao(1, 1), nave.getPosicao());
    }

    @Test
    void respeitaCapacidade() {
        Nave nave = new Nave("A-1", Posicao.ORIGEM, 1);
        assertTrue(nave.embarcar(new Professor("P", Posicao.ORIGEM)));
        assertFalse(nave.embarcar(new Engenheiro("E", Posicao.ORIGEM)));
        assertEquals(1, nave.getPassageirosABordo().size());
    }

    @Test
    void vidasNuncaFicamNegativas() {
        Nave nave = new Nave("A-1", Posicao.ORIGEM, 1);
        for (int i = 0; i < 5; i++) {
            nave.perderVida();
        }
        assertEquals(0, nave.getVidas());
        assertTrue(nave.destruida());
    }
}
