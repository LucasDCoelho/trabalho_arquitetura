package missaomarte.servidor.api;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Substitui o /error padrão do Boot para manter o formato único de erro (problem+json). */
@RestController
public class ControladorDeErro implements ErrorController {

    @RequestMapping("/error")
    public ResponseEntity<ProblemDetail> erro(HttpServletRequest requisicao) {
        HttpStatusCode status = HttpStatus.NOT_FOUND;
        if (requisicao.getAttribute(RequestDispatcher.ERROR_STATUS_CODE) instanceof Integer valor) {
            HttpStatus resolvido = HttpStatus.resolve(valor);
            if (resolvido != null && resolvido.isError()) {
                status = resolvido;
            }
        }
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, TratadorDeErros.detalhePara(status));
        problema.setTitle(TratadorDeErros.tituloPara(status));
        problema.setProperty("codigo", TratadorDeErros.codigoPara(status));
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(problema);
    }
}
