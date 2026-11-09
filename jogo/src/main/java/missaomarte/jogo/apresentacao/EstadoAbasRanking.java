package missaomarte.jogo.apresentacao;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.stream.Collectors;
import missaomarte.dominio.partida.EstadoPartida;
import missaomarte.jogo.rede.ApiException;
import missaomarte.jogo.rede.EntradaRankingGlobal;
import missaomarte.jogo.rede.PartidaHistorico;

/**
 * Abas da tela de ranking. Cada carregamento recebe um número; só a resposta do pedido mais recente
 * da aba atual é aceita. A aba LOCAL é síncrona e fica a cargo da tela, como sempre foi.
 */
public class EstadoAbasRanking {
    private static final int TAMANHO_MAX_PILOTO = 16;
    private static final String MENSAGEM_LOGIN = "Entre na sua conta para ver suas partidas (F2 no menu).";
    private static final String MENSAGEM_EXPIRADA = "Sessão expirada. Entre novamente (F2 no menu).";

    public enum Aba { LOCAL, GLOBAL, MINHAS }

    public enum Situacao { OCIOSA, CARREGANDO, ERRO, LISTA, LOGIN_NECESSARIO }

    private final DateTimeFormatter formatoData;
    private Aba aba = Aba.LOCAL;
    private Situacao situacao = Situacao.OCIOSA;
    private List<String> linhas = List.of();
    private String mensagem = "";
    private int requisicaoAtual;

    public EstadoAbasRanking(ZoneId zona) {
        this.formatoData = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.ROOT).withZone(zona);
    }

    /** Vai para a próxima aba; respostas de pedidos anteriores passam a ser ignoradas. */
    public Aba proximaAba() {
        Aba[] todas = Aba.values();
        aba = todas[(aba.ordinal() + 1) % todas.length];
        requisicaoAtual++;
        definir(Situacao.OCIOSA, List.of(), "");
        return aba;
    }

    /** @return número do pedido, a devolver em {@code receber...} */
    public int iniciarCarregamento() {
        definir(Situacao.CARREGANDO, List.of(), "Carregando...");
        return ++requisicaoAtual;
    }

    public void pedirLogin() {
        definir(Situacao.LOGIN_NECESSARIO, List.of(), MENSAGEM_LOGIN);
    }

    public void receberGlobal(int requisicao, List<EntradaRankingGlobal> entradas) {
        if (requisicao == requisicaoAtual) {
            definir(Situacao.LISTA, formatar(entradas, this::linha),
                    entradas.isEmpty() ? "Nenhuma vitória registrada ainda." : "");
        }
    }

    public void receberMinhas(int requisicao, List<PartidaHistorico> partidas) {
        if (requisicao == requisicaoAtual) {
            definir(Situacao.LISTA, formatar(partidas, this::linha),
                    partidas.isEmpty() ? "Você ainda não tem partidas enviadas." : "");
        }
    }

    public void receberErro(int requisicao, ApiException erro) {
        if (requisicao != requisicaoAtual) {
            return;
        }
        if (erro.getTipo() == ApiException.Tipo.NAO_AUTENTICADO) {
            definir(Situacao.LOGIN_NECESSARIO, List.of(), MENSAGEM_EXPIRADA);
        } else {
            definir(Situacao.ERRO, List.of(), TextoTela.mensagem(erro.getMessage()));
        }
    }

    /** Lista imutável, como Stream.toList() — que não existe no Android antes da API 34 e não tem backport. */
    private static <T> List<String> formatar(List<T> itens, Function<T, String> linha) {
        return itens.stream().map(linha)
                .collect(Collectors.collectingAndThen(Collectors.toList(), Collections::unmodifiableList));
    }

    private void definir(Situacao novaSituacao, List<String> novasLinhas, String novaMensagem) {
        situacao = novaSituacao;
        linhas = novasLinhas;
        mensagem = novaMensagem;
    }

    private String linha(EntradaRankingGlobal e) {
        return String.format(Locale.ROOT, "%d. %s  ·  %d pts  ·  %s  ·  %d pass.  ·  %ds  ·  %s",
                e.posicao(), TextoTela.paraFonte(e.piloto(), TAMANHO_MAX_PILOTO), e.pontuacao(), TextoTela.nome(e.dificuldade()),
                e.passageirosResgatados(), e.tempoSegundos(), data(e.registradaEm()));
    }

    private String linha(PartidaHistorico p) {
        return String.format(Locale.ROOT, "%s  ·  %s  ·  %d pts  ·  %s  ·  %d pass.  ·  %d mov.  ·  %ds",
                data(p.registradaEm()), nome(p.estado()), p.pontuacao(), TextoTela.nome(p.dificuldade()),
                p.passageirosResgatados(), p.movimentos(), p.tempoSegundos());
    }

    private String data(Instant instante) {
        return formatoData.format(instante);
    }

    private static String nome(EstadoPartida e) {
        return switch (e) {
            case VITORIA -> "Vitória";
            case DERROTA_NAVE_DESTRUIDA -> "Nave destruída";
            case DERROTA_SEM_COMBUSTIVEL -> "Sem combustível";
            case ABORTADA -> "Abortada";
            case EM_ANDAMENTO -> "Em andamento";
        };
    }

    public Aba getAba() {
        return aba;
    }

    public Situacao getSituacao() {
        return situacao;
    }

    public List<String> getLinhas() {
        return linhas;
    }

    public String getMensagem() {
        return mensagem;
    }

    /** O reset só existe para o ranking local; nada do servidor é apagado. */
    public boolean permiteReset() {
        return aba == Aba.LOCAL;
    }
}
