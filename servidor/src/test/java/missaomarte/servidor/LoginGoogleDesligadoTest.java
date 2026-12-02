package missaomarte.servidor;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "missaomarte.google.client-id=")
class LoginGoogleDesligadoTest extends TesteBase {

    @Test
    void semClientIdOEndpointResponde503EASenhaSegueNormal() throws Exception {
        mvc.perform(get("/api/v1/auth/google")).andExpect(status().isOk())
                .andExpect(jsonPath("$.clientId").value(""));
        postJson("/api/v1/auth/google", "{\"credencial\":\"x\",\"nome\":\"Ana\"}")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.codigo").value("LOGIN_GOOGLE_INDISPONIVEL"));
        cadastrar("Ana");
    }
}
