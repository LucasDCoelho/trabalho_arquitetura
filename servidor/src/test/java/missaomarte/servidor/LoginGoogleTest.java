package missaomarte.servidor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import missaomarte.servidor.aplicacao.ConfiguracaoGoogle;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;

/** Token assinado com chave local; as regras de emissor, público, validade e sub são as de produção. */
@Import(LoginGoogleTest.ChaveLocal.class)
@TestPropertySource(properties = "missaomarte.google.client-id=" + LoginGoogleTest.CLIENT_ID)
class LoginGoogleTest extends TesteBase {

    static final String CLIENT_ID = "jogo.apps.googleusercontent.com";
    private static final String URL = "/api/v1/auth/google";
    private static final String EMISSOR = "https://accounts.google.com";
    private static final KeyPair CHAVES = gerar();
    private static boolean googleForaDoAr;

    @TestConfiguration
    static class ChaveLocal {
        @Bean
        @Primary
        JwtDecoder decodificadorLocal() {
            NimbusJwtDecoder real = NimbusJwtDecoder.withPublicKey((RSAPublicKey) CHAVES.getPublic()).build();
            real.setJwtValidator(ConfiguracaoGoogle.validador(CLIENT_ID));
            return token -> {
                if (googleForaDoAr) {
                    throw new JwtException("sem chaves");
                }
                return real.decode(token);
            };
        }
    }

    private static KeyPair gerar() {
        try {
            KeyPairGenerator gerador = KeyPairGenerator.getInstance("RSA");
            gerador.initialize(2048);
            return gerador.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String token(KeyPair chaves, String emissor, String publico, String sub, long validadeSegundos)
            throws Exception {
        Instant agora = Instant.now();
        var claims = new JWTClaimsSet.Builder().issuer(emissor).audience(publico).subject(sub)
                .issueTime(Date.from(agora.minusSeconds(7200)))
                .expirationTime(Date.from(agora.plusSeconds(validadeSegundos)))
                .claim("email", "ana@exemplo.com").claim("name", "Ana de Verdade").build();
        var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
        jwt.sign(new RSASSASigner(chaves.getPrivate()));
        return jwt.serialize();
    }

    private static String valido(String sub) throws Exception {
        return token(CHAVES, EMISSOR, CLIENT_ID, sub, 600);
    }

    private ResultActions entrar(String credencial, String nome) throws Exception {
        return postJson(URL, nome == null
                ? "{\"credencial\":\"" + credencial + "\"}"
                : "{\"credencial\":\"" + credencial + "\",\"nome\":\"" + nome + "\"}");
    }

    @Test
    void informaOClientIdAPagina() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isOk()).andExpect(jsonPath("$.clientId").value(CLIENT_ID));
    }

    @Test
    void primeiroAcessoPedeNomeEDepoisEntraDireto() throws Exception {
        entrar(valido("42"), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("NOME_NECESSARIO"));
        assertThat(usuarios.count()).isZero();

        String corpo = entrar(valido("42"), " Ana ").andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.nome").value("Ana")).andReturn().getResponse().getContentAsString();
        assertThat(usuarios.findAll().get(0).getSenhaHash()).isNull();

        entrar(valido("42"), null).andExpect(status().isOk()).andExpect(jsonPath("$.usuario.nome").value("Ana"));
        entrar(valido("42"), "Outro").andExpect(status().isOk()).andExpect(jsonPath("$.usuario.nome").value("Ana"));
        assertThat(usuarios.count()).isEqualTo(1);

        registrar(JsonPath.read(corpo, "$.token"), "FACIL", "VITORIA", 50, 30);
    }

    @Test
    void emissorSemHttpsTambemVale() throws Exception {
        entrar(token(CHAVES, "accounts.google.com", CLIENT_ID, "42", 600), "Ana").andExpect(status().isOk());
    }

    @Test
    void recusaTokenForjadoDeOutroAplicativoOuVencido() throws Exception {
        String[] ruins = {
                token(gerar(), EMISSOR, CLIENT_ID, "42", 600),
                token(CHAVES, "https://outro.exemplo", CLIENT_ID, "42", 600),
                token(CHAVES, EMISSOR, "outro-app", "42", 600),
                token(CHAVES, EMISSOR, CLIENT_ID, "42", -3600),
                token(CHAVES, EMISSOR, CLIENT_ID, null, 600),
                "nao-e-jwt",
        };
        for (String ruim : ruins) {
            entrar(ruim, "Ana").andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.codigo").value("CREDENCIAIS_INVALIDAS"));
        }
        assertThat(usuarios.count()).isZero();
    }

    @Test
    void nomeSegueAsRegrasEAUnicidadeDoCadastro() throws Exception {
        cadastrar("Ana");
        entrar(valido("42"), "ANA").andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("NOME_EM_USO"));
        entrar(valido("42"), "-x").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("nome"));
        postJson(URL, "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("credencial"));
    }

    @Test
    void contaGoogleNuncaAbrePorSenha() throws Exception {
        entrar(valido("42"), "Ana").andExpect(status().isOk());
        for (String senha : new String[]{SENHA, "senha-ficticia-para-equalizar-tempo"}) {
            postJson("/api/v1/auth/login", "{\"nome\":\"Ana\",\"senha\":\"" + senha + "\"}")
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void chavesDoGoogleInacessiveisViram503() throws Exception {
        googleForaDoAr = true;
        try {
            entrar(valido("42"), "Ana").andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.codigo").value("LOGIN_GOOGLE_INDISPONIVEL"));
        } finally {
            googleForaDoAr = false;
        }
    }
}
