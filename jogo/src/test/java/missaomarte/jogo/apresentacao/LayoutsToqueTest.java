package missaomarte.jogo.apresentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import missaomarte.dominio.partida.Comando;
import missaomarte.jogo.apresentacao.ControlesToque.Botao;
import missaomarte.jogo.apresentacao.LayoutsToque.AcaoConta;
import missaomarte.jogo.apresentacao.LayoutsToque.AcaoMenu;
import missaomarte.jogo.apresentacao.LayoutsToque.AcaoPartida;
import missaomarte.jogo.apresentacao.LayoutsToque.AcaoRanking;
import missaomarte.jogo.apresentacao.LayoutsToque.AcaoResultado;
import org.junit.jupiter.api.Test;

class LayoutsToqueTest {

    /** Exatamente as ações esperadas, uma vez cada, sem sobreposição, dentro de 1280x720, e o centro de cada botão é dele. */
    private static <A> void validar(ControlesToque<A> controles, Set<A> esperadas) {
        List<Botao<A>> botoes = controles.getBotoes();
        assertEquals(esperadas, botoes.stream().map(Botao::acao).collect(Collectors.toSet()));
        assertEquals(esperadas.size(), botoes.size(), "ação repetida");
        for (int i = 0; i < botoes.size(); i++) {
            Botao<A> b = botoes.get(i);
            assertTrue(b.area().dentroDe(LayoutsToque.TELA), b + " sai da tela");
            assertTrue(b.area().largura() >= 44 && b.area().altura() >= 36, b + " pequeno demais para o dedo");
            float cx = b.area().x() + b.area().largura() / 2;
            float cy = b.area().y() + b.area().altura() / 2;
            assertEquals(Optional.of(b.acao()), controles.acaoEm(cx, cy));
            for (int j = i + 1; j < botoes.size(); j++) {
                assertFalse(b.area().sobrepoe(botoes.get(j).area()), b + " sobrepõe " + botoes.get(j));
            }
        }
    }

    @Test
    void menuDoConvidadoTemCampoDoNome() {
        validar(LayoutsToque.menu(true), EnumSet.allOf(AcaoMenu.class));
    }

    @Test
    void menuConectadoNaoTemCampoDoNome() {
        validar(LayoutsToque.menu(false), EnumSet.complementOf(EnumSet.of(AcaoMenu.EDITAR_NOME)));
    }

    @Test
    void partida2dTemJoystickEBotoesNoPainelForaDoMapa() {
        JoystickDirecional joystick = LayoutsToque.joystickPartida();
        assertTrue(joystick.areaDeCaptura().dentroDe(LayoutsToque.TELA), "joystick sai da tela");
        assertFalse(joystick.areaDeCaptura().sobrepoe(LayoutsToque.AREA_MAPA), "joystick cobre o mapa");
        for (boolean mudo : new boolean[] { false, true }) {
            ControlesToque<AcaoPartida> controles = LayoutsToque.partida(mudo);
            validar(controles, EnumSet.of(AcaoPartida.EMBARCAR, AcaoPartida.SOM, AcaoPartida.ABORTAR));
            for (Botao<AcaoPartida> b : controles.getBotoes()) {
                assertFalse(b.area().sobrepoe(LayoutsToque.AREA_MAPA), b + " cobre o mapa");
                assertFalse(b.area().sobrepoe(joystick.areaDeCaptura()), b + " fica embaixo do joystick");
            }
        }
        assertTrue(LayoutsToque.AREA_MAPA.dentroDe(LayoutsToque.TELA));
    }

    @Test
    void partida3dTemJoystickNaEsquerdaEAcoesNaDireita() {
        JoystickDirecional joystick = LayoutsToque.joystickPartida3d();
        assertTrue(joystick.areaDeCaptura().dentroDe(LayoutsToque.TELA), "joystick sai da tela");
        assertTrue(joystick.getCentroX() < LayoutsToque.TELA.largura() / 2, "polegar esquerdo");
        for (boolean mudo : new boolean[] { false, true }) {
            ControlesToque<AcaoPartida> controles = LayoutsToque.partida3d(mudo);
            validar(controles, EnumSet.allOf(AcaoPartida.class));
            for (Botao<AcaoPartida> b : controles.getBotoes()) {
                assertFalse(b.area().sobrepoe(joystick.areaDeCaptura()), b + " fica embaixo do joystick");
            }
        }
        Botao<AcaoPartida> embarcar = botao(LayoutsToque.partida3d(false), AcaoPartida.EMBARCAR);
        assertTrue(embarcar.area().x() > LayoutsToque.TELA.largura() / 2, "polegar direito");
        assertEquals(embarcar.area().largura(), embarcar.area().altura(), "redondo");
    }

    @Test
    void embarcarEhOMaiorBotaoDaPartida() {
        for (ControlesToque<AcaoPartida> controles : List.of(LayoutsToque.partida(false), LayoutsToque.partida3d(false))) {
            float maior = botao(controles, AcaoPartida.EMBARCAR).area().largura();
            for (Botao<AcaoPartida> b : controles.getBotoes()) {
                assertTrue(b.area().largura() <= maior, b + " maior que EMBARCAR");
            }
        }
    }

    @Test
    void cameraNaoEhJogada() {
        assertTrue(AcaoPartida.CAMERA.comando().isEmpty());
    }

    @Test
    void rotuloDoSomMostraOEstado() {
        assertNotEquals(rotulo(LayoutsToque.partida(false), AcaoPartida.SOM), rotulo(LayoutsToque.partida(true), AcaoPartida.SOM));
        assertNotEquals(rotulo(LayoutsToque.partida3d(false), AcaoPartida.SOM), rotulo(LayoutsToque.partida3d(true), AcaoPartida.SOM));
    }

    @Test
    void acoesDaPartidaGeramOMesmoComandoDasTeclas() {
        assertEquals(Optional.of(Comando.EMBARCAR), AcaoPartida.EMBARCAR.comando());
        assertEquals(Optional.of(Comando.ABORTAR), AcaoPartida.ABORTAR.comando());
        assertTrue(AcaoPartida.SOM.comando().isEmpty());
    }

    private static <A> Botao<A> botao(ControlesToque<A> controles, A acao) {
        return controles.getBotoes().stream().filter(b -> b.acao().equals(acao)).findFirst().orElseThrow();
    }

    @Test
    void resultadoVoltaAoMenuOuAbreORanking() {
        validar(LayoutsToque.resultado(), EnumSet.allOf(AcaoResultado.class));
    }

    @Test
    void rankingSoTemApagarNaAbaLocal() {
        validar(LayoutsToque.ranking(true), EnumSet.allOf(AcaoRanking.class));
        validar(LayoutsToque.ranking(false), EnumSet.complementOf(EnumSet.of(AcaoRanking.APAGAR)));
    }

    @Test
    void formularioDaContaNosDoisModos() {
        Set<AcaoConta> esperadas = EnumSet.complementOf(EnumSet.of(AcaoConta.SAIR));
        validar(LayoutsToque.formularioConta(EstadoConta.Modo.ENTRAR), esperadas);
        validar(LayoutsToque.formularioConta(EstadoConta.Modo.CADASTRAR), esperadas);
        assertEquals("ENTRAR", rotulo(LayoutsToque.formularioConta(EstadoConta.Modo.ENTRAR), AcaoConta.ENVIAR));
        assertEquals("CADASTRAR", rotulo(LayoutsToque.formularioConta(EstadoConta.Modo.CADASTRAR), AcaoConta.ENVIAR));
    }

    @Test
    void contaConectadaSoSaiOuVolta() {
        validar(LayoutsToque.contaConectada(), EnumSet.of(AcaoConta.SAIR, AcaoConta.VOLTAR));
    }

    private static <A> String rotulo(ControlesToque<A> controles, A acao) {
        return controles.getBotoes().stream().filter(b -> b.acao() == acao).findFirst().orElseThrow().rotulo();
    }
}
