package missaomarte.jogo.rede;

import java.util.List;
import missaomarte.dominio.partida.ResumoPartida;

/**
 * Operações síncronas da API de ranking ({@code docs/api/openapi.yaml}). Bloqueiam a thread que chama:
 * o jogo só as usa por meio de {@link ServicoOnline}. Toda falha chega como {@link ApiException}.
 */
public interface ClienteApi {
    Sessao cadastrar(String nome, String senha);

    Sessao entrar(String nome, String senha);

    void sair(String token);

    /** O piloto do resumo não é enviado: a autoria da partida vem do token. */
    void registrarPartida(String token, ResumoPartida resumo);

    List<EntradaRankingGlobal> ranking(int limite);

    List<PartidaHistorico> minhasPartidas(String token, int limite);
}
