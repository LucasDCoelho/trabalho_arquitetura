package missaomarte.jogo.apresentacao;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import missaomarte.dominio.partida.Comando;
import missaomarte.jogo.apresentacao.ControlesToque.Botao;
import missaomarte.jogo.apresentacao.ControlesToque.Retangulo;

/**
 * Onde fica cada botão de toque, por tela, no mundo de 1280x720. Os botões ocupam a faixa de baixo
 * (onde no desktop ficam as dicas de teclado) ou as laterais das linhas que controlam.
 * Cada ação corresponde a uma tecla da tela e a tela despacha as duas para o mesmo método.
 */
public final class LayoutsToque {
    public static final Retangulo TELA = new Retangulo(0, 0, 1280, 720);
    /** Área onde a partida centraliza o mapa; o D-pad fica à direita dela, no canto do painel. */
    public static final Retangulo AREA_MAPA = new Retangulo(40, 40, 640, 640);
    /** Com botões na tela, o painel da partida mostra menos mensagens para não encostar neles. */
    public static final int MENSAGENS_PARTIDA_COM_TOQUE = 3;

    public enum AcaoMenu { DIFICULDADE_ANTERIOR, PROXIMA_DIFICULDADE, DIMINUIR_MAPA, AUMENTAR_MAPA, EDITAR_NOME, JOGAR, RANKING, CONTA }

    public enum AcaoPartida {
        CIMA(Comando.CIMA), BAIXO(Comando.BAIXO), ESQUERDA(Comando.ESQUERDA), DIREITA(Comando.DIREITA),
        EMBARCAR(Comando.EMBARCAR), ABORTAR(Comando.ABORTAR), SOM(null);

        private final Comando comando;

        AcaoPartida(Comando comando) {
            this.comando = comando;
        }

        /** O mesmo comando que a tecla equivalente gera; vazio para o som, que não é jogada. */
        public Optional<Comando> comando() {
            return Optional.ofNullable(comando);
        }
    }

    public enum AcaoResultado { MENU, RANKING }

    public enum AcaoRanking { ABA_LOCAL, ABA_GLOBAL, ABA_MINHAS, APAGAR, VOLTAR }

    public enum AcaoConta { CAMPO_NOME, CAMPO_SENHA, ALTERNAR_MODO, ENVIAR, SAIR, VOLTAR }

    private LayoutsToque() {
    }

    /** @param editarNome sem conta conectada o nome do piloto é digitado; com conta, não há campo */
    public static ControlesToque<AcaoMenu> menu(boolean editarNome) {
        List<Botao<AcaoMenu>> b = new ArrayList<>();
        if (editarNome) {
            b.add(botao(340, 424, 600, 40, "", AcaoMenu.EDITAR_NOME));
        }
        b.add(botao(250, 362, 80, 46, "<", AcaoMenu.DIFICULDADE_ANTERIOR));
        b.add(botao(950, 362, 80, 46, ">", AcaoMenu.PROXIMA_DIFICULDADE));
        b.add(botao(250, 268, 80, 46, "-", AcaoMenu.DIMINUIR_MAPA));
        b.add(botao(950, 268, 80, 46, "+", AcaoMenu.AUMENTAR_MAPA));
        b.add(botao(490, 160, 300, 70, "JOGAR", AcaoMenu.JOGAR));
        b.add(botao(330, 60, 280, 64, "RANKING", AcaoMenu.RANKING));
        b.add(botao(670, 60, 280, 64, "CONTA", AcaoMenu.CONTA));
        return new ControlesToque<>(b);
    }

    /** D-pad no canto inferior direito; embarcar, abortar e som à esquerda dele, ainda no painel. */
    public static ControlesToque<AcaoPartida> partida(boolean mudo) {
        float lado = 70;
        float passo = lado + 6;
        float x0 = 1048;
        float y0 = 14;
        return new ControlesToque<>(List.of(
                botao(x0 + passo, y0 + 2 * passo, lado, lado, "^", AcaoPartida.CIMA),
                botao(x0, y0 + passo, lado, lado, "<", AcaoPartida.ESQUERDA),
                botao(x0 + 2 * passo, y0 + passo, lado, lado, ">", AcaoPartida.DIREITA),
                botao(x0 + passo, y0, lado, lado, "v", AcaoPartida.BAIXO),
                botao(740, 130, 280, 100, "EMBARCAR", AcaoPartida.EMBARCAR),
                botao(740, 14, 135, 100, "ABORTAR", AcaoPartida.ABORTAR),
                botao(885, 14, 135, 100, mudo ? "SOM: MUDO" : "SOM: LIGADO", AcaoPartida.SOM)));
    }

    public static ControlesToque<AcaoResultado> resultado() {
        return new ControlesToque<>(List.of(
                botao(330, 60, 280, 70, "MENU", AcaoResultado.MENU),
                botao(670, 60, 280, 70, "RANKING", AcaoResultado.RANKING)));
    }

    /** @param permiteReset o botão de apagar só existe na aba local */
    public static ControlesToque<AcaoRanking> ranking(boolean permiteReset) {
        List<Botao<AcaoRanking>> b = new ArrayList<>(List.of(
                botao(310, 534, 200, 44, "LOCAL", AcaoRanking.ABA_LOCAL),
                botao(540, 534, 200, 44, "GLOBAL", AcaoRanking.ABA_GLOBAL),
                botao(770, 534, 200, 44, "MINHAS", AcaoRanking.ABA_MINHAS),
                botao(330, 60, 280, 70, "VOLTAR", AcaoRanking.VOLTAR)));
        if (permiteReset) {
            b.add(botao(670, 60, 280, 70, "APAGAR", AcaoRanking.APAGAR));
        }
        return new ControlesToque<>(b);
    }

    /** Campos de nome e senha (só moldura: o texto é o da tela), enviar, trocar de modo e voltar. */
    public static ControlesToque<AcaoConta> formularioConta(EstadoConta.Modo modo) {
        boolean cadastro = modo == EstadoConta.Modo.CADASTRAR;
        return new ControlesToque<>(List.of(
                botao(340, 426, 600, 38, "", AcaoConta.CAMPO_NOME),
                botao(340, 376, 600, 38, "", AcaoConta.CAMPO_SENHA),
                botao(490, 160, 300, 70, cadastro ? "CADASTRAR" : "ENTRAR", AcaoConta.ENVIAR),
                botao(330, 60, 280, 64, cadastro ? "JÁ TENHO CONTA" : "CRIAR CONTA", AcaoConta.ALTERNAR_MODO),
                botao(670, 60, 280, 64, "VOLTAR", AcaoConta.VOLTAR)));
    }

    public static ControlesToque<AcaoConta> contaConectada() {
        return new ControlesToque<>(List.of(
                botao(330, 60, 280, 64, "SAIR DA CONTA", AcaoConta.SAIR),
                botao(670, 60, 280, 64, "VOLTAR", AcaoConta.VOLTAR)));
    }

    private static <A> Botao<A> botao(float x, float y, float largura, float altura, String rotulo, A acao) {
        return new Botao<>(new Retangulo(x, y, largura, altura), rotulo, acao);
    }
}
