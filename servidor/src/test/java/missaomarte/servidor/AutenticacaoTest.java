package missaomarte.servidor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import missaomarte.servidor.aplicacao.ServicoAutenticacao;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class AutenticacaoTest extends TesteBase {

    private static String credenciais(String nome, String senha) {
        return "{\"nome\":\"" + nome + "\",\"senha\":\"" + senha + "\"}";
    }

    @Test
    void cadastroFelizDevolveSessaoComTokenEUsuario() throws Exception {
        postJson("/api/v1/auth/cadastro", credenciais("  Ana Silva ", SENHA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.expiraEm").value("2026-01-08T12:00:00Z"))
                .andExpect(jsonPath("$.usuario.id").isNumber())
                .andExpect(jsonPath("$.usuario.nome").value("Ana Silva"));
    }

    @Test
    void cadastroComNomeRepetidoEmOutraCaixaRetorna409() throws Exception {
        cadastrar("Ana Silva");
        postJson("/api/v1/auth/cadastro", credenciais("ANA SILVA", SENHA))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.codigo").value("NOME_EM_USO"));
        assertThat(usuarios.count()).isEqualTo(1);
    }

    @Test
    void cadastroEquivaleFormasUnicodeCanonicas() throws Exception {
        cadastrar("José Lima");
        postJson("/api/v1/auth/cadastro", credenciais("José Lima", SENHA))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("NOME_EM_USO"));
    }

    @Test
    void cadastroValidaNome() throws Exception {
        for (String nome : new String[]{"ab", "  ab  ", "-abc", "abc_def", "abcdefghijklmnopq", "abç@x", ""}) {
            postJson("/api/v1/auth/cadastro", credenciais(nome, SENHA))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"))
                    .andExpect(jsonPath("$.erros[0].campo").value("nome"));
        }
        assertThat(usuarios.count()).isZero();
    }

    @Test
    void cadastroAceitaNomeNosLimitesEComAcentos() throws Exception {
        cadastrar("João");
        cadastrar("abcdefghijklmnop");
        cadastrar("A.b-c d");
    }

    @Test
    void cadastroValidaSenha() throws Exception {
        postJson("/api/v1/auth/cadastro", credenciais("Ana Silva", "curta12"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("senha"));
        // 37 caracteres de 2 bytes = 74 bytes
        postJson("/api/v1/auth/cadastro", credenciais("Ana Silva", "ç".repeat(37)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("senha"));
        // 36 caracteres de 2 bytes = 72 bytes, aceito
        postJson("/api/v1/auth/cadastro", credenciais("Ana Silva", "ç".repeat(36)))
                .andExpect(status().isCreated());
    }

    @Test
    void cadastroSemCamposRetornaErrosPorCampo() throws Exception {
        postJson("/api/v1/auth/cadastro", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"))
                .andExpect(jsonPath("$.erros.length()").value(2))
                .andExpect(jsonPath("$.erros[0].campo").value("nome"))
                .andExpect(jsonPath("$.erros[1].campo").value("senha"));
    }

    @Test
    void senhaEArmazenadaComBCryptETokenSoComoHash() throws Exception {
        String corpo = postJson("/api/v1/auth/cadastro", credenciais("Ana Silva", SENHA))
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(corpo, "$.token");

        var usuario = usuarios.findAll().get(0);
        assertThat(usuario.getSenhaHash()).isNotEqualTo(SENHA).startsWith("$2");
        assertThat(usuario.getNomeNormalizado()).isEqualTo("ana silva");

        var sessao = sessoes.findAll().get(0);
        assertThat(sessao.getTokenHash()).isNotEqualTo(token).isEqualTo(ServicoAutenticacao.hashDe(token))
                .hasSize(64);
        assertThat(token).hasSize(43); // 32 bytes em base64url sem padding
    }

    @Test
    void loginCertoAbreSessaoNova() throws Exception {
        String primeiro = cadastrar("Ana Silva");
        String corpo = postJson("/api/v1/auth/login", credenciais("ana silva", SENHA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.nome").value("Ana Silva"))
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andReturn().getResponse().getContentAsString();
        assertThat((String) JsonPath.read(corpo, "$.token")).isNotEqualTo(primeiro);
    }

    @Test
    void loginComFalhasTemSempreAMesmaResposta401() throws Exception {
        cadastrar("Ana Silva");
        String[] corpos = {
                credenciais("Ana Silva", "senha-errada-1"),
                credenciais("Ninguem", SENHA),
                credenciais("!!", SENHA),
                credenciais("Ana Silva", "x".repeat(100)),
        };
        String esperado = null;
        for (String corpo : corpos) {
            String resposta = postJson("/api/v1/auth/login", corpo)
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.codigo").value("CREDENCIAIS_INVALIDAS"))
                    .andReturn().getResponse().getContentAsString();
            String comparavel = JsonPath.read(resposta, "$.detail") + "|" + JsonPath.read(resposta, "$.title");
            if (esperado == null) {
                esperado = comparavel;
            }
            assertThat(comparavel).isEqualTo(esperado);
        }
    }

    @Test
    void loginComCamposAusentesOuEmBrancoRetorna400() throws Exception {
        postJson("/api/v1/auth/login", "{}").andExpect(status().isBadRequest());
        postJson("/api/v1/auth/login", credenciais("  ", SENHA)).andExpect(status().isBadRequest());
        postJson("/api/v1/auth/login", credenciais("Ana", "   ")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
    }

    @Test
    void cadastroRejeitaSenhaSoDeEspacos() throws Exception {
        postJson("/api/v1/auth/cadastro", credenciais("Ana Silva", " ".repeat(10)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"))
                .andExpect(jsonPath("$.erros[0].campo").value("senha"));
        assertThat(usuarios.count()).isZero();
    }

    @Test
    void cadastroRejeitaNomeComMaisDe16CharsMesmoComCaracteresSuplementares() throws Exception {
        String nome = new String(Character.toChars(0x1D49C)).repeat(16); // 16 code points, 32 chars
        postJson("/api/v1/auth/cadastro", credenciais(nome, SENHA))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"))
                .andExpect(jsonPath("$.erros[0].campo").value("nome"));
        assertThat(usuarios.count()).isZero();
    }
}
