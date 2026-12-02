package missaomarte.servidor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ServidorApplication {

    public static void main(String[] args) {
        // Render entrega DATABASE_URL como postgresql://...; propriedade de sistema vence o application-prod.
        UrlBancoDados.paraJdbc(System.getenv("DATABASE_URL"))
                .ifPresent(jdbc -> System.setProperty("spring.datasource.url", jdbc));
        SpringApplication.run(ServidorApplication.class, args);
    }
}
