package missaomarte.servidor.aplicacao;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.web.client.RestTemplate;

@Configuration
public class ConfiguracaoGoogle {

    private static final String CHAVES = "https://www.googleapis.com/oauth2/v3/certs";
    private static final Set<String> EMISSORES = Set.of("https://accounts.google.com", "accounts.google.com");
    private static final Duration PRAZO = Duration.ofSeconds(4);

    /** As chaves só são buscadas na primeira verificação, e ficam em cache. */
    @Bean
    JwtDecoder decodificadorGoogle(@Value("${missaomarte.google.client-id}") String clientId) {
        var http = new SimpleClientHttpRequestFactory();
        http.setConnectTimeout(PRAZO);
        http.setReadTimeout(PRAZO);
        NimbusJwtDecoder decodificador = NimbusJwtDecoder.withJwkSetUri(CHAVES)
                .restOperations(new RestTemplate(http)).build();
        decodificador.setJwtValidator(validador(clientId));
        return decodificador;
    }

    public static OAuth2TokenValidator<Jwt> validador(String clientId) {
        return new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(),
                new JwtClaimValidator<Object>("exp", exp -> exp != null),
                new JwtClaimValidator<Object>("iss", iss -> iss != null && EMISSORES.contains(iss.toString())),
                new JwtClaimValidator<List<String>>("aud", aud -> aud != null && aud.contains(clientId.strip())),
                new JwtClaimValidator<String>("sub", sub -> sub != null && !sub.isBlank()));
    }
}
