package missaomarte.jogo.rede;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.partida.EstadoPartida;
import missaomarte.dominio.partida.ResumoPartida;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/**
 * Cliente real contra servidor real. Só roda com o servidor no ar e a variável definida:
 * {@code MISSAO_MARTE_E2E_URL=http://localhost:8080 gradlew :jogo:test --tests '*E2ETest'}.
 */
@EnabledIfEnvironmentVariable(named = "MISSAO_MARTE_E2E_URL", matches = ".+")
class FluxoServidorRealE2ETest {
    private static final String SENHA = "senha-de-teste-é1";

    private final ClienteApi cliente = new ClienteHttp(System.getenv("MISSAO_MARTE_E2E_URL"));

    private static String nomeUnico() {
        return "Piloto Ação " + Long.toString(System.nanoTime() % 0xFFFF, 36);
    }

    private static ResumoPartida resumo(EstadoPartida estado, int pontuacao) {
        return new ResumoPartida("nome ignorado", Dificuldade.DIFICIL, estado, pontuacao, 12, 6, 34);
    }

    @Test
    void cadastroPartidaRankingHistoricoELogout() {
        String nome = nomeUnico();
        Sessao sessao = cliente.cadastrar(nome, SENHA);
        assertEquals(nome, sessao.nome());
        // Um ponto acima de qualquer dado anterior garante a primeira posição mesmo em banco reaproveitado.
        int pontuacao = cliente.ranking(1).stream().mapToInt(EntradaRankingGlobal::pontuacao).max().orElse(0) + 1;

        cliente.registrarPartida(sessao.token(), resumo(EstadoPartida.VITORIA, pontuacao));
        cliente.registrarPartida(sessao.token(), resumo(EstadoPartida.ABORTADA, pontuacao + 100));

        EntradaRankingGlobal primeira = cliente.ranking(1).get(0);
        assertEquals(nome, primeira.piloto(), "a autoria vem do token");
        assertEquals(pontuacao, primeira.pontuacao(), "partida abortada não entra no ranking");
        assertEquals(Dificuldade.DIFICIL, primeira.dificuldade());

        List<PartidaHistorico> historico = cliente.minhasPartidas(sessao.token(), 10);
        assertEquals(2, historico.size());
        assertEquals(EstadoPartida.ABORTADA, historico.get(0).estado(), "mais recente primeiro");

        Sessao outraSessao = cliente.entrar(nome.toUpperCase(java.util.Locale.ROOT), SENHA);
        assertEquals(nome, outraSessao.nome());

        cliente.sair(sessao.token());
        ApiException revogado = assertThrows(ApiException.class, () -> cliente.minhasPartidas(sessao.token(), 10));
        assertEquals(ApiException.Tipo.NAO_AUTENTICADO, revogado.getTipo());
        assertEquals(2, cliente.minhasPartidas(outraSessao.token(), 10).size(), "a outra sessão continua válida");
    }

    @Test
    void errosDoServidorChegamComoMensagensDoJogo() {
        String nome = nomeUnico();
        cliente.cadastrar(nome, SENHA);

        ApiException duplicado = assertThrows(ApiException.class, () -> cliente.cadastrar(nome, SENHA));
        assertEquals(ApiException.Tipo.RECUSADO, duplicado.getTipo());
        assertTrue(duplicado.getMessage().length() > 0);

        ApiException senhaErrada = assertThrows(ApiException.class, () -> cliente.entrar(nome, "outra-senha-123"));
        assertEquals(ApiException.Tipo.RECUSADO, senhaErrada.getTipo());

        ApiException invalido = assertThrows(ApiException.class, () -> cliente.cadastrar("ab", SENHA));
        assertEquals(ApiException.Tipo.RECUSADO, invalido.getTipo());
    }
}
