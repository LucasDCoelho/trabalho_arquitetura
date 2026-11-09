package missaomarte.servidor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class IdempotenciaTest extends TesteBase {

    private ResultActions postComChave(String token, String chave, String json) throws Exception {
        return mvc.perform(post("/api/v1/partidas").header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", chave).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static long id(ResultActions r) throws Exception {
        return ((Number) JsonPath.read(r.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }

    @Test
    void mesmaChaveDevolve200ComAMesmaPartidaSemGravarOutra() throws Exception {
        String ana = cadastrar("Ana");
        String chave = UUID.randomUUID().toString();
        String json = partidaJson("INSANO", "VITORIA", 100, 30);

        long primeira = id(postComChave(ana, chave, json).andExpect(status().isCreated()));
        long segunda = id(postComChave(ana, chave, json).andExpect(status().isOk())
                .andExpect(jsonPath("$.piloto").value("Ana")));

        assertThat(segunda).isEqualTo(primeira);
        assertThat(partidas.count()).isEqualTo(1);
        mvc.perform(get("/api/v1/ranking")).andExpect(jsonPath("$.itens.length()").value(1));
        mvc.perform(get("/api/v1/partidas/minhas").header("Authorization", "Bearer " + ana))
                .andExpect(jsonPath("$.itens.length()").value(1));
    }

    @Test
    void corpoDiferenteComChaveRepetidaDevolveAOriginal() throws Exception {
        String ana = cadastrar("Ana");
        String chave = UUID.randomUUID().toString();

        long primeira = id(postComChave(ana, chave, partidaJson("FACIL", "VITORIA", 100, 30))
                .andExpect(status().isCreated()));
        postComChave(ana, chave, partidaJson("DIFICIL", "ABORTADA", 7, 99))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(primeira))
                .andExpect(jsonPath("$.dificuldade").value("FACIL"))
                .andExpect(jsonPath("$.pontuacao").value(100));
        assertThat(partidas.count()).isEqualTo(1);
    }

    @Test
    void chaveEmMaiusculasEhAMesmaChave() throws Exception {
        String ana = cadastrar("Ana");
        String chave = UUID.randomUUID().toString();
        String json = partidaJson("FACIL", "VITORIA", 1, 1);
        postComChave(ana, chave, json).andExpect(status().isCreated());
        postComChave(ana, chave.toUpperCase(), json).andExpect(status().isOk());
        assertThat(partidas.count()).isEqualTo(1);
    }

    @Test
    void chaveQueNaoEUuidRetorna400NoFormatoDeDadosInvalidos() throws Exception {
        String ana = cadastrar("Ana");
        for (String ruim : new String[] {"abc", "1-1-1-1-1", UUID.randomUUID() + "x", " "}) {
            postComChave(ana, ruim, partidaJson("FACIL", "VITORIA", 1, 1))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"))
                    .andExpect(jsonPath("$.erros[0].campo").value("Idempotency-Key"));
        }
        assertThat(partidas.count()).isZero();
    }

    @Test
    void usuariosDiferentesPodemUsarAMesmaChave() throws Exception {
        String ana = cadastrar("Ana");
        String beto = cadastrar("Beto");
        String chave = UUID.randomUUID().toString();
        String json = partidaJson("FACIL", "VITORIA", 1, 1);

        long daAna = id(postComChave(ana, chave, json).andExpect(status().isCreated()));
        long doBeto = id(postComChave(beto, chave, json).andExpect(status().isCreated()));

        assertThat(doBeto).isNotEqualTo(daAna);
        assertThat(partidas.count()).isEqualTo(2);
    }

    @Test
    void semCabecalhoCadaRequisicaoGravaUmaPartida() throws Exception {
        String ana = cadastrar("Ana");
        registrar(ana, "FACIL", "VITORIA", 1, 1);
        registrar(ana, "FACIL", "VITORIA", 1, 1);
        assertThat(partidas.count()).isEqualTo(2);
    }

    @Test
    void healthDoActuatorRespondeSemTokenESemDetalhes() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
    }
}
