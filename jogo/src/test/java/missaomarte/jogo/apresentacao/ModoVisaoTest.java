package missaomarte.jogo.apresentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class ModoVisaoTest {

    @Test
    void alternaEntreAsDuasVisoes() {
        assertEquals(ModoVisao.ORBITA_3D, ModoVisao.CLASSICA_2D.proxima());
        assertEquals(ModoVisao.CLASSICA_2D, ModoVisao.ORBITA_3D.proxima());
    }

    @Test
    void nomesSaoDistintosParaOMenu() {
        assertNotEquals(ModoVisao.CLASSICA_2D.nome(), ModoVisao.ORBITA_3D.nome());
    }
}
