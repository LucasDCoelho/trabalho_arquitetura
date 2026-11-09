package missaomarte.jogo.rede;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import missaomarte.dominio.partida.EstadoPartida;
import missaomarte.dominio.partida.ResumoPartida;

/**
 * Ponte entre o jogo e a rede: cada operação roda o {@link ClienteApi} em {@code segundoPlano} e entrega
 * o resultado sempre via {@code principal}. Todos os métodos públicos devem ser chamados na thread
 * principal, a única que lê e escreve a conta atual.
 */
public class ServicoOnline {

    /** Recebe o resultado de uma operação, sempre na thread principal. */
    public interface Callback<T> {
        void sucesso(T valor);

        void falha(ApiException erro);

        static <T> Callback<T> de(Consumer<T> aoSucesso, Consumer<ApiException> aoFalhar) {
            return new Callback<>() {
                @Override
                public void sucesso(T valor) {
                    aoSucesso.accept(valor);
                }

                @Override
                public void falha(ApiException erro) {
                    aoFalhar.accept(erro);
                }
            };
        }
    }

    public enum ResultadoEnvio {
        ENVIADA,
        /** Sem conta conectada (ou partida não encerrada): nada foi à rede. */
        NAO_ENVIADA
    }

    private record Conta(String nome, String token) {
        @Override
        public String toString() {
            return "Conta[nome=" + nome + "]";
        }
    }

    private final ClienteApi cliente;
    private final Executor segundoPlano;
    private final Executor principal;
    private Conta conta;
    /** Muda a cada entrar/cadastrar/sair: um login que termina depois disso já foi superado. */
    private int geracaoConta;

    public ServicoOnline(ClienteApi cliente, Executor segundoPlano, Executor principal) {
        this.cliente = cliente;
        this.segundoPlano = segundoPlano;
        this.principal = principal;
    }

    public boolean estaConectado() {
        return conta != null;
    }

    /** Nome da conta conectada, ou {@code null} no modo convidado. */
    public String getNomeConta() {
        return conta == null ? null : conta.nome();
    }

    /** O sucesso entrega o nome oficial da conta, já guardada. */
    public void entrar(String nome, String senha, Callback<String> callback) {
        autenticar(() -> cliente.entrar(nome, senha), callback);
    }

    public void cadastrar(String nome, String senha, Callback<String> callback) {
        autenticar(() -> cliente.cadastrar(nome, senha), callback);
    }

    private void autenticar(Supplier<Sessao> operacao, Callback<String> callback) {
        int geracao = ++geracaoConta;
        executar(null, operacao, Callback.de(sessao -> {
            if (geracao != geracaoConta) {
                revogar(sessao.token());
                callback.falha(new ApiException(ApiException.Tipo.RECUSADO, "Conexão cancelada."));
                return;
            }
            conta = new Conta(sessao.nome(), sessao.token());
            callback.sucesso(sessao.nome());
        }, callback::falha));
    }

    /**
     * Desiste do entrar/cadastrar em andamento: a conta continua como está e o token que chegar depois é
     * revogado. Sem isto, um login abandonado terminaria durante uma partida iniciada como convidado.
     */
    public void cancelarAutenticacao() {
        geracaoConta++;
    }

    /** Limpa a conta na hora; a revogação no servidor é melhor esforço. */
    public void sair() {
        geracaoConta++;
        if (conta != null) {
            String token = conta.token();
            conta = null;
            revogar(token);
        }
    }

    private void revogar(String token) {
        try {
            segundoPlano.execute(() -> {
                try {
                    cliente.sair(token);
                } catch (Throwable ignorada) {
                    // Localmente a sessão já acabou; no servidor o token expira sozinho.
                }
            });
        } catch (RejectedExecutionException ignorada) {
            // Jogo encerrando.
        }
    }

    public void enviarPartida(ResumoPartida resumo, Callback<ResultadoEnvio> callback) {
        Conta usada = conta;
        if (usada == null || resumo.estado() == EstadoPartida.EM_ANDAMENTO) {
            principal.execute(() -> callback.sucesso(ResultadoEnvio.NAO_ENVIADA));
            return;
        }
        executar(usada, () -> {
            cliente.registrarPartida(usada.token(), resumo);
            return ResultadoEnvio.ENVIADA;
        }, callback);
    }

    public void rankingGlobal(int limite, Callback<List<EntradaRankingGlobal>> callback) {
        executar(null, () -> cliente.ranking(limite), callback);
    }

    public void minhasPartidas(int limite, Callback<List<PartidaHistorico>> callback) {
        Conta usada = conta;
        if (usada == null) {
            principal.execute(() -> callback.falha(
                    new ApiException(ApiException.Tipo.NAO_AUTENTICADO, "Entre na sua conta para ver suas partidas.")));
            return;
        }
        executar(usada, () -> cliente.minhasPartidas(usada.token(), limite), callback);
    }

    /** @param usada conta cujo token a operação usa, ou {@code null} se ela é pública */
    private <T> void executar(Conta usada, Supplier<T> operacao, Callback<T> callback) {
        Runnable tarefa = () -> {
            T resultado;
            try {
                resultado = operacao.get();
            } catch (Throwable erro) {
                ApiException falha = comoApiException(erro);
                principal.execute(() -> entregarFalha(usada, falha, callback));
                return;
            }
            principal.execute(() -> callback.sucesso(resultado));
        };
        try {
            segundoPlano.execute(tarefa);
        } catch (RejectedExecutionException e) {
            principal.execute(() -> callback.falha(ApiException.indisponivel(e)));
        }
    }

    private void entregarFalha(Conta usada, ApiException falha, Callback<?> callback) {
        // Compara com a conta usada: a resposta atrasada de um token antigo não derruba um login mais novo.
        if (falha.getTipo() == ApiException.Tipo.NAO_AUTENTICADO && usada != null && usada == conta) {
            conta = null;
        }
        callback.falha(falha);
    }

    private static ApiException comoApiException(Throwable erro) {
        return erro instanceof ApiException api ? api : ApiException.indisponivel(erro);
    }
}
