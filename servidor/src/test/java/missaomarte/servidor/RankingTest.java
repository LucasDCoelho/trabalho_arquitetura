package missaomarte.servidor;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class RankingTest extends TesteBase {

    @Test
    void rankingVazioERespondidoSemAutenticacao() throws Exception {
        mvc.perform(get("/api/v1/ranking"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens.length()").value(0));
    }

    @Test
    void ordenaPorPontuacaoTempoERegistroEPosicaoComecaEmUm() throws Exception {
        String ana = cadastrar("Ana");
        String beto = cadastrar("Beto");
        String cida = cadastrar("Cida");

        registrar(ana, "FACIL", "VITORIA", 100, 50);   // empate total com a da Cida: Ana veio antes
        relogio.avancar(Duration.ofMinutes(1));
        registrar(cida, "FACIL", "VITORIA", 100, 50);
        registrar(beto, "FACIL", "VITORIA", 100, 40);  // mais rapido
        registrar(beto, "MEDIO", "VITORIA", 300, 500); // maior pontuacao

        mvc.perform(get("/api/v1/ranking"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens.length()").value(4))
                .andExpect(jsonPath("$.itens[0].posicao").value(1))
                .andExpect(jsonPath("$.itens[0].piloto").value("Beto"))
                .andExpect(jsonPath("$.itens[0].pontuacao").value(300))
                .andExpect(jsonPath("$.itens[0].dificuldade").value("MEDIO"))
                .andExpect(jsonPath("$.itens[0].passageirosResgatados").value(3))
                .andExpect(jsonPath("$.itens[0].registradaEm").value("2026-01-01T12:01:00Z"))
                .andExpect(jsonPath("$.itens[1].posicao").value(2))
                .andExpect(jsonPath("$.itens[1].piloto").value("Beto"))
                .andExpect(jsonPath("$.itens[1].tempoSegundos").value(40))
                .andExpect(jsonPath("$.itens[2].posicao").value(3))
                .andExpect(jsonPath("$.itens[2].piloto").value("Ana"))
                .andExpect(jsonPath("$.itens[3].posicao").value(4))
                .andExpect(jsonPath("$.itens[3].piloto").value("Cida"));
    }

    @Test
    void aceitaPartidaInsanoEFiltraRankingPorInsano() throws Exception {
        String ana = cadastrar("Ana");
        registrar(ana, "FACIL", "VITORIA", 900, 10);
        registrar(ana, "INSANO", "VITORIA", 50, 10);

        mvc.perform(get("/api/v1/ranking").param("dificuldade", "INSANO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens.length()").value(1))
                .andExpect(jsonPath("$.itens[0].dificuldade").value("INSANO"))
                .andExpect(jsonPath("$.itens[0].pontuacao").value(50));
    }

    @Test
    void desempataPorIdQuandoTudoMaisEIgual() throws Exception {
        String ana = cadastrar("Ana");
        String beto = cadastrar("Beto");
        registrar(beto, "FACIL", "VITORIA", 10, 10);
        registrar(ana, "FACIL", "VITORIA", 10, 10);

        mvc.perform(get("/api/v1/ranking"))
                .andExpect(jsonPath("$.itens[0].piloto").value("Beto"))
                .andExpect(jsonPath("$.itens[1].piloto").value("Ana"));
    }

    @Test
    void excluiPartidasQueNaoSaoVitoria() throws Exception {
        String ana = cadastrar("Ana");
        registrar(ana, "FACIL", "DERROTA_NAVE_DESTRUIDA", 9999, 1);
        registrar(ana, "FACIL", "DERROTA_SEM_COMBUSTIVEL", 9999, 1);
        registrar(ana, "FACIL", "ABORTADA", 9999, 1);
        registrar(ana, "FACIL", "VITORIA", 5, 1);

        mvc.perform(get("/api/v1/ranking"))
                .andExpect(jsonPath("$.itens.length()").value(1))
                .andExpect(jsonPath("$.itens[0].pontuacao").value(5));
    }

    @Test
    void filtraPorDificuldade() throws Exception {
        String ana = cadastrar("Ana");
        registrar(ana, "FACIL", "VITORIA", 10, 1);
        registrar(ana, "MEDIO", "VITORIA", 20, 1);
        registrar(ana, "DIFICIL", "VITORIA", 30, 1);

        mvc.perform(get("/api/v1/ranking?dificuldade=MEDIO"))
                .andExpect(jsonPath("$.itens.length()").value(1))
                .andExpect(jsonPath("$.itens[0].posicao").value(1))
                .andExpect(jsonPath("$.itens[0].pontuacao").value(20));
    }

    @Test
    void respeitaLimitePadraoEExplicito() throws Exception {
        String ana = cadastrar("Ana");
        for (int i = 1; i <= 12; i++) {
            registrar(ana, "FACIL", "VITORIA", i, 1);
        }
        mvc.perform(get("/api/v1/ranking")).andExpect(jsonPath("$.itens.length()").value(10));
        mvc.perform(get("/api/v1/ranking?limite=3"))
                .andExpect(jsonPath("$.itens.length()").value(3))
                .andExpect(jsonPath("$.itens[2].pontuacao").value(10));
        mvc.perform(get("/api/v1/ranking?limite=100")).andExpect(jsonPath("$.itens.length()").value(12));
    }

    @Test
    void parametrosInvalidosRetornam400() throws Exception {
        for (String consulta : new String[]{"limite=0", "limite=101", "limite=abc", "dificuldade=X",
                "dificuldade=facil"}) {
            mvc.perform(get("/api/v1/ranking?" + consulta))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
        }
    }
}
