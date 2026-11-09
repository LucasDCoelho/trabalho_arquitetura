package missaomarte.servidor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class AcessoAutenticadoTest extends TesteBase {

    private void esperarNaoAutenticado(ResultActions r) throws Exception {
        r.andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.codigo").value("NAO_AUTENTICADO"));
    }

    @Test
    void semTokenRetorna401() throws Exception {
        esperarNaoAutenticado(mvc.perform(get("/api/v1/partidas/minhas")));
        esperarNaoAutenticado(postJson("/api/v1/partidas", partidaJson("FACIL", "VITORIA", 10, 5)));
        esperarNaoAutenticado(mvc.perform(post("/api/v1/auth/logout")));
    }

    @Test
    void tokenInvalidoOuEsquemaErradoRetorna401() throws Exception {
        String token = cadastrar("Ana Silva");
        esperarNaoAutenticado(mvc.perform(get("/api/v1/partidas/minhas").header("Authorization", "Bearer lixo")));
        esperarNaoAutenticado(mvc.perform(get("/api/v1/partidas/minhas").header("Authorization", "Bearer ")));
        esperarNaoAutenticado(mvc.perform(get("/api/v1/partidas/minhas").header("Authorization", "Basic " + token)));
        esperarNaoAutenticado(mvc.perform(get("/api/v1/partidas/minhas").header("Authorization", token)));
    }

    @Test
    void semTokenNaoVazaValidacaoDoCorpo() throws Exception {
        esperarNaoAutenticado(postJson("/api/v1/partidas", "{}"));
    }

    @Test
    void tokenValidoFuncionaEEsquemaIgnoraCaixa() throws Exception {
        String token = cadastrar("Ana Silva");
        mvc.perform(get("/api/v1/partidas/minhas").header("Authorization", "bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void tokenExpiradoERejeitadoEApagado() throws Exception {
        String token = cadastrar("Ana Silva");
        relogio.avancar(Duration.ofDays(7).minusSeconds(1));
        mvc.perform(get("/api/v1/partidas/minhas").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        relogio.avancar(Duration.ofSeconds(1));
        esperarNaoAutenticado(mvc.perform(get("/api/v1/partidas/minhas").header("Authorization", "Bearer " + token)));
        assertThat(sessoes.count()).isZero();
    }

    @Test
    void logoutRevogaOTokenAtualSemAfetarOutros() throws Exception {
        String token = cadastrar("Ana Silva");
        String outro = cadastrar("Beto");

        mvc.perform(post("/api/v1/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        esperarNaoAutenticado(mvc.perform(get("/api/v1/partidas/minhas").header("Authorization", "Bearer " + token)));
        mvc.perform(get("/api/v1/partidas/minhas").header("Authorization", "Bearer " + outro))
                .andExpect(status().isOk());
    }
}
