package missaomarte.servidor;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import missaomarte.servidor.persistencia.PartidaRepositorio;
import missaomarte.servidor.persistencia.SessaoTokenRepositorio;
import missaomarte.servidor.persistencia.UsuarioRepositorio;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:testes;DB_CLOSE_DELAY=-1;MODE=PostgreSQL")
@AutoConfigureMockMvc
@Import(TesteBase.ConfiguracaoRelogio.class)
abstract class TesteBase {

    static final String SENHA = "senha-segura-1";

    @TestConfiguration
    static class ConfiguracaoRelogio {
        @Bean
        @Primary
        RelogioMutavel relogioMutavel() {
            return new RelogioMutavel();
        }
    }

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected RelogioMutavel relogio;
    @Autowired
    protected UsuarioRepositorio usuarios;
    @Autowired
    protected SessaoTokenRepositorio sessoes;
    @Autowired
    protected PartidaRepositorio partidas;

    @BeforeEach
    void limparBanco() {
        partidas.deleteAll();
        sessoes.deleteAll();
        usuarios.deleteAll();
        relogio.definir(RelogioMutavel.INICIO);
    }

    protected ResultActions postJson(String url, String json) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected ResultActions postJson(String url, String token, String json) throws Exception {
        return mvc.perform(post(url).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected String cadastrar(String nome) throws Exception {
        String corpo = postJson("/api/v1/auth/cadastro",
                "{\"nome\":\"" + nome + "\",\"senha\":\"" + SENHA + "\"}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(corpo, "$.token");
    }

    protected static String partidaJson(String dificuldade, String estado, int pontuacao, long tempo) {
        return """
                {"dificuldade":"%s","estado":"%s","pontuacao":%d,"movimentos":10,
                 "passageirosResgatados":3,"tempoSegundos":%d}""".formatted(dificuldade, estado, pontuacao, tempo);
    }

    protected void registrar(String token, String dificuldade, String estado, int pontuacao, long tempo)
            throws Exception {
        postJson("/api/v1/partidas", token, partidaJson(dificuldade, estado, pontuacao, tempo))
                .andExpect(status().isCreated());
    }
}
