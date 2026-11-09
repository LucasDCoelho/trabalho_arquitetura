package missaomarte.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test
    void insanoTemOsNumerosDoDificilEConverteDeTexto() {
        assertEquals(6, Dificuldade.INSANO.passageiros());
        assertEquals(3, Dificuldade.INSANO.asteroides());
        assertEquals(3, Dificuldade.INSANO.inimigos());
        assertEquals(15, Dificuldade.INSANO.pontuacaoInicial());

        assertEquals(Dificuldade.INSANO, Dificuldade.deTexto("insano"));
        assertEquals(Dificuldade.INSANO, Dificuldade.deTexto("Insano"));
        assertEquals(Dificuldade.INSANO, Dificuldade.deTexto(" INSANO "));
    }

    @Test
    void soNoInsanoOsInimigosCacam() {
        assertTrue(Dificuldade.INSANO.inimigosCacam());
        assertFalse(Dificuldade.FACIL.inimigosCacam());
        assertFalse(Dificuldade.MEDIO.inimigosCacam());
        assertFalse(Dificuldade.DIFICIL.inimigosCacam());
    }
}
