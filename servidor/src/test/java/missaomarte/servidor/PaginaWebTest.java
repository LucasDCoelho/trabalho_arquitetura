package missaomarte.servidor;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

/** A versão web (pasta web/) é empacotada pelo processResources e sai na mesma origem da API. */
class PaginaWebTest extends TesteBase {

    @Test
    void entregaAPaginaEOsModulosSemAutenticacao() throws Exception {
        mvc.perform(get("/index.html")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Marte Unifor</title>")));
        mvc.perform(get("/src/motor.js")).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/javascript"));
        mvc.perform(get("/vendor/three/three.module.js")).andExpect(status().isOk());
    }

    @Test
    void testesDaWebNaoSaoPublicados() throws Exception {
        mvc.perform(get("/testes/motor.test.js")).andExpect(status().isNotFound());
        mvc.perform(get("/package.json")).andExpect(status().isNotFound());
    }
}
