package missaomarte.servidor.aplicacao;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.text.Normalizer;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import missaomarte.servidor.persistencia.SessaoToken;
import missaomarte.servidor.persistencia.SessaoTokenRepositorio;
import missaomarte.servidor.persistencia.Usuario;
import missaomarte.servidor.persistencia.UsuarioRepositorio;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServicoAutenticacao {

    private static final Pattern PADRAO_NOME = Pattern.compile("^[\\p{L}\\p{N}][\\p{L}\\p{N} .-]{2,15}$");
    private static final int NOME_MAX_CHARS = 16;
    private static final String CONSTRAINT_NOME = "uk_usuarios_nome_normalizado";
    private static final int SENHA_MIN_CARACTERES = 8;
    private static final int SENHA_MAX_BYTES = 72;
    private static final String SENHA_FICTICIA = "senha-ficticia-para-equalizar-tempo";
    private static final String ESQUEMA = "bearer ";

    private final UsuarioRepositorio usuarios;
    private final SessaoTokenRepositorio sessoes;
    private final PasswordEncoder codificador;
    private final Clock clock;
    private final Duration validade;
    private final SecureRandom aleatorio = new SecureRandom();
    private final String hashFicticio;

    public ServicoAutenticacao(UsuarioRepositorio usuarios, SessaoTokenRepositorio sessoes,
                               PasswordEncoder codificador, Clock clock,
                               @Value("${missaomarte.token.validade}") Duration validade) {
        this.usuarios = usuarios;
        this.sessoes = sessoes;
        this.codificador = codificador;
        this.clock = clock;
        this.validade = validade;
        this.hashFicticio = codificador.encode(SENHA_FICTICIA);
    }

    @Transactional
    public SessaoAberta cadastrar(String nomeBruto, String senha) {
        List<ErroCampo> erros = new ArrayList<>();
        String nome = nomeBruto == null ? null : limparNome(nomeBruto);
        validarNome(nome, erros);
        if (senha == null) {
            erros.add(new ErroCampo("senha", "A senha é obrigatória."));
        } else if (senha.isBlank()) {
            erros.add(new ErroCampo("senha", "A senha não pode ser só de espaços."));
        } else if (senha.codePointCount(0, senha.length()) < SENHA_MIN_CARACTERES) {
            erros.add(new ErroCampo("senha", "A senha deve ter pelo menos " + SENHA_MIN_CARACTERES + " caracteres."));
        } else if (bytes(senha) > SENHA_MAX_BYTES) {
            erros.add(new ErroCampo("senha", "A senha deve ter no máximo " + SENHA_MAX_BYTES + " bytes em UTF-8."));
        }
        if (!erros.isEmpty()) {
            throw new DadosInvalidosException(erros);
        }

        String normalizado = normalizar(nome);
        exigirNomeLivre(normalizado);
        return abrirSessao(salvarNovo(new Usuario(nome, normalizado, codificador.encode(senha), agora())));
    }

    /** {@code googleSub} já verificado. No primeiro acesso cria o usuário, o que exige o nome de piloto. */
    @Transactional
    public SessaoAberta entrarComGoogle(String googleSub, String nomeBruto) {
        var existente = usuarios.findByGoogleSub(googleSub);
        if (existente.isPresent()) {
            return abrirSessao(existente.get());
        }
        if (nomeBruto == null) {
            throw new NomeNecessarioException();
        }
        List<ErroCampo> erros = new ArrayList<>();
        String nome = limparNome(nomeBruto);
        validarNome(nome, erros);
        if (!erros.isEmpty()) {
            throw new DadosInvalidosException(erros);
        }
        String normalizado = normalizar(nome);
        exigirNomeLivre(normalizado);
        return abrirSessao(salvarNovo(Usuario.doGoogle(nome, normalizado, googleSub, agora())));
    }

    @Transactional
    public SessaoAberta entrar(String nomeBruto, String senha) {
        List<ErroCampo> erros = new ArrayList<>();
        if (nomeBruto == null || nomeBruto.isBlank()) {
            erros.add(new ErroCampo("nome", "O nome é obrigatório."));
        }
        if (senha == null || senha.isBlank()) {
            erros.add(new ErroCampo("senha", "A senha é obrigatória."));
        }
        if (!erros.isEmpty()) {
            throw new DadosInvalidosException(erros);
        }

        var usuario = usuarios.findByNomeNormalizado(normalizar(limparNome(nomeBruto)));
        boolean senhaUtilizavel = bytes(senha) <= SENHA_MAX_BYTES;
        String hash = usuario.map(Usuario::getSenhaHash).orElse(hashFicticio);
        boolean confere = codificador.matches(senhaUtilizavel ? senha : SENHA_FICTICIA, hash);
        // Conta Google não tem hash: sem este teste, a senha fictícia entraria nela.
        boolean temSenha = usuario.map(Usuario::getSenhaHash).isPresent();
        if (!temSenha || !senhaUtilizavel || !confere) {
            throw new CredenciaisInvalidasException();
        }
        return abrirSessao(usuario.get());
    }

    @Transactional(noRollbackFor = NaoAutenticadoException.class)
    public UsuarioAutenticado autenticar(String cabecalhoAutorizacao) {
        if (cabecalhoAutorizacao == null || cabecalhoAutorizacao.length() <= ESQUEMA.length()
                || !cabecalhoAutorizacao.regionMatches(true, 0, ESQUEMA, 0, ESQUEMA.length())) {
            throw new NaoAutenticadoException();
        }
        String token = cabecalhoAutorizacao.substring(ESQUEMA.length()).strip();
        if (token.isEmpty()) {
            throw new NaoAutenticadoException();
        }
        String hash = hashDe(token);
        SessaoToken sessao = sessoes.buscarPorHash(hash).orElseThrow(NaoAutenticadoException::new);
        if (!agora().isBefore(sessao.getExpiraEm())) {
            sessoes.apagarPorHash(hash);
            throw new NaoAutenticadoException();
        }
        return new UsuarioAutenticado(sessao.getUsuario().getId(), sessao.getUsuario().getNome(), hash);
    }

    @Transactional
    public void encerrar(UsuarioAutenticado autenticado) {
        sessoes.apagarPorHash(autenticado.hashToken());
    }

    private static void validarNome(String nome, List<ErroCampo> erros) {
        if (nome == null) {
            erros.add(new ErroCampo("nome", "O nome é obrigatório."));
        } else if (nome.length() > NOME_MAX_CHARS || !PADRAO_NOME.matcher(nome).matches()) {
            erros.add(new ErroCampo("nome", "Use de 3 a 16 caracteres: começa com letra ou dígito; "
                    + "os demais são letra, dígito, espaço, ponto ou hífen."));
        }
    }

    private void exigirNomeLivre(String normalizado) {
        if (usuarios.existsByNomeNormalizado(normalizado)) {
            throw new NomeEmUsoException();
        }
    }

    private Usuario salvarNovo(Usuario usuario) {
        try {
            return usuarios.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException e) {
            if (violaUnicidadeDoNome(e)) {
                throw new NomeEmUsoException();
            }
            throw e;
        }
    }

    private static boolean violaUnicidadeDoNome(Throwable erro) {
        for (Throwable t = erro; t != null; t = t.getCause()) {
            if (t instanceof org.hibernate.exception.ConstraintViolationException cv
                    && cv.getConstraintName() != null
                    && cv.getConstraintName().toLowerCase(Locale.ROOT).contains(CONSTRAINT_NOME)) {
                return true;
            }
        }
        return false;
    }

    private SessaoAberta abrirSessao(Usuario usuario) {
        byte[] bruto = new byte[32];
        aleatorio.nextBytes(bruto);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bruto);
        Instant criada = agora();
        Instant expira = criada.plus(validade);
        sessoes.save(new SessaoToken(hashDe(token), usuario, criada, expira));
        return new SessaoAberta(token, expira, usuario.getId(), usuario.getNome());
    }

    private Instant agora() {
        return clock.instant().truncatedTo(ChronoUnit.MILLIS);
    }

    private static String limparNome(String nome) {
        return Normalizer.normalize(nome, Normalizer.Form.NFC).strip();
    }

    private static String normalizar(String nome) {
        return Normalizer.normalize(nome.toLowerCase(Locale.ROOT), Normalizer.Form.NFC);
    }

    private static int bytes(String s) {
        return s.getBytes(StandardCharsets.UTF_8).length;
    }

    public static String hashDe(String token) {
        try {
            byte[] resumo = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(resumo);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
