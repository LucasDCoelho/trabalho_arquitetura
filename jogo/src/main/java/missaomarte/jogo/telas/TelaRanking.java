package missaomarte.jogo.telas;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import missaomarte.aplicacao.RankingIndisponivelException;
import missaomarte.aplicacao.RegistroRanking;
import missaomarte.jogo.MissaoMarteGame;
import missaomarte.jogo.apresentacao.ControlesToque;
import missaomarte.jogo.apresentacao.EstadoAbasRanking;
import missaomarte.jogo.apresentacao.EstadoAbasRanking.Aba;
import missaomarte.jogo.apresentacao.LayoutsToque;
import missaomarte.jogo.apresentacao.LayoutsToque.AcaoRanking;
import missaomarte.jogo.rede.ServicoOnline;

/**
 * Abas do ranking. Local: top 5 da máquina; R apaga o histórico (pede confirmação com segundo R).
 * Global e Minhas: carregadas do servidor ao entrar na aba; o R não faz nada nelas.
 * No toque, cada aba tem seu botão (tocar na aba atual recarrega) e APAGAR, só na Local, faz o papel do R.
 */
public class TelaRanking extends TelaBase {
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final int LIMITE_ONLINE = 10;

    private List<RegistroRanking> top = List.of();
    private String aviso = "";
    private boolean confirmarReset;
    private final EstadoAbasRanking abas = new EstadoAbasRanking(ZoneId.systemDefault());
    private final ControlesToque<AcaoRanking> toqueComReset = LayoutsToque.ranking(true);
    private final ControlesToque<AcaoRanking> toqueSemReset = LayoutsToque.ranking(false);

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
                    case Keys.R -> pedirReset();
                    case Keys.TAB -> alternarAba();
                    case Keys.ESCAPE, Keys.BACK, Keys.ENTER, Keys.NUMPAD_ENTER -> voltar();
                    default -> {
                        confirmarReset = false;
                        return false;
                    }
                }
                return true;
            }

            @Override
            public boolean touchDown(int telaX, int telaY, int ponteiro, int botao) {
                if (!controlesNaTela) {
                    return false;
                }
                Optional<AcaoRanking> acao = acaoNoToque(controles(), telaX, telaY);
                // Como uma tecla qualquer: tocar fora do APAGAR desfaz o pedido de confirmação.
                if (acao.orElse(null) != AcaoRanking.APAGAR) {
                    confirmarReset = false;
                }
                acao.ifPresent(TelaRanking.this::executar);
                return acao.isPresent();
            }
        };
    }

    private ControlesToque<AcaoRanking> controles() {
        return abas.permiteReset() ? toqueComReset : toqueSemReset;
    }

    private void executar(AcaoRanking acao) {
        switch (acao) {
            case ABA_LOCAL -> irParaAba(Aba.LOCAL);
            case ABA_GLOBAL -> irParaAba(Aba.GLOBAL);
            case ABA_MINHAS -> irParaAba(Aba.MINHAS);
            case APAGAR -> pedirReset();
            case VOLTAR -> voltar();
        }
    }

    private static AcaoRanking acaoDaAba(Aba aba) {
        return switch (aba) {
            case LOCAL -> AcaoRanking.ABA_LOCAL;
            case GLOBAL -> AcaoRanking.ABA_GLOBAL;
            case MINHAS -> AcaoRanking.ABA_MINHAS;
        };
    }

    private void voltar() {
        jogo.trocarTela(new TelaMenu(jogo));
    }

    private void pedirReset() {
        if (abas.permiteReset()) {
            resetar();
        }
    }

    private void alternarAba() {
        Aba[] todas = Aba.values();
        irParaAba(todas[(abas.getAba().ordinal() + 1) % todas.length]);
    }

    /**
     * Avança pelas abas até o alvo e carrega só ele. Pedir a aba atual dá a volta completa e a recarrega;
     * respostas pendentes de pedidos anteriores continuam ignoradas.
     */
    private void irParaAba(Aba alvo) {
        confirmarReset = false;
        aviso = "";
        do {
            abas.proximaAba();
        } while (abas.getAba() != alvo);
        switch (alvo) {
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
            aviso = controlesNaTela ? "Toque em APAGAR de novo para apagar o ranking."
                    : "Pressione R de novo para apagar o ranking.";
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
        if (!controlesNaTela) {
            textoCentralizado(f, seletorDeAbas(), 565, Color.WHITE);
        }
        if (abas.getAba() == EstadoAbasRanking.Aba.LOCAL) {
            desenharLocal(f);
        } else {
            desenharOnline(f);
        }
        batch.end();
        desenharBotoes(controles(), acaoDaAba(abas.getAba()));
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
        if (!controlesNaTela) {
            textoCentralizado(f, "TAB trocar aba  ·  ENTER/ESC voltar", 150, CINZA);
        }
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
        if (!controlesNaTela) {
            textoCentralizado(f, "TAB trocar aba  ·  ENTER/ESC voltar  ·  R apagar ranking", 150, CINZA);
        }
    }
}
