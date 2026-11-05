package missaomarte.jogo.telas;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import missaomarte.dominio.partida.EstadoPartida;
import missaomarte.dominio.partida.ResumoPartida;
import missaomarte.jogo.MissaoMarteGame;
import missaomarte.jogo.apresentacao.SessaoPartida;

/** Estatísticas da partida encerrada. */
public class TelaResultado extends TelaBase {
    private final ResumoPartida resumo;
    private final boolean salva;

    public TelaResultado(MissaoMarteGame jogo, SessaoPartida sessao) {
        super(jogo);
        this.resumo = sessao.getPartida().resumo();
        this.salva = sessao.salvaNoRanking();
    }

    @Override
    protected InputProcessor criarEntrada() {
        return new InputAdapter() {
            @Override
            public boolean keyDown(int tecla) {
                switch (tecla) {
                    case Keys.ENTER, Keys.NUMPAD_ENTER, Keys.ESCAPE -> jogo.trocarTela(new TelaMenu(jogo));
                    case Keys.F1 -> jogo.trocarTela(new TelaRanking(jogo));
                    default -> {
                        return false;
                    }
                }
                return true;
            }
        };
    }

    @Override
    protected void desenhar(float delta) {
        BitmapFont f = recursos.fonteTexto();
        String titulo = switch (resumo.estado()) {
            case VITORIA -> "MISSÃO CUMPRIDA!";
            case DERROTA_NAVE_DESTRUIDA -> "NAVE DESTRUÍDA";
            case DERROTA_SEM_COMBUSTIVEL -> "SEM COMBUSTÍVEL";
            case ABORTADA -> "MISSÃO ABORTADA";
            case EM_ANDAMENTO -> "";
        };
        Color cor = resumo.estado() == EstadoPartida.VITORIA ? VERDE : VERMELHO;

        batch.begin();
        desenharFundo(0, 0, MissaoMarteGame.LARGURA_MUNDO, MissaoMarteGame.ALTURA_MUNDO);
        textoCentralizado(recursos.fonteTitulo(), titulo, 580, cor);
        textoCentralizado(f, "Piloto: " + resumo.piloto() + "  ·  Dificuldade: " + nome(resumo.dificuldade()), 490, Color.WHITE);
        textoCentralizado(f, "Pontuação final: " + resumo.pontuacao(), 440, AMARELO);
        textoCentralizado(f, "Movimentos: " + resumo.movimentos(), 405, Color.WHITE);
        textoCentralizado(f, "Passageiros resgatados: " + resumo.passageirosResgatados(), 370, Color.WHITE);
        textoCentralizado(f, "Tempo de missão: " + resumo.tempoSegundos() + " s", 335, Color.WHITE);
        if (salva) {
            textoCentralizado(f, "Pontuação salva no ranking local.", 270, VERDE);
        }
        textoCentralizado(f, "ENTER voltar ao menu  ·  F1 ranking", 150, CINZA);
        batch.end();
    }
}
