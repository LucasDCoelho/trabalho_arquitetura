package missaomarte.jogo.telas;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import missaomarte.aplicacao.RankingIndisponivelException;
import missaomarte.aplicacao.RegistroRanking;
import missaomarte.jogo.MissaoMarteGame;
import missaomarte.jogo.apresentacao.EstadoAbasRanking;
import missaomarte.jogo.rede.ServicoOnline;

/**
 * Abas do ranking. Local: top 5 da máquina; R apaga o histórico (pede confirmação com segundo R).
 * Global e Minhas: carregadas do servidor ao entrar na aba; o R não faz nada nelas.
 */
public class TelaRanking extends TelaBase {
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final int LIMITE_ONLINE = 10;

    private List<RegistroRanking> top = List.of();
    private String aviso = "";
    private boolean confirmarReset;
    private final EstadoAbasRanking abas = new EstadoAbasRanking(ZoneId.systemDefault());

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
                    case Keys.R -> {
                        if (abas.permiteReset()) {
                            resetar();
                        }
                    }
                    case Keys.TAB -> alternarAba();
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

    private void alternarAba() {
        confirmarReset = false;
        aviso = "";
        switch (abas.proximaAba()) {
            case LOCAL -> recarregar();
            case GLOBAL -> carregarGlobal();
            case MINHAS -> carregarMinhas();
        }
    }

    private void carregarGlobal() {
        int pedido = abas.iniciarCarregamento();
        jogo.getOnline().rankingGlobal(LIMITE_ONLINE, ServicoOnline.Callback.de(
                entradas -> abas.receberGlobal(pedido, entradas),
                erro -> abas.receberErro(pedido, erro)));
    }

    private void carregarMinhas() {
        if (!jogo.getOnline().estaConectado()) {
            abas.pedirLogin();
            return;
        }
        int pedido = abas.iniciarCarregamento();
        jogo.getOnline().minhasPartidas(LIMITE_ONLINE, ServicoOnline.Callback.de(
                partidas -> abas.receberMinhas(pedido, partidas),
                erro -> abas.receberErro(pedido, erro)));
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
        textoCentralizado(f, seletorDeAbas(), 565, Color.WHITE);
        if (abas.getAba() == EstadoAbasRanking.Aba.LOCAL) {
            desenharLocal(f);
        } else {
            desenharOnline(f);
        }
        batch.end();
    }

    private String seletorDeAbas() {
        EstadoAbasRanking.Aba aba = abas.getAba();
        return rotuloAba("Local", aba == EstadoAbasRanking.Aba.LOCAL) + "     "
                + rotuloAba("Global", aba == EstadoAbasRanking.Aba.GLOBAL) + "     "
                + rotuloAba("Minhas", aba == EstadoAbasRanking.Aba.MINHAS);
    }

    private static String rotuloAba(String nome, boolean ativa) {
        return ativa ? "[ " + nome + " ]" : nome;
    }

    private void desenharOnline(BitmapFont f) {
        boolean global = abas.getAba() == EstadoAbasRanking.Aba.GLOBAL;
        textoCentralizado(recursos.fonteTitulo(), global ? "RANKING GLOBAL" : "MINHAS PARTIDAS", 620, AMARELO);
        List<String> linhas = abas.getLinhas();
        float y = 530;
        for (int i = 0; i < linhas.size(); i++) {
            textoCentralizado(f, linhas.get(i), y, global && i == 0 ? AMARELO : Color.WHITE);
            y -= 30;
        }
        Color cor = abas.getSituacao() == EstadoAbasRanking.Situacao.ERRO ? VERMELHO : CINZA;
        textoCentralizadoQuebrado(f, abas.getMensagem(), 480, cor);
        textoCentralizado(f, "TAB trocar aba  ·  ENTER/ESC voltar", 150, CINZA);
    }

    private void desenharLocal(BitmapFont f) {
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
        textoCentralizado(f, "TAB trocar aba  ·  ENTER/ESC voltar  ·  R apagar ranking", 150, CINZA);
    }
}
