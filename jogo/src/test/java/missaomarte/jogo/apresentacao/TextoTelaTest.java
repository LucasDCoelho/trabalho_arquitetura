package missaomarte.jogo.apresentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import missaomarte.dominio.Dificuldade;
import org.junit.jupiter.api.Test;

class TextoTelaTest {

    @Test
    void nomeDeExibicaoDeTodasAsDificuldades() {
        assertEquals("Fácil", TextoTela.nome(Dificuldade.FACIL));
        assertEquals("Médio", TextoTela.nome(Dificuldade.MEDIO));
        assertEquals("Difícil", TextoTela.nome(Dificuldade.DIFICIL));
        assertEquals("Insano", TextoTela.nome(Dificuldade.INSANO));
    }
}
