package missaomarte.jogo.apresentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import missaomarte.dominio.Direcao;
import missaomarte.dominio.partida.Comando;
import org.junit.jupiter.api.Test;

class JoystickDirecionalTest {
    private static final float CX = 200;
    private static final float CY = 150;
    private static final float R = 100;

    private final JoystickDirecional joystick = new JoystickDirecional(CX, CY, R);

    @Test
    void toqueLongeNaoPegaOJoystick() {
        assertFalse(joystick.tocar(0, CX + R * 2, CY));
        assertFalse(joystick.emUso());
        assertEquals(Optional.empty(), joystick.atualizar(1f));
    }

    @Test
    void toqueNaZonaMortaPegaMasNaoAnda() {
        assertTrue(joystick.tocar(0, CX + 10, CY + 10));
        assertTrue(joystick.emUso());
        assertEquals(Optional.empty(), joystick.atualizar(1f));
        assertEquals(Optional.empty(), joystick.getDirecao());
    }

    @Test
    void eixoDominanteDecideADirecao() {
        assertDirecao(CX + 80, CY + 30, Direcao.DIREITA);
        assertDirecao(CX - 80, CY - 30, Direcao.ESQUERDA);
        assertDirecao(CX + 30, CY + 80, Direcao.CIMA);
        assertDirecao(CX - 30, CY - 80, Direcao.BAIXO);
    }

    private void assertDirecao(float x, float y, Direcao esperada) {
        JoystickDirecional j = new JoystickDirecional(CX, CY, R);
        j.tocar(0, x, y);
        assertEquals(Optional.of(esperada), j.atualizar(0f));
    }

    @Test
    void primeiroPassoNaHoraDepoisEsperaERepete() {
        joystick.tocar(0, CX + 90, CY);
        List<Direcao> passos = new ArrayList<>();
        float dt = 0.01f;
        for (float t = 0; t < 1f; t += dt) {
            joystick.atualizar(dt).ifPresent(passos::add);
        }
        // 1 imediato + 1 após 0,32 s + repetições a cada 0,19 s até 1 s → 1 + 1 + 3
        assertEquals(5, passos.size());
        assertTrue(passos.stream().allMatch(Direcao.DIREITA::equals));
    }

    @Test
    void segurarSemMexerNaoRepeteAntesDaEspera() {
        joystick.tocar(0, CX, CY + 90);
        assertEquals(Optional.of(Direcao.CIMA), joystick.atualizar(0.016f));
        assertEquals(Optional.empty(), joystick.atualizar(JoystickDirecional.ESPERA_REPETICAO - 0.05f));
    }

    @Test
    void trocarDeDirecaoAndaNaHora() {
        joystick.tocar(0, CX + 90, CY);
        assertEquals(Optional.of(Direcao.DIREITA), joystick.atualizar(0.016f));
        joystick.arrastar(0, CX, CY - 90);
        assertEquals(Optional.of(Direcao.BAIXO), joystick.atualizar(0.016f));
    }

    @Test
    void arrastarDentroDaMesmaDirecaoNaoDaPassoExtra() {
        joystick.tocar(0, CX + 90, CY);
        joystick.atualizar(0.016f);
        joystick.arrastar(0, CX + 70, CY + 20);
        assertEquals(Optional.empty(), joystick.atualizar(0.016f));
    }

    @Test
    void soltarParaEZeraOPino() {
        joystick.tocar(3, CX + 90, CY);
        joystick.atualizar(0.016f);
        assertTrue(joystick.soltar(3));
        assertFalse(joystick.emUso());
        assertEquals(0f, joystick.getPinoX());
        assertEquals(Optional.empty(), joystick.atualizar(1f));
    }

    @Test
    void outroDedoNaoMexeNoJoystickPreso() {
        joystick.tocar(0, CX + 90, CY);
        assertFalse(joystick.tocar(1, CX, CY + 90), "segundo dedo fica livre para os botões");
        assertFalse(joystick.arrastar(1, CX, CY + 90));
        assertFalse(joystick.soltar(1));
        assertEquals(Optional.of(Direcao.DIREITA), joystick.getDirecao());
    }

    @Test
    void pinoNaoSaiDaBase() {
        joystick.tocar(0, CX + R, CY);
        joystick.arrastar(0, CX + 3 * R, CY + 4 * R);
        float distancia = (float) Math.hypot(joystick.getPinoX(), joystick.getPinoY());
        assertEquals(R, distancia, 1e-3f);
        assertEquals(Optional.of(Direcao.CIMA), joystick.getDirecao(), "a direção usa o dedo, não o pino");
    }

    @Test
    void areaDeCapturaCobreABaseComFolga() {
        var area = joystick.areaDeCaptura();
        assertTrue(area.contem(CX - R, CY - R));
        assertTrue(area.contem(CX + R, CY + R));
        assertEquals(2 * R * JoystickDirecional.FOLGA_CAPTURA, area.largura(), 1e-3f);
    }

    @Test
    void cadaDirecaoViraOComandoDaTecla() {
        assertEquals(Comando.CIMA, JoystickDirecional.comandoDe(Direcao.CIMA));
        assertEquals(Comando.BAIXO, JoystickDirecional.comandoDe(Direcao.BAIXO));
        assertEquals(Comando.ESQUERDA, JoystickDirecional.comandoDe(Direcao.ESQUERDA));
        assertEquals(Comando.DIREITA, JoystickDirecional.comandoDe(Direcao.DIREITA));
    }

    @Test
    void raioPrecisaSerPositivo() {
        assertThrows(IllegalArgumentException.class, () -> new JoystickDirecional(0, 0, 0));
    }

    @Test
    void travadoNaBordaParaDeRepetirAteMudarDeDirecao() {
        joystick.tocar(0, CX + 90, CY);
        assertEquals(Optional.of(Direcao.DIREITA), joystick.atualizar(0.016f));
        joystick.travar();
        assertEquals(Optional.empty(), joystick.atualizar(5f), "segurar contra a parede não repete");
        joystick.arrastar(0, CX, CY + 90);
        assertEquals(Optional.of(Direcao.CIMA), joystick.atualizar(0.016f));
    }

    @Test
    void soltarDestrava() {
        joystick.tocar(0, CX + 90, CY);
        joystick.atualizar(0.016f);
        joystick.travar();
        joystick.soltar(0);
        joystick.tocar(0, CX + 90, CY);
        assertEquals(Optional.of(Direcao.DIREITA), joystick.atualizar(0.016f));
    }
}
