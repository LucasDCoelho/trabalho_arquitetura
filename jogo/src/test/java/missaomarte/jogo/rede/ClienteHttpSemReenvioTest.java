package missaomarte.jogo.rede;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.partida.EstadoPartida;
import missaomarte.dominio.partida.ResumoPartida;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * O servidor recebe o POST inteiro e fecha a conexão sem responder. Usa {@link ServerSocket} porque o
 * HttpServer do JDK não permite isso. Um reenvio aconteceria antes de o cliente devolver o controle:
 * quando a exceção chega, a contagem já é definitiva.
 */
class ClienteHttpSemReenvioTest {
    private static final Pattern TAMANHO = Pattern.compile("content-length: *(\\d+)");

    private final AtomicInteger posts = new AtomicInteger();
    private ServerSocket servidor;
    private ClienteHttp cliente;

    @BeforeEach
    void subirServidor() throws IOException {
        servidor = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
        Thread aceitador = new Thread(this::aceitarEFechar, "servidor-que-fecha");
        aceitador.setDaemon(true);
        aceitador.start();
        cliente = new ClienteHttp("http://127.0.0.1:" + servidor.getLocalPort());
    }

    @AfterEach
    void derrubarServidor() throws IOException {
        servidor.close();
    }

    private void aceitarEFechar() {
        while (!servidor.isClosed()) {
            try (Socket conexao = servidor.accept()) {
                conexao.setSoTimeout(2_000);
                if (lerPedido(conexao.getInputStream()).startsWith("POST ")) {
                    posts.incrementAndGet();
                }
            } catch (IOException e) {
                // Servidor encerrado ou conexão desfeita: o laço decide se continua.
            }
        }
    }

    /** Lê cabeçalhos e corpo por completo, para o fechamento não virar erro de escrita no cliente. */
    private static String lerPedido(InputStream entrada) throws IOException {
        ByteArrayOutputStream cabecalho = new ByteArrayOutputStream();
        while (!cabecalho.toString(StandardCharsets.ISO_8859_1).endsWith("\r\n\r\n")) {
            int b = entrada.read();
            if (b == -1) {
                return "";
            }
            cabecalho.write(b);
        }
        String texto = cabecalho.toString(StandardCharsets.ISO_8859_1);
        Matcher tamanho = TAMANHO.matcher(texto.toLowerCase(Locale.ROOT));
        if (tamanho.find()) {
            entrada.readNBytes(Integer.parseInt(tamanho.group(1)));
        }
        return texto;
    }

    private void assertUmPostEIndisponivel(Runnable chamada) {
        ApiException erro = assertThrows(ApiException.class, chamada::run);

        assertEquals(ApiException.Tipo.INDISPONIVEL, erro.getTipo());
        assertEquals(1, posts.get(), "o POST não pode ser reenviado");
    }

    @Test
    void partidaNaoEhReenviadaQuandoAConexaoFechaSemResposta() {
        ResumoPartida resumo = new ResumoPartida("Ana", Dificuldade.MEDIO, EstadoPartida.VITORIA, 10, 5, 2, 30L);
        assertUmPostEIndisponivel(() -> cliente.registrarPartida("tok", resumo));
    }

    @Test
    void cadastroNaoEhReenviadoQuandoAConexaoFechaSemResposta() {
        assertUmPostEIndisponivel(() -> cliente.cadastrar("Ana", "segredo123"));
    }
}
