package missaomarte.jogo.rede;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.partida.EstadoPartida;
import missaomarte.dominio.partida.ResumoPartida;
import missaomarte.jogo.rede.ServicoOnline.Callback;
import missaomarte.jogo.rede.ServicoOnline.ResultadoEnvio;
import org.junit.jupiter.api.Test;

class ServicoOnlineTest {

    private static final class ExecutorManual implements Executor {
        final Queue<Runnable> fila = new ArrayDeque<>();

        @Override
        public void execute(Runnable tarefa) {
            fila.add(tarefa);
        }

        void rodarTudo() {
            while (!fila.isEmpty()) {
                fila.remove().run();
            }
        }
    }

    /** Registra as chamadas; {@code proximaFalha} é lançada pela chamada seguinte. */
    private static class ClienteFalso implements ClienteApi {
        final List<String> chamadas = new ArrayList<>();
        RuntimeException proximaFalha;
        int contadorSessao;

        private void registrar(String chamada) {
            chamadas.add(chamada);
            if (proximaFalha != null) {
                RuntimeException falha = proximaFalha;
                proximaFalha = null;
                throw falha;
            }
        }

        @Override
        public Sessao cadastrar(String nome, String senha) {
            registrar("cadastrar:" + nome);
            return new Sessao("tok" + ++contadorSessao, Instant.EPOCH, 1, nome);
        }

        @Override
        public Sessao entrar(String nome, String senha) {
            registrar("entrar:" + nome);
            return new Sessao("tok" + ++contadorSessao, Instant.EPOCH, 1, nome + " Oficial");
        }

        @Override
        public void sair(String token) {
            registrar("sair:" + token);
        }

        @Override
        public void registrarPartida(String token, ResumoPartida resumo) {
            registrar("partida:" + token);
        }

        @Override
        public List<EntradaRankingGlobal> ranking(int limite) {
            registrar("ranking:" + limite);
            return List.of();
        }

        @Override
        public List<PartidaHistorico> minhasPartidas(String token, int limite) {
            registrar("minhas:" + token + ":" + limite);
            return List.of();
        }
    }

    private static final class Registro<T> implements Callback<T> {
        final List<T> sucessos = new ArrayList<>();
        final List<ApiException> falhas = new ArrayList<>();

        @Override
        public void sucesso(T valor) {
            sucessos.add(valor);
        }

        @Override
        public void falha(ApiException erro) {
            falhas.add(erro);
        }

        int total() {
            return sucessos.size() + falhas.size();
        }
    }

    private final ClienteFalso cliente = new ClienteFalso();
    private final ExecutorManual fundo = new ExecutorManual();
    private final ExecutorManual principal = new ExecutorManual();
    private final ServicoOnline servico = new ServicoOnline(cliente, fundo, principal);

    private void rodar() {
        fundo.rodarTudo();
        principal.rodarTudo();
    }

    private void conectar() {
        servico.entrar("Ana", "segredo123", new Registro<>());
        rodar();
    }

    private static ResumoPartida resumo(EstadoPartida estado) {
        return new ResumoPartida("Ana", Dificuldade.MEDIO, estado, 10, 5, 2, 30L);
    }

    private static ApiException expirado() {
        return new ApiException(ApiException.Tipo.NAO_AUTENTICADO, "expirou");
    }

    // ---------- threads ----------

    @Test
    void nadaDoClienteRodaAntesDoExecutorDeFundoECallbackPassaPeloPrincipal() {
        Registro<String> registro = new Registro<>();

        servico.entrar("Ana", "segredo123", registro);

        assertTrue(cliente.chamadas.isEmpty());
        assertEquals(1, fundo.fila.size());
        assertTrue(principal.fila.isEmpty());

        fundo.rodarTudo();

        assertEquals(List.of("entrar:Ana"), cliente.chamadas);
        assertEquals(0, registro.total(), "callback só pode rodar via principal");
        assertFalse(servico.estaConectado(), "a conta só é escrita na thread principal");
        assertEquals(1, principal.fila.size());

        principal.rodarTudo();

        assertEquals(List.of("Ana Oficial"), registro.sucessos);
        assertTrue(servico.estaConectado());
        assertEquals("Ana Oficial", servico.getNomeConta());
    }

    @Test
    void todasAsOperacoesRodamNoFundoEEntregamNoPrincipal() {
        conectar();
        cliente.chamadas.clear();
        Registro<ResultadoEnvio> envio = new Registro<>();
        Registro<List<EntradaRankingGlobal>> ranking = new Registro<>();
        Registro<List<PartidaHistorico>> minhas = new Registro<>();

        servico.enviarPartida(resumo(EstadoPartida.VITORIA), envio);
        servico.rankingGlobal(10, ranking);
        servico.minhasPartidas(7, minhas);

        assertTrue(cliente.chamadas.isEmpty());
        fundo.rodarTudo();
        assertEquals(0, envio.total() + ranking.total() + minhas.total());
        principal.rodarTudo();

        assertEquals(List.of(ResultadoEnvio.ENVIADA), envio.sucessos);
        assertEquals(1, ranking.sucessos.size());
        assertEquals(1, minhas.sucessos.size());
    }

    @Test
    void operacoesRespeitamAOrdemDeChamada() {
        conectar();
        cliente.chamadas.clear();
        List<String> entregas = new ArrayList<>();

        servico.enviarPartida(resumo(EstadoPartida.VITORIA),
                Callback.de(r -> entregas.add("envio"), e -> entregas.add("erro")));
        servico.minhasPartidas(3, Callback.de(r -> entregas.add("minhas"), e -> entregas.add("erro")));
        rodar();

        assertEquals(List.of("partida:tok1", "minhas:tok1:3"), cliente.chamadas);
        assertEquals(List.of("envio", "minhas"), entregas);
    }

    @Test
    void excecaoInesperadaNoFundoViraFalhaNoCallback() {
        cliente.proximaFalha = new IllegalStateException("bug");
        Registro<List<EntradaRankingGlobal>> registro = new Registro<>();

        servico.rankingGlobal(5, registro);
        rodar();

        assertEquals(1, registro.falhas.size());
        assertEquals(ApiException.Tipo.INDISPONIVEL, registro.falhas.get(0).getTipo());
        assertEquals(ApiException.MENSAGEM_INDISPONIVEL, registro.falhas.get(0).getMessage());
    }

    @Test
    void erroDaJvmNoFundoTambemViraFalha() {
        ClienteApi quebrado = new ClienteFalso() {
            @Override
            public List<EntradaRankingGlobal> ranking(int limite) {
                throw new AssertionError("erro");
            }
        };
        ServicoOnline s = new ServicoOnline(quebrado, fundo, principal);
        Registro<List<EntradaRankingGlobal>> registro = new Registro<>();

        s.rankingGlobal(5, registro);
        rodar();

        assertEquals(1, registro.falhas.size());
    }

    @Test
    void executorEncerradoViraFalhaNoCallback() {
        Executor encerrado = tarefa -> {
            throw new RejectedExecutionException();
        };
        ServicoOnline s = new ServicoOnline(cliente, encerrado, principal);
        Registro<List<EntradaRankingGlobal>> registro = new Registro<>();

        s.rankingGlobal(5, registro);
        principal.rodarTudo();

        assertEquals(1, registro.falhas.size());
    }

    // ---------- conta ----------

    @Test
    void cadastrarGuardaAConta() {
        Registro<String> registro = new Registro<>();

        servico.cadastrar("Bia", "segredo123", registro);
        rodar();

        assertEquals(List.of("Bia"), registro.sucessos);
        assertEquals("Bia", servico.getNomeConta());
    }

    @Test
    void falhaAoEntrarNaoConecta() {
        cliente.proximaFalha = new ApiException(ApiException.Tipo.RECUSADO, "Nome ou senha incorretos.");
        Registro<String> registro = new Registro<>();

        servico.entrar("Ana", "errada123", registro);
        rodar();

        assertEquals("Nome ou senha incorretos.", registro.falhas.get(0).getMessage());
        assertFalse(servico.estaConectado());
        assertNull(servico.getNomeConta());
    }

    @Test
    void sairLimpaNaHoraERevogaEmSegundoPlano() {
        conectar();
        cliente.chamadas.clear();

        servico.sair();

        assertFalse(servico.estaConectado());
        assertTrue(cliente.chamadas.isEmpty());
        fundo.rodarTudo();
        assertEquals(List.of("sair:tok1"), cliente.chamadas);
    }

    @Test
    void falhaAoRevogarEhIgnorada() {
        conectar();
        cliente.proximaFalha = new IllegalStateException("rede");

        servico.sair();
        rodar();

        assertFalse(servico.estaConectado());
        assertTrue(principal.fila.isEmpty());
    }

    @Test
    void sairSemContaNaoUsaARede() {
        servico.sair();
        assertTrue(fundo.fila.isEmpty());
    }

    @Test
    void loginQueTerminaDepoisDeSairNaoReconectaERevogaOToken() {
        Registro<String> registro = new Registro<>();
        servico.entrar("Ana", "segredo123", registro);

        servico.sair();
        rodar();
        fundo.rodarTudo();

        assertFalse(servico.estaConectado());
        assertEquals(1, registro.falhas.size());
        assertEquals(List.of("entrar:Ana", "sair:tok1"), cliente.chamadas);
    }

    @Test
    void loginCanceladoNaoConectaERevogaOTokenQueChegaDepois() {
        Registro<String> registro = new Registro<>();
        servico.entrar("Ana", "segredo123", registro);

        servico.cancelarAutenticacao();
        rodar();

        assertFalse(servico.estaConectado());
        assertNull(servico.getNomeConta());
        assertEquals(1, registro.falhas.size());
        assertTrue(registro.sucessos.isEmpty());
        fundo.rodarTudo();
        assertEquals(List.of("entrar:Ana", "sair:tok1"), cliente.chamadas);
        assertFalse(servico.estaConectado());
    }

    @Test
    void cadastroCanceladoComRespostaJaNaFilaPrincipalTambemEhDescartado() {
        Registro<String> registro = new Registro<>();
        servico.cadastrar("Bia", "segredo123", registro);
        fundo.rodarTudo(); // o servidor já respondeu; falta só a entrega na thread principal

        servico.cancelarAutenticacao();
        principal.rodarTudo();
        fundo.rodarTudo();

        assertFalse(servico.estaConectado());
        assertEquals(List.of("cadastrar:Bia", "sair:tok1"), cliente.chamadas);
    }

    @Test
    void loginCanceladoQueFalhaDepoisNaoRevogaNada() {
        cliente.proximaFalha = new ApiException(ApiException.Tipo.RECUSADO, "Nome ou senha incorretos.");
        Registro<String> registro = new Registro<>();
        servico.entrar("Ana", "errada123", registro);

        servico.cancelarAutenticacao();
        rodar();

        assertFalse(servico.estaConectado());
        assertEquals(List.of("entrar:Ana"), cliente.chamadas);
        assertEquals(1, registro.falhas.size());
    }

    @Test
    void cancelarSemLoginEmAndamentoNaoDerrubaAConta() {
        conectar();
        cliente.chamadas.clear();

        servico.cancelarAutenticacao();
        rodar();

        assertEquals("Ana Oficial", servico.getNomeConta());
        assertTrue(cliente.chamadas.isEmpty());
    }

    // ---------- expiração ----------

    @Test
    void naoAutenticadoAoEnviarPartidaLimpaAConta() {
        conectar();
        cliente.proximaFalha = expirado();
        Registro<ResultadoEnvio> registro = new Registro<>();

        servico.enviarPartida(resumo(EstadoPartida.VITORIA), registro);
        fundo.rodarTudo();
        assertTrue(servico.estaConectado(), "só a thread principal altera a conta");
        principal.rodarTudo();

        assertFalse(servico.estaConectado());
        assertEquals(ApiException.Tipo.NAO_AUTENTICADO, registro.falhas.get(0).getTipo());
    }

    @Test
    void naoAutenticadoEmMinhasPartidasLimpaAConta() {
        conectar();
        cliente.proximaFalha = expirado();

        servico.minhasPartidas(5, new Registro<>());
        rodar();

        assertFalse(servico.estaConectado());
    }

    @Test
    void outrasFalhasNaoLimpamAConta() {
        conectar();
        cliente.proximaFalha = ApiException.indisponivel(null);

        servico.enviarPartida(resumo(EstadoPartida.VITORIA), new Registro<>());
        rodar();

        assertTrue(servico.estaConectado());
    }

    @Test
    void naoAutenticadoAtrasadoDeTokenAntigoNaoDerrubaLoginNovo() {
        conectar();
        Registro<ResultadoEnvio> envio = new Registro<>();
        servico.enviarPartida(resumo(EstadoPartida.VITORIA), envio);
        Runnable envioAtrasado = fundo.fila.remove();

        servico.sair();
        servico.entrar("Bia", "segredo123", new Registro<>());
        rodar();
        cliente.proximaFalha = expirado();
        envioAtrasado.run();
        principal.rodarTudo();

        assertEquals("Bia Oficial", servico.getNomeConta());
        assertEquals(1, envio.falhas.size());
    }

    @Test
    void naoAutenticadoEmOperacaoPublicaNaoLimpaAConta() {
        conectar();
        cliente.proximaFalha = expirado();

        servico.rankingGlobal(5, new Registro<>());
        rodar();

        assertTrue(servico.estaConectado());
    }

    // ---------- convidado ----------

    @Test
    void convidadoNaoEnviaPartidaMasRecebeAvisoPeloPrincipal() {
        Registro<ResultadoEnvio> registro = new Registro<>();

        servico.enviarPartida(resumo(EstadoPartida.VITORIA), registro);

        assertEquals(0, registro.total());
        assertTrue(fundo.fila.isEmpty());
        principal.rodarTudo();
        assertEquals(List.of(ResultadoEnvio.NAO_ENVIADA), registro.sucessos);
        assertTrue(cliente.chamadas.isEmpty());
    }

    @Test
    void partidaEmAndamentoNuncaEhEnviada() {
        conectar();
        cliente.chamadas.clear();
        Registro<ResultadoEnvio> registro = new Registro<>();

        servico.enviarPartida(resumo(EstadoPartida.EM_ANDAMENTO), registro);
        rodar();

        assertEquals(List.of(ResultadoEnvio.NAO_ENVIADA), registro.sucessos);
        assertTrue(cliente.chamadas.isEmpty());
    }

    @Test
    void derrotaEAbortoTambemSaoEnviados() {
        conectar();
        cliente.chamadas.clear();

        servico.enviarPartida(resumo(EstadoPartida.DERROTA_NAVE_DESTRUIDA), new Registro<>());
        servico.enviarPartida(resumo(EstadoPartida.ABORTADA), new Registro<>());
        rodar();

        assertEquals(List.of("partida:tok1", "partida:tok1"), cliente.chamadas);
    }

    @Test
    void minhasPartidasSemContaFalhaSemUsarARede() {
        Registro<List<PartidaHistorico>> registro = new Registro<>();

        servico.minhasPartidas(5, registro);

        assertTrue(fundo.fila.isEmpty());
        assertEquals(0, registro.total());
        principal.rodarTudo();
        assertEquals(ApiException.Tipo.NAO_AUTENTICADO, registro.falhas.get(0).getTipo());
    }

    @Test
    void rankingGlobalNaoExigeConta() {
        Registro<List<EntradaRankingGlobal>> registro = new Registro<>();

        servico.rankingGlobal(10, registro);
        rodar();

        assertEquals(List.of("ranking:10"), cliente.chamadas);
        assertInstanceOf(List.class, registro.sucessos.get(0));
    }
}
