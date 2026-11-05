package missaomarte.jogo.apresentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class InterpoladorTest {

    @Test
    void chegaAoAlvoAoFimDaDuracao() {
        Interpolador i = new Interpolador(0.1f, 0, 0);
        i.irPara(1, 0);
        assertTrue(i.emMovimento());
        i.atualizar(0.05f);
        assertTrue(i.getX() > 0 && i.getX() < 1);
        i.atualizar(0.2f);
        assertEquals(1f, i.getX(), 1e-6);
        assertFalse(i.emMovimento());
    }

    @Test
    void novoAlvoNoMeioDoCaminhoParteDaPosicaoAtual() {
        Interpolador i = new Interpolador(0.1f, 0, 0);
        i.irPara(1, 0);
        i.atualizar(0.05f);
        float meio = i.getX();
        i.irPara(1, 1);
        assertEquals(meio, i.getX(), 1e-6);
    }
}
