package missaomarte.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MissaoTest {
    private final Limites limites = Limites.centrado(2);

    private Missao missaoVazia() {
        return new Missao(limites, new Nave("A-1", Posicao.ORIGEM, 2));
    }

    @Test
    void embarcarRemovePassageiroDoMapa() {
        Missao missao = missaoVazia();
        Passageiro p = new Professor("Dr. Silva", Posicao.ORIGEM);
        missao.adicionarPassageiro(p);

        assertTrue(missao.passageiroNaPosicaoDaNave().isPresent());
        assertTrue(missao.embarcar(p));
        assertTrue(missao.todosResgatados());
        assertEquals(1, missao.getNave().getPassageirosABordo().size());
    }

    @Test
    void detectaColisaoComAsteroideEInimigo() {
        Missao comAsteroide = missaoVazia();
        comAsteroide.adicionarAsteroide(new Asteroide(Posicao.ORIGEM));
        assertTrue(comAsteroide.naveColidiu());

        Missao comInimigo = missaoVazia();
        comInimigo.adicionarInimigo(new Inimigo(Posicao.ORIGEM));
        assertTrue(comInimigo.naveColidiu());

        assertFalse(missaoVazia().naveColidiu());
    }

    @Test
    void inimigoNaoSaiDoMapa() { // alteração intencional A01
        Missao missao = missaoVazia();
        Inimigo inimigo = new Inimigo(new Posicao(2, 2));
        missao.adicionarInimigo(inimigo);

        for (int i = 0; i < 10; i++) {
            missao.moverInimigos((alvo, nave) -> new int[] { 1, 1 });
        }
        assertEquals(new Posicao(2, 2), inimigo.getPosicao());
    }

    @Test
    void inimigoSegueAEstrategiaDentroDoMapa() {
        Missao missao = missaoVazia();
        Inimigo inimigo = new Inimigo(new Posicao(0, 1));
        missao.adicionarInimigo(inimigo);

        missao.moverInimigos((alvo, nave) -> new int[] { -1, 0 });
        assertEquals(new Posicao(-1, 1), inimigo.getPosicao());
    }
}
