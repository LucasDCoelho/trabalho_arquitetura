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
import missaomarte.jogo.apresentacao.EstadoMenu;
import missaomarte.jogo.apresentacao.SessaoPartida;

/** Menu: nome do piloto, dificuldade e tamanho do mapa. */
public class TelaMenu extends TelaBase {
    private final EstadoMenu estado;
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
                    case Keys.BACKSPACE -> estado.apagar();
                    case Keys.F1 -> jogo.trocarTela(new TelaRanking(jogo));
                    case Keys.ESCAPE -> Gdx.app.exit();
                    default -> {
                        return false;
                    }
                }
                return true;
            }

            @Override
            public boolean keyTyped(char caractere) {
                estado.digitar(caractere);
                return true;
            }
        };
    }

    private void iniciarPartida() {
        DependenciasJogo deps = jogo.getDependencias();
        Missao missao = deps.criadorMissao().gerar(estado.getDificuldade(), Limites.centrado(estado.getRaio()));
        Partida partida = new Partida(estado.nomeDoPiloto(), estado.getDificuldade(), missao,
                deps.movimentoInimigo(), deps.relogio());
        jogo.trocarTela(new TelaPartida(jogo, new SessaoPartida(partida, jogo.getRanking())));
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

        textoCentralizado(recursos.fonteTexto(), "Piloto:  " + estado.getNomeDigitado() + cursor, 450, Color.WHITE);
        textoCentralizado(recursos.fonteTexto(), "Dificuldade:  <  " + nome(d) + "  >", 390, Color.WHITE);
        textoCentralizado(recursos.fonteTexto(), String.format("%d passageiros · %d asteroides · %d inimigos · %d pontos iniciais",
                d.passageiros(), d.asteroides(), d.inimigos(), d.pontuacaoInicial()), 360, CINZA);
        textoCentralizado(recursos.fonteTexto(), "Tamanho do mapa:  <  " + lado + " x " + lado + "  >", 300, Color.WHITE);

        textoCentralizado(recursos.fonteTexto(), "ENTER jogar", 200, VERDE);
        textoCentralizado(recursos.fonteTexto(),
                "Digite o nome  ·  Setas esq/dir: dificuldade  ·  Setas cima/baixo: tamanho", 150, CINZA);
        textoCentralizado(recursos.fonteTexto(), "F1 ranking  ·  ESC sair", 120, CINZA);
        batch.end();
    }
}
