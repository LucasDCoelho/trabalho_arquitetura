package missaomarte.aplicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.Random;
import missaomarte.dominio.Dificuldade;
import org.junit.jupiter.api.Test;

class MovimentoPorDificuldadeTest {
    private final MovimentoPorDificuldade escolha = new MovimentoPorDificuldade(new Random(1));

    @Test
    void insanoUsaCacadorComRaioQuatro() {
        MovimentoCacador cacador = assertInstanceOf(MovimentoCacador.class, escolha.para(Dificuldade.INSANO));
        assertEquals(4, cacador.getRaioDeteccao());
    }

    @Test
    void demaisDificuldadesMantemMovimentoAleatorio() {
        assertInstanceOf(MovimentoAleatorio.class, escolha.para(Dificuldade.FACIL));
        assertInstanceOf(MovimentoAleatorio.class, escolha.para(Dificuldade.MEDIO));
        assertInstanceOf(MovimentoAleatorio.class, escolha.para(Dificuldade.DIFICIL));
    }
}
