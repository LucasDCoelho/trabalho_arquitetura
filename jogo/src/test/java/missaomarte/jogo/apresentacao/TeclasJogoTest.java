package missaomarte.jogo.apresentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.Input.Keys;
import missaomarte.dominio.partida.Comando;
import org.junit.jupiter.api.Test;

class TeclasJogoTest {

    @Test
    void wasdESetasMovem() {
        assertEquals(Comando.CIMA, TeclasJogo.comandoPara(Keys.W).orElseThrow());
        assertEquals(Comando.CIMA, TeclasJogo.comandoPara(Keys.UP).orElseThrow());
        assertEquals(Comando.BAIXO, TeclasJogo.comandoPara(Keys.S).orElseThrow());
        assertEquals(Comando.ESQUERDA, TeclasJogo.comandoPara(Keys.LEFT).orElseThrow());
        assertEquals(Comando.DIREITA, TeclasJogo.comandoPara(Keys.D).orElseThrow());
    }

    @Test
    void embarcarEAbortar() {
        assertEquals(Comando.EMBARCAR, TeclasJogo.comandoPara(Keys.C).orElseThrow());
        assertEquals(Comando.EMBARCAR, TeclasJogo.comandoPara(Keys.SPACE).orElseThrow());
        assertEquals(Comando.ABORTAR, TeclasJogo.comandoPara(Keys.ESCAPE).orElseThrow());
        assertEquals(Comando.ABORTAR, TeclasJogo.comandoPara(Keys.Q).orElseThrow());
    }

    @Test
    void voltarDoAndroidAbortaComoEsc() {
        assertEquals(Comando.ABORTAR, TeclasJogo.comandoPara(Keys.BACK).orElseThrow());
    }

    @Test
    void outrasTeclasNaoGeramComando() {
        assertTrue(TeclasJogo.comandoPara(Keys.M).isEmpty());
        assertTrue(TeclasJogo.comandoPara(Keys.ENTER).isEmpty());
    }
}
