package missaomarte.jogo.telas;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.Limites;
import missaomarte.dominio.Missao;
import missaomarte.dominio.partida.Partida;
import missaomarte.jogo.DependenciasJogo;
import missaomarte.jogo.MissaoMarteGame;
import missaomarte.jogo.apresentacao.ControlesToque;
import missaomarte.jogo.apresentacao.EstadoMenu;
import missaomarte.jogo.apresentacao.LayoutsToque;
import missaomarte.jogo.apresentacao.LayoutsToque.AcaoMenu;
import missaomarte.jogo.apresentacao.ModoVisao;
import missaomarte.jogo.apresentacao.SessaoPartida;

/** Menu: nome do piloto, dificuldade, tamanho do mapa e visão (2D clássica ou 3D órbita). */
public class TelaMenu extends TelaBase {
    private final EstadoMenu estado;
    private final ControlesToque<AcaoMenu> toqueConvidado = LayoutsToque.menu(true);
    private final ControlesToque<AcaoMenu> toqueConectado = LayoutsToque.menu(false);
    private float relogioCursor;

    public TelaMenu(MissaoMarteGame jogo) {
        super(jogo);
        this.estado = jogo.getEstadoMenu();
    }

    @Override
    protected InputProcessor criarEntrada() {
        return new InputAdapter() {
            @Override
            public boolean keyDown(int tecla) {
                switch (tecla) {
                    case Keys.ENTER, Keys.NUMPAD_ENTER -> iniciarPartida();
                    case Keys.LEFT -> estado.dificuldadeAnterior();
                    case Keys.RIGHT -> estado.proximaDificuldade();
                    case Keys.UP -> estado.aumentarMapa();
                    case Keys.DOWN -> estado.diminuirMapa();
                    case Keys.TAB -> estado.alternarVisao();
                    case Keys.BACKSPACE -> {
                        if (!jogo.getOnline().estaConectado()) {
                            estado.apagar();
                        }
                    }
                    case Keys.F1 -> abrirRanking();
                    case Keys.F2 -> abrirConta();
                    case Keys.ESCAPE, Keys.BACK -> Gdx.app.exit();
                    default -> {
                        return false;
                    }
                }
                return true;
            }

            @Override
            public boolean keyTyped(char caractere) {
                // Conectado, o piloto é a conta: o nome digitado fica guardado para o modo convidado.
                if (!jogo.getOnline().estaConectado()) {
                    estado.digitar(caractere);
                }
                return true;
            }

            @Override
            public boolean touchDown(int telaX, int telaY, int ponteiro, int botao) {
                return acaoNoToque(controles(), telaX, telaY).map(acao -> {
                    executar(acao);
                    return true;
                }).orElse(false);
            }
        };
    }

    /** Sem conta conectada há o campo do nome do piloto. */
    private ControlesToque<AcaoMenu> controles() {
        return jogo.getOnline().estaConectado() ? toqueConectado : toqueConvidado;
    }

    private void executar(AcaoMenu acao) {
        switch (acao) {
            case JOGAR -> iniciarPartida();
            case DIFICULDADE_ANTERIOR -> estado.dificuldadeAnterior();
            case PROXIMA_DIFICULDADE -> estado.proximaDificuldade();
            case AUMENTAR_MAPA -> estado.aumentarMapa();
            case DIMINUIR_MAPA -> estado.diminuirMapa();
            case VISAO_ANTERIOR, PROXIMA_VISAO -> estado.alternarVisao();
            case EDITAR_NOME -> abrirTecladoNaTela();
            case RANKING -> abrirRanking();
            case CONTA -> abrirConta();
        }
    }

    private void abrirRanking() {
        jogo.trocarTela(new TelaRanking(jogo));
    }

    private void abrirConta() {
        jogo.trocarTela(new TelaConta(jogo));
    }

    private void iniciarPartida() {
        DependenciasJogo deps = jogo.getDependencias();
        Missao missao = deps.criadorMissao().gerar(estado.getDificuldade(), Limites.centrado(estado.getRaio()));
        Partida partida = new Partida(estado.pilotoDaPartida(jogo.getOnline().getNomeConta()), estado.getDificuldade(), missao,
                deps.movimentos().para(estado.getDificuldade()), deps.relogio());
        SessaoPartida sessao = new SessaoPartida(partida, jogo.getRanking());
        jogo.trocarTela(estado.getVisao() == ModoVisao.ORBITA_3D ? new TelaPartida3D(jogo, sessao) : new TelaPartida(jogo, sessao));
    }

    @Override
    protected void desenhar(float delta) {
        relogioCursor += delta;
        Dificuldade d = estado.getDificuldade();
        int lado = estado.getRaio() * 2 + 1;
        String cursor = ((int) (relogioCursor * 2)) % 2 == 0 ? "_" : " ";

        batch.begin();
        desenharFundo(0, 0, MissaoMarteGame.LARGURA_MUNDO, MissaoMarteGame.ALTURA_MUNDO);
        textoCentralizado(recursos.fonteTitulo(), "MISSÃO MARTE UNIFOR", 610, AMARELO);
        textoCentralizado(recursos.fonteTexto(), "Pilote a nave, resgate os passageiros e volte à plataforma.", 550, CINZA);

        String conta = jogo.getOnline().getNomeConta();
        textoCentralizado(recursos.fonteTexto(), conta != null ? "Conectado como " + conta : "Modo convidado", 500,
                conta != null ? VERDE : CINZA);
        textoCentralizado(recursos.fonteTexto(),
                conta != null ? "Piloto:  " + conta : "Piloto:  " + estado.getNomeDigitado() + cursor, 450, Color.WHITE);
        textoCentralizado(recursos.fonteTexto(), "Dificuldade:  <  " + nome(d) + "  >", 390, Color.WHITE);
        textoCentralizado(recursos.fonteTexto(), String.format("%d passageiros · %d asteroides · %d inimigos · %d pontos iniciais",
                d.passageiros(), d.asteroides(), d.inimigos(), d.pontuacaoInicial()), 360, CINZA);
        textoCentralizado(recursos.fonteTexto(), "Tamanho do mapa:  <  " + lado + " x " + lado + "  >", 300, Color.WHITE);
        textoCentralizado(recursos.fonteTexto(), "Visão:  <  " + estado.getVisao().nome() + "  >", 250,
                estado.getVisao() == ModoVisao.ORBITA_3D ? AMARELO : Color.WHITE);

        if (!controlesNaTela) {
            textoCentralizado(recursos.fonteTexto(), "ENTER jogar", 195, VERDE);
            textoCentralizado(recursos.fonteTexto(),
                    "Digite o nome  ·  Setas esq/dir: dificuldade  ·  Setas cima/baixo: tamanho", 150, CINZA);
            textoCentralizado(recursos.fonteTexto(), "TAB: visão 2D/3D  ·  F1 ranking  ·  F2 conta  ·  ESC sair", 120, CINZA);
        }
        batch.end();
        desenharBotoes(controles(), null);
    }
}
