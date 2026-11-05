package missaomarte.aplicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.partida.EstadoPartida;
import missaomarte.dominio.partida.ResumoPartida;
import missaomarte.infra.RankingEmMemoria;
import org.junit.jupiter.api.Test;

class ServicoRankingTest {
    private final Clock relogio = Clock.fixed(Instant.parse("2026-11-04T15:30:00Z"), ZoneOffset.UTC);
    private final RankingEmMemoria repo = new RankingEmMemoria();
    private final ServicoRanking servico = new ServicoRanking(repo, relogio);

    private static ResumoPartida resumo(String piloto, EstadoPartida estado, int pontos) {
        return new ResumoPartida(piloto, Dificuldade.MEDIO, estado, pontos, 10, 5, 60);
    }

    @Test
    void somenteVitoriasEntramNoRanking() {
        servico.registrar(resumo("A", EstadoPartida.ABORTADA, 10));
        servico.registrar(resumo("B", EstadoPartida.DERROTA_NAVE_DESTRUIDA, 10));
        servico.registrar(resumo("C", EstadoPartida.DERROTA_SEM_COMBUSTIVEL, 10));
        assertTrue(repo.listar().isEmpty());

        servico.registrar(resumo("D", EstadoPartida.VITORIA, 10));
        assertEquals(1, repo.listar().size());
        assertEquals(LocalDateTime.of(2026, 11, 4, 15, 30), repo.listar().get(0).dataHora());
    }

    @Test
    void topOrdenaPorPontuacaoELimitaACinco() {
        int[] pontos = { 10, 50, 30, 50, 20, 40 };
        for (int i = 0; i < pontos.length; i++) {
            servico.registrar(resumo("P" + i, EstadoPartida.VITORIA, pontos[i]));
        }

        List<RegistroRanking> top = servico.top();

        assertEquals(5, top.size());
        assertEquals(List.of("P1", "P3", "P5", "P2", "P4"),
                top.stream().map(RegistroRanking::piloto).toList()); // empate mantém ordem de chegada
    }

    @Test
    void limparEsvaziaORanking() {
        servico.registrar(resumo("A", EstadoPartida.VITORIA, 10));
        servico.limpar();
        assertTrue(servico.top().isEmpty());
    }
}
