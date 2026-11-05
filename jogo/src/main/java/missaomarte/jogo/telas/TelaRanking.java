package missaomarte.jogo.telas;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import java.time.format.DateTimeFormatter;
import java.util.List;
import missaomarte.aplicacao.RankingIndisponivelException;
import missaomarte.aplicacao.RegistroRanking;
import missaomarte.jogo.MissaoMarteGame;

/** Top 5 do ranking local. R apaga o histórico (pede confirmação com segundo R). */
public class TelaRanking extends TelaBase {
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private List<RegistroRanking> top = List.of();
    private String aviso = "";
    private boolean confirmarReset;

    public TelaRanking(MissaoMarteGame jogo) {
        super(jogo);
        recarregar();
    }

    private void recarregar() {
        try {
            top = jogo.getRanking().top();
        } catch (RankingIndisponivelException e) {
            top = List.of();
            aviso = "Ranking indisponível.";
        }
    }

    @Override
    protected InputProcessor criarEntrada() {
        return new InputAdapter() {
            @Override
            public boolean keyDown(int tecla) {
                switch (tecla) {
                    case Keys.R -> resetar();
                    case Keys.ESCAPE, Keys.ENTER, Keys.NUMPAD_ENTER -> jogo.trocarTela(new TelaMenu(jogo));
                    default -> {
                        confirmarReset = false;
                        return false;
                    }
                }
                return true;
            }
        };
    }

    private void resetar() {
        if (!confirmarReset) {
            confirmarReset = true;
            aviso = "Pressione R de novo para apagar o ranking.";
            return;
        }
        confirmarReset = false;
        try {
            jogo.getRanking().limpar();
            aviso = "Histórico de ranking removido.";
        } catch (RankingIndisponivelException e) {
            aviso = "Não foi possível limpar o ranking.";
        }
        recarregar();
    }

    @Override
    protected void desenhar(float delta) {
        BitmapFont f = recursos.fonteTexto();
        batch.begin();
        desenharFundo(0, 0, MissaoMarteGame.LARGURA_MUNDO, MissaoMarteGame.ALTURA_MUNDO);
        textoCentralizado(recursos.fonteTitulo(), "TOP 5 DO RANKING", 620, AMARELO);
        if (top.isEmpty()) {
            textoCentralizado(f, "Nenhum registro de ranking ainda.", 480, CINZA);
        }
        float y = 520;
        for (int i = 0; i < top.size(); i++) {
            RegistroRanking r = top.get(i);
            textoCentralizado(f, String.format("%d. %s  ·  %d pts  ·  %s  ·  %d passageiros  ·  %ds  ·  %s",
                    i + 1, r.piloto(), r.pontuacao(), nome(r.dificuldade()), r.passageirosResgatados(),
                    r.tempoSegundos(), r.dataHora().format(DATA)), y, i == 0 ? AMARELO : Color.WHITE);
            y -= 45;
        }
        textoCentralizado(f, aviso, 230, VERMELHO);
        textoCentralizado(f, "ENTER/ESC voltar  ·  R apagar ranking", 150, CINZA);
        batch.end();
    }
}
