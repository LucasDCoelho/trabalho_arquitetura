package missaomarte.servidor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class FormatoDeErroTest extends TesteBase {

    @Test
    void erroDeValidacaoUsaProblemJsonComCodigoEErrosNaRaiz() throws Exception {
        String corpo = postJson("/api/v1/auth/cadastro", "{\"nome\":\"a\",\"senha\":\"1\"}")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").isNotEmpty())
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"))
                .andExpect(jsonPath("$.erros[0].campo").value("nome"))
                .andExpect(jsonPath("$.erros[0].mensagem").isNotEmpty())
                .andExpect(jsonPath("$.properties").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<Map<String, Object>>read(corpo, "$")).doesNotContainKey("properties");
    }

    @Test
    void jsonMalformadoRetorna400() throws Exception {
        postJson("/api/v1/auth/login", "{nome:")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void corpoAusenteRetorna400() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
    }

    @Test
    void rotaInexistenteRetorna404() throws Exception {
        mvc.perform(get("/api/v1/nao-existe"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.codigo").value("NAO_ENCONTRADO"))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void metodoErradoRetorna405() throws Exception {
        mvc.perform(put("/api/v1/ranking"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.codigo").value("METODO_NAO_PERMITIDO"));
        mvc.perform(get("/api/v1/auth/login"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.codigo").value("METODO_NAO_PERMITIDO"));
    }

    @Test
    void contentTypeNaoSuportadoRetornaProblemaPadronizado() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/v1/auth/login").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
    }

    @Test
    void datasSaoSerializadasComoStringIso8601Utc() throws Exception {
        relogio.definir(java.time.Instant.parse("2026-03-04T05:06:07.089Z"));
        String token = cadastrar("Ana Silva");
        String partida = postJson("/api/v1/partidas", token, partidaJson("FACIL", "VITORIA", 1, 1))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Object registradaEm = JsonPath.read(partida, "$.registradaEm");
        assertThat(registradaEm).isInstanceOf(String.class).isEqualTo("2026-03-04T05:06:07.089Z");

        String ranking = mvc.perform(get("/api/v1/ranking")).andReturn().getResponse().getContentAsString();
        assertThat((Object) JsonPath.read(ranking, "$.itens[0].registradaEm")).isEqualTo("2026-03-04T05:06:07.089Z");
    }

    @Test
    void rotaErrorSemStatusRetorna404NoFormatoDoContrato() throws Exception {
        mvc.perform(get("/error"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.codigo").value("NAO_ENCONTRADO"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    void rotaErrorUsaOStatusRealDoContainer() throws Exception {
        mvc.perform(get("/error").requestAttr("jakarta.servlet.error.status_code", 500))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.codigo").value("ERRO_INTERNO"))
                .andExpect(jsonPath("$.status").value(500));
        mvc.perform(get("/error").requestAttr("jakarta.servlet.error.status_code", 999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("NAO_ENCONTRADO"));
    }
}
