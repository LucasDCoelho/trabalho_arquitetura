package missaomarte.jogo.apresentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import missaomarte.dominio.Limites;
import org.junit.jupiter.api.Test;

class GradeTelaTest {

    @Test
    void celulaQuadradaCentralizadaNaArea() {
        GradeTela g = new GradeTela(Limites.centrado(2), 0, 0, 500, 1000); // 5x5 células
        assertEquals(100f, g.getCelula(), 1e-6);
        assertEquals(0f, g.telaX(-2), 1e-6);
        assertEquals(250f, g.telaY(-2), 1e-6); // sobra vertical dividida
        assertEquals(200f, g.telaX(0), 1e-6);
    }
}
