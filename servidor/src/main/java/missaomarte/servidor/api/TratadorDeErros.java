package missaomarte.servidor.api;

import java.util.Comparator;
import java.util.List;
import missaomarte.servidor.aplicacao.CredenciaisInvalidasException;
import missaomarte.servidor.aplicacao.DadosInvalidosException;
import missaomarte.servidor.aplicacao.ErroCampo;
import missaomarte.servidor.aplicacao.LoginGoogleIndisponivelException;
import missaomarte.servidor.aplicacao.NaoAutenticadoException;
import missaomarte.servidor.aplicacao.NomeEmUsoException;
import missaomarte.servidor.aplicacao.NomeNecessarioException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class TratadorDeErros extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(TratadorDeErros.class);

    @ExceptionHandler(DadosInvalidosException.class)
    ResponseEntity<Object> dadosInvalidos(DadosInvalidosException ex, WebRequest requisicao) {
        return resposta(ex, HttpStatus.BAD_REQUEST, "DADOS_INVALIDOS", "Os dados enviados são inválidos.",
                ex.getErros(), new HttpHeaders(), requisicao);
    }

    @ExceptionHandler(NomeEmUsoException.class)
    ResponseEntity<Object> nomeEmUso(NomeEmUsoException ex, WebRequest requisicao) {
        return resposta(ex, HttpStatus.CONFLICT, "NOME_EM_USO", ex.getMessage(), null, new HttpHeaders(), requisicao);
    }

    @ExceptionHandler(NomeNecessarioException.class)
    ResponseEntity<Object> nomeNecessario(NomeNecessarioException ex, WebRequest requisicao) {
        return resposta(ex, HttpStatus.CONFLICT, "NOME_NECESSARIO", ex.getMessage(), null, new HttpHeaders(), requisicao);
    }

    @ExceptionHandler(LoginGoogleIndisponivelException.class)
    ResponseEntity<Object> loginGoogleIndisponivel(LoginGoogleIndisponivelException ex, WebRequest requisicao) {
        return resposta(ex, HttpStatus.SERVICE_UNAVAILABLE, "LOGIN_GOOGLE_INDISPONIVEL", ex.getMessage(), null,
                new HttpHeaders(), requisicao);
    }

    @ExceptionHandler(CredenciaisInvalidasException.class)
    ResponseEntity<Object> credenciais(CredenciaisInvalidasException ex, WebRequest requisicao) {
        return resposta(ex, HttpStatus.UNAUTHORIZED, "CREDENCIAIS_INVALIDAS", ex.getMessage(), null,
                new HttpHeaders(), requisicao);
    }

    @ExceptionHandler(NaoAutenticadoException.class)
    ResponseEntity<Object> naoAutenticado(NaoAutenticadoException ex, WebRequest requisicao) {
        HttpHeaders cabecalhos = new HttpHeaders();
        cabecalhos.set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        return resposta(ex, HttpStatus.UNAUTHORIZED, "NAO_AUTENTICADO", ex.getMessage(), null, cabecalhos, requisicao);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> inesperado(Exception ex, WebRequest requisicao) {
        LOG.error("Erro inesperado ao processar a requisição", ex);
        return resposta(ex, HttpStatus.INTERNAL_SERVER_ERROR, "ERRO_INTERNO",
                "Ocorreu um erro interno. Tente novamente mais tarde.", null, new HttpHeaders(), requisicao);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        List<ErroCampo> erros = ex.getBindingResult().getAllErrors().stream()
                .map(e -> new ErroCampo(e instanceof FieldError f ? f.getField() : e.getObjectName(),
                        e.getDefaultMessage()))
                .sorted(Comparator.comparing(ErroCampo::campo).thenComparing(ErroCampo::mensagem))
                .toList();
        return resposta(ex, HttpStatus.BAD_REQUEST, "DADOS_INVALIDOS", "Os dados enviados são inválidos.", erros,
                headers, request);
    }

    /** Todo erro da classe base passa aqui: padroniza código, textos em português e content-type. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                             HttpStatusCode statusCode, WebRequest request) {
        ResponseEntity<Object> base = super.handleExceptionInternal(ex, body, headers, statusCode, request);
        if (!(base.getBody() instanceof ProblemDetail problema)) {
            return base;
        }
        if (problema.getProperties() == null || !problema.getProperties().containsKey("codigo")) {
            problema.setProperty("codigo", codigoPara(statusCode));
            problema.setTitle(tituloPara(statusCode));
            problema.setDetail(detalhePara(statusCode));
        }
        HttpHeaders saida = new HttpHeaders();
        saida.putAll(base.getHeaders());
        saida.setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        return new ResponseEntity<>(problema, saida, statusCode);
    }

    private ResponseEntity<Object> resposta(Exception ex, HttpStatus status, String codigo, String detalhe,
                                            List<ErroCampo> erros, HttpHeaders cabecalhos, WebRequest requisicao) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        problema.setTitle(tituloPara(status));
        problema.setProperty("codigo", codigo);
        if (erros != null) {
            problema.setProperty("erros", erros);
        }
        return handleExceptionInternal(ex, problema, cabecalhos, status, requisicao);
    }

    static String codigoPara(HttpStatusCode status) {
        return switch (status.value()) {
            case 401 -> "NAO_AUTENTICADO";
            case 404 -> "NAO_ENCONTRADO";
            case 405 -> "METODO_NAO_PERMITIDO";
            default -> status.is5xxServerError() ? "ERRO_INTERNO" : "DADOS_INVALIDOS";
        };
    }

    static String tituloPara(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> "Requisição inválida";
            case 401 -> "Não autenticado";
            case 404 -> "Não encontrado";
            case 405 -> "Método não permitido";
            case 409 -> "Conflito";
            case 503 -> "Serviço indisponível";
            default -> status.is5xxServerError() ? "Erro interno" : "Requisição inválida";
        };
    }

    static String detalhePara(HttpStatusCode status) {
        return switch (status.value()) {
            case 404 -> "O recurso solicitado não existe.";
            case 405 -> "Este método HTTP não é permitido para este recurso.";
            case 406 -> "Formato de resposta não suportado.";
            case 415 -> "Tipo de conteúdo não suportado. Envie application/json.";
            default -> status.is5xxServerError()
                    ? "Ocorreu um erro interno. Tente novamente mais tarde."
                    : "A requisição é inválida ou está malformada.";
        };
    }
}
