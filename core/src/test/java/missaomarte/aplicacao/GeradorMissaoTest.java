package missaomarte.aplicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.EntidadeMapa;
import missaomarte.dominio.Limites;
import missaomarte.dominio.Missao;
import missaomarte.dominio.Posicao;
import missaomarte.dominio.TipoPassageiro;
import org.junit.jupiter.api.Test;

class GeradorMissaoTest {

    @Test
    void criaQuantidadesDeCadaDificuldade() {
        for (Dificuldade d : Dificuldade.values()) {
            Missao m = new GeradorMissao(new Random(1)).gerar(d, Limites.centrado(5));
            assertEquals(d.passageiros(), m.getPassageiros().size(), d.name());
            assertEquals(d.asteroides(), m.getAsteroides().size(), d.name());
            assertEquals(d.inimigos(), m.getInimigos().size(), d.name());
            assertEquals(d.passageiros(), m.getNave().getCapacidade(), d.name());
            assertEquals(Posicao.ORIGEM, m.getNave().getPosicao(), d.name());
        }
    }

    @Test
    void posicoesSaoDistintasDentroDoMapaEForaDaPlataforma() {
        Limites limites = Limites.centrado(2);
        for (long seed = 0; seed < 50; seed++) {
            Missao m = new GeradorMissao(new Random(seed)).gerar(Dificuldade.DIFICIL, limites);
            List<EntidadeMapa> todas = new ArrayList<>();
            todas.addAll(m.getPassageiros());
            todas.addAll(m.getAsteroides());
            todas.addAll(m.getInimigos());

            Set<Posicao> usadas = new HashSet<>();
            for (EntidadeMapa e : todas) {
                assertTrue(limites.contem(e.getPosicao()));
                assertFalse(e.estaEm(Missao.PLATAFORMA));
                assertTrue(usadas.add(e.getPosicao()), "posição repetida com seed " + seed);
            }
        }
    }

    @Test
    void mesmaSementeGeraMesmoMapa() {
        Missao a = new GeradorMissao(new Random(7)).gerar(Dificuldade.MEDIO, Limites.centrado(4));
        Missao b = new GeradorMissao(new Random(7)).gerar(Dificuldade.MEDIO, Limites.centrado(4));
        for (int i = 0; i < a.getPassageiros().size(); i++) {
            assertEquals(a.getPassageiros().get(i).getPosicao(), b.getPassageiros().get(i).getPosicao());
        }
    }

    @Test
    void sequenciaPadraoProfessorEngenheiroProfessor() {
        Missao m = new GeradorMissao(new Random(3)).gerar(Dificuldade.DIFICIL, Limites.centrado(5));
        List<TipoPassageiro> tipos = m.getPassageiros().stream().map(p -> p.getTipo()).toList();
        assertEquals(List.of(
                TipoPassageiro.PROFESSOR, TipoPassageiro.ENGENHEIRO, TipoPassageiro.PROFESSOR,
                TipoPassageiro.PROFESSOR, TipoPassageiro.ENGENHEIRO, TipoPassageiro.PROFESSOR), tipos);
    }

    @Test
    void fabricaInjetadaDefineOsTipos() {
        GeradorMissao gerador = new GeradorMissao(new Random(3),
                (i, p) -> new missaomarte.dominio.Astronauta("T" + i, p));
        Missao m = gerador.gerar(Dificuldade.FACIL, Limites.centrado(3));
        assertTrue(m.getPassageiros().stream().allMatch(p -> p.getTipo() == TipoPassageiro.ASTRONAUTA));
    }

    @Test
    void mapaPequenoDemaisFalhaComMensagemClara() { // alteração intencional A04
        GeradorMissao gerador = new GeradorMissao(new Random(1));
        assertThrows(IllegalArgumentException.class,
                () -> gerador.gerar(Dificuldade.DIFICIL, Limites.centrado(1)));
    }

    @Test
    void raioMinimoComportaTodasAsEntidades() {
        assertEquals(1, GeradorMissao.raioMinimo(Dificuldade.FACIL)); // 8 entidades, 8 células livres
        assertEquals(2, GeradorMissao.raioMinimo(Dificuldade.DIFICIL));
        for (Dificuldade d : Dificuldade.values()) {
            new GeradorMissao(new Random(1)).gerar(d, Limites.centrado(GeradorMissao.raioMinimo(d)));
        }
    }
}
