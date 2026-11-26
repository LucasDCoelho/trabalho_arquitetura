package missaomarte.jogo.apresentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TremorTest {

    @Test
    void paradoNaoDesloca() {
        Tremor tremor = new Tremor();
        tremor.atualizar(0.1f);
        assertFalse(tremor.ativo());
        assertEquals(0f, tremor.deslocamentoX());
        assertEquals(0f, tremor.deslocamentoY());
    }

    @Test
    void disparadoTremeDentroDaAmplitudeEPara() {
        Tremor tremor = new Tremor();
        tremor.disparar();
        boolean moveu = false;
        for (int i = 0; i < 20; i++) {
            tremor.atualizar(0.01f);
            assertTrue(Math.abs(tremor.deslocamentoX()) <= Tremor.AMPLITUDE);
            assertTrue(Math.abs(tremor.deslocamentoY()) <= Tremor.AMPLITUDE);
            moveu |= tremor.deslocamentoX() != 0f;
        }
        assertTrue(moveu);
        tremor.atualizar(Tremor.DURACAO);
        assertFalse(tremor.ativo());
        assertEquals(0f, tremor.deslocamentoX());
    }

    @Test
    void enfraqueceComOTempo() {
        Tremor tremor = new Tremor();
        tremor.disparar();
        tremor.atualizar(0.001f);
        float maximoNoInicio = Tremor.AMPLITUDE * (1 - 0.001f / Tremor.DURACAO);
        tremor.atualizar(Tremor.DURACAO * 0.8f);
        float maximoNoFim = Tremor.AMPLITUDE * 0.2f;
        assertTrue(Math.abs(tremor.deslocamentoX()) <= maximoNoFim + 1e-4f);
        assertTrue(maximoNoFim < maximoNoInicio);
    }
}
