package missaomarte.servidor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class PartidaTest extends TesteBase {

    @Test
    void registraPartidaComAutoriaDoToken() throws Exception {
        String token = cadastrar("Ana Silva");
        postJson("/api/v1/partidas", token, partidaJson("MEDIO", "VITORIA", 500, 90))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.piloto").value("Ana Silva"))
                .andExpect(jsonPath("$.dificuldade").value("MEDIO"))
                .andExpect(jsonPath("$.estado").value("VITORIA"))
                .andExpect(jsonPath("$.pontuacao").value(500))
                .andExpect(jsonPath("$.movimentos").value(10))
                .andExpect(jsonPath("$.passageirosResgatados").value(3))
                .andExpect(jsonPath("$.tempoSegundos").value(90))
                .andExpect(jsonPath("$.registradaEm").value("2026-01-01T12:00:00Z"));
    }

    @Test
    void corpoNaoDefineAutoria() throws Exception {
        String token = cadastrar("Ana Silva");
        cadastrar("Beto");
        postJson("/api/v1/partidas", token, """
                {"piloto":"Beto","usuarioId":999,"dificuldade":"FACIL","estado":"VITORIA","pontuacao":1,
                 "movimentos":1,"passageirosResgatados":1,"tempoSegundos":1}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.piloto").value("Ana Silva"));
        assertThat(partidas.findAll()).singleElement()
                .satisfies(p -> assertThat(p.getUsuario().getId())
                        .isEqualTo(usuarios.findByNomeNormalizado("ana silva").orElseThrow().getId()));
    }

    @Test
    void aceitaLimitesDoContrato() throws Exception {
        String token = cadastrar("Ana Silva");
        postJson("/api/v1/partidas", token, """
                {"dificuldade":"DIFICIL","estado":"ABORTADA","pontuacao":-1000000,"movimentos":0,
                 "passageirosResgatados":0,"tempoSegundos":0}""").andExpect(status().isCreated());
        postJson("/api/v1/partidas", token, """
                {"dificuldade":"DIFICIL","estado":"DERROTA_SEM_COMBUSTIVEL","pontuacao":1000000,"movimentos":1000000,
                 "passageirosResgatados":1000,"tempoSegundos":86400}""").andExpect(status().isCreated());
    }

    @Test
    void rejeitaValoresForaDasFaixas() throws Exception {
        String token = cadastrar("Ana Silva");
        String[][] casos = {
                {"pontuacao", "1000001"}, {"pontuacao", "-1000001"}, {"movimentos", "-1"},
                {"movimentos", "1000001"}, {"passageirosResgatados", "-1"}, {"passageirosResgatados", "1001"},
                {"tempoSegundos", "-1"}, {"tempoSegundos", "86401"},
        };
        for (String[] caso : casos) {
            postJson("/api/v1/partidas", token, corpoCom(caso[0], caso[1]))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"))
                    .andExpect(jsonPath("$.erros[0].campo").value(caso[0]));
        }
        assertThat(partidas.count()).isZero();
    }

    @Test
    void rejeitaCamposObrigatoriosNulosOuAusentes() throws Exception {
        String token = cadastrar("Ana Silva");
        postJson("/api/v1/partidas", token, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.length()").value(6));
        for (String campo : new String[]{"dificuldade", "estado", "pontuacao", "movimentos",
                "passageirosResgatados", "tempoSegundos"}) {
            postJson("/api/v1/partidas", token, corpoCom(campo, "null"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.erros[0].campo").value(campo));
        }
    }

    @Test
    void rejeitaEnumsInvalidosETiposErrados() throws Exception {
        String token = cadastrar("Ana Silva");
        for (String[] caso : new String[][]{
                {"estado", "\"EM_ANDAMENTO\""}, {"estado", "\"QUALQUER\""}, {"dificuldade", "\"EXTREMO\""},
                {"dificuldade", "\"facil\""}, {"pontuacao", "\"abc\""}, {"pontuacao", "1.5"},
                {"dificuldade", "0"}, {"estado", "0"}, {"pontuacao", "\"10\""}, {"tempoSegundos", "\"10\""}}) {
            postJson("/api/v1/partidas", token, corpoCom(caso[0], caso[1]))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
        }
        postJson("/api/v1/partidas", token, "{ nao e json").andExpect(status().isBadRequest());
        assertThat(partidas.count()).isZero();
    }

    @Test
    void historicoTrazSoDoUsuarioDoMaisRecenteParaOMaisAntigo() throws Exception {
        String ana = cadastrar("Ana Silva");
        String beto = cadastrar("Beto");
        registrar(ana, "FACIL", "VITORIA", 1, 1);
        relogio.avancar(Duration.ofMinutes(1));
        registrar(beto, "FACIL", "VITORIA", 99, 1);
        registrar(ana, "MEDIO", "DERROTA_NAVE_DESTRUIDA", 2, 1);
        relogio.avancar(Duration.ofMinutes(1));
        registrar(ana, "DIFICIL", "ABORTADA", 3, 1);

        mvc.perform(get("/api/v1/partidas/minhas").header("Authorization", "Bearer " + ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens.length()").value(3))
                .andExpect(jsonPath("$.itens[0].pontuacao").value(3))
                .andExpect(jsonPath("$.itens[1].pontuacao").value(2))
                .andExpect(jsonPath("$.itens[2].pontuacao").value(1))
                .andExpect(jsonPath("$.itens[*].piloto").value(org.hamcrest.Matchers.everyItem(
                        org.hamcrest.Matchers.is("Ana Silva"))));

        mvc.perform(get("/api/v1/partidas/minhas").header("Authorization", "Bearer " + beto))
                .andExpect(jsonPath("$.itens.length()").value(1))
                .andExpect(jsonPath("$.itens[0].pontuacao").value(99));
    }

    @Test
    void historicoRespeitaLimiteEValidaParametro() throws Exception {
        String ana = cadastrar("Ana Silva");
        for (int i = 1; i <= 12; i++) {
            registrar(ana, "FACIL", "VITORIA", i, 1);
        }
        var auth = "Bearer " + ana;
        mvc.perform(get("/api/v1/partidas/minhas").header("Authorization", auth))
                .andExpect(jsonPath("$.itens.length()").value(10));
        mvc.perform(get("/api/v1/partidas/minhas?limite=2").header("Authorization", auth))
                .andExpect(jsonPath("$.itens.length()").value(2))
                .andExpect(jsonPath("$.itens[0].pontuacao").value(12));
        for (String ruim : new String[]{"0", "101", "-1", "abc"}) {
            mvc.perform(get("/api/v1/partidas/minhas?limite=" + ruim).header("Authorization", auth))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
        }
    }

    private static String corpoCom(String campo, String valor) {
        var valores = new java.util.LinkedHashMap<String, String>();
        valores.put("dificuldade", "\"FACIL\"");
        valores.put("estado", "\"VITORIA\"");
        valores.put("pontuacao", "10");
        valores.put("movimentos", "10");
        valores.put("passageirosResgatados", "1");
        valores.put("tempoSegundos", "10");
        valores.put(campo, valor);
        var sb = new StringBuilder("{");
        valores.forEach((k, v) -> sb.append(sb.length() > 1 ? "," : "").append('"').append(k).append("\":").append(v));
        return sb.append('}').toString();
    }
}
