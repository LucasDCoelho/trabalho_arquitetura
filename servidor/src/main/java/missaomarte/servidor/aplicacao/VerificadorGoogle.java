package missaomarte.servidor.aplicacao;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

/** Confere o ID token do Google e devolve só o identificador da conta ({@code sub}). */
@Component
public class VerificadorGoogle {

    private final JwtDecoder decodificador;
    private final String clientId;

    public VerificadorGoogle(JwtDecoder decodificador, @Value("${missaomarte.google.client-id}") String clientId) {
        this.decodificador = decodificador;
        this.clientId = clientId.strip();
    }

    /** Vazio quando o login com Google está desligado. */
    public String clientId() {
        return clientId;
    }

    public String verificar(String credencial) {
        if (clientId.isEmpty()) {
            throw new LoginGoogleIndisponivelException(null);
        }
        if (credencial == null || credencial.isBlank()) {
            throw new DadosInvalidosException(
                    List.of(new ErroCampo("credencial", "A credencial do Google é obrigatória.")));
        }
        try {
            return decodificador.decode(credencial).getSubject();
        } catch (BadJwtException e) {
            throw new CredenciaisInvalidasException("O Google não confirmou esta conta. Tente entrar de novo.");
        } catch (JwtException e) {
            throw new LoginGoogleIndisponivelException(e);
        }
    }
}
