package missaomarte.jogo.apresentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import missaomarte.dominio.Direcao;
import org.junit.jupiter.api.Test;

class AtitudeNaveTest {
    private static final float DELTA = 1e-3f;

    @Test
    void rumoDeCadaDirecao() {
        assertEquals(0f, AtitudeNave.rumoDe(0, 1), DELTA);
        assertEquals(90f, AtitudeNave.rumoDe(-1, 0), DELTA);
        assertEquals(-90f, AtitudeNave.rumoDe(1, 0), DELTA);
        assertEquals(180f, AtitudeNave.rumoDe(0, -1), DELTA);
    }

    @Test
    void diferencaPeloCaminhoMaisCurto() {
        assertEquals(20f, AtitudeNave.diferenca(-170f, 170f), DELTA);
        assertEquals(-20f, AtitudeNave.diferenca(170f, -170f), DELTA);
        assertEquals(180f, AtitudeNave.diferenca(180f, 0f), DELTA);
    }

    @Test
    void comecaApontandoParaCimaSemInclinar() {
        AtitudeNave atitude = new AtitudeNave();
        assertEquals(0f, atitude.getRumo(), DELTA);
        assertEquals(0f, atitude.getInclinacao(), DELTA);
    }

    @Test
    void giraAosPoucosInclinaEChega() {
        AtitudeNave atitude = new AtitudeNave();
        atitude.apontarPara(Direcao.ESQUERDA);
        atitude.atualizar(0.05f);
        assertTrue(atitude.getRumo() > 0 && atitude.getRumo() < 90f, "girando para a esquerda");
        assertTrue(atitude.getInclinacao() > 0, "inclina para o lado da curva");
        assertTrue(atitude.getInclinacao() <= AtitudeNave.INCLINACAO_MAXIMA);

        atitude.atualizar(1f);
        assertEquals(90f, atitude.getRumo(), DELTA);
        assertEquals(0f, atitude.getInclinacao(), DELTA, "endireita ao terminar a curva");
    }

    @Test
    void giraParaADireitaComInclinacaoNegativa() {
        AtitudeNave atitude = new AtitudeNave();
        atitude.apontarPara(Direcao.DIREITA);
        atitude.atualizar(0.05f);
        assertTrue(atitude.getRumo() < 0);
        assertTrue(atitude.getInclinacao() < 0);
    }

    @Test
    void daVoltaPeloLadoMaisCurtoPassandoPor180() {
        AtitudeNave atitude = new AtitudeNave();
        atitude.apontarPara(Direcao.ESQUERDA);
        atitude.atualizar(1f);
        atitude.apontarPara(Direcao.BAIXO);
        atitude.atualizar(0.05f);
        assertTrue(atitude.getRumo() > 90f, "de 90 vai para 180 aumentando, não voltando por 0");
        atitude.atualizar(1f);
        assertEquals(180f, Math.abs(atitude.getRumo()), DELTA);
    }
}
