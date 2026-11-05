package missaomarte.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DificuldadeTest {

    @Test
    void parametrosDaVersaoOriginal() {
        assertEquals(4, Dificuldade.FACIL.passageiros());
        assertEquals(2, Dificuldade.FACIL.asteroides());
        assertEquals(2, Dificuldade.FACIL.inimigos());
        assertEquals(30, Dificuldade.FACIL.pontuacaoInicial());

        assertEquals(5, Dificuldade.MEDIO.passageiros());
        assertEquals(20, Dificuldade.MEDIO.pontuacaoInicial());

        assertEquals(6, Dificuldade.DIFICIL.passageiros());
        assertEquals(3, Dificuldade.DIFICIL.asteroides());
        assertEquals(3, Dificuldade.DIFICIL.inimigos());
        assertEquals(15, Dificuldade.DIFICIL.pontuacaoInicial());
    }

    @Test
    void converteTextoComTolerancia() {
        assertEquals(Dificuldade.FACIL, Dificuldade.deTexto("facil"));
        assertEquals(Dificuldade.FACIL, Dificuldade.deTexto(" Fácil "));
        assertEquals(Dificuldade.DIFICIL, Dificuldade.deTexto("DIFÍCIL"));
        assertEquals(Dificuldade.MEDIO, Dificuldade.deTexto("medio"));
        assertEquals(Dificuldade.MEDIO, Dificuldade.deTexto("qualquer coisa"));
        assertEquals(Dificuldade.MEDIO, Dificuldade.deTexto(null));
    }
}
