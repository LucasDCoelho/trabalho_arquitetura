package missaomarte.servidor.persistencia;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "usuarios", uniqueConstraints = {
        @UniqueConstraint(name = "uk_usuarios_nome_normalizado", columnNames = "nome_normalizado"),
        @UniqueConstraint(name = "uk_usuarios_google_sub", columnNames = "google_sub")})
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome", nullable = false, length = 16)
    private String nome;

    @Column(name = "nome_normalizado", nullable = false, length = 64)
    private String nomeNormalizado;

    /** Nulo em conta criada pelo Google. */
    @Column(name = "senha_hash", length = 100)
    private String senhaHash;

    /** Identificador estável da conta Google; nulo em conta de nome e senha. */
    @Column(name = "google_sub")
    private String googleSub;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    protected Usuario() {
    }

    public Usuario(String nome, String nomeNormalizado, String senhaHash, Instant criadoEm) {
        this.nome = nome;
        this.nomeNormalizado = nomeNormalizado;
        this.senhaHash = senhaHash;
        this.criadoEm = criadoEm;
    }

    public static Usuario doGoogle(String nome, String nomeNormalizado, String googleSub, Instant criadoEm) {
        Usuario usuario = new Usuario(nome, nomeNormalizado, null, criadoEm);
        usuario.googleSub = googleSub;
        return usuario;
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getNomeNormalizado() { return nomeNormalizado; }
    public String getSenhaHash() { return senhaHash; }
    public Instant getCriadoEm() { return criadoEm; }
}
