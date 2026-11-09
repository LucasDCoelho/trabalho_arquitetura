package missaomarte.servidor.persistencia;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "sessoes_token", uniqueConstraints = @UniqueConstraint(name = "uk_sessoes_token_hash", columnNames = "token_hash"))
public class SessaoToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm;

    @Column(name = "expira_em", nullable = false)
    private Instant expiraEm;

    protected SessaoToken() {
    }

    public SessaoToken(String tokenHash, Usuario usuario, Instant criadaEm, Instant expiraEm) {
        this.tokenHash = tokenHash;
        this.usuario = usuario;
        this.criadaEm = criadaEm;
        this.expiraEm = expiraEm;
    }

    public Long getId() { return id; }
    public String getTokenHash() { return tokenHash; }
    public Usuario getUsuario() { return usuario; }
    public Instant getCriadaEm() { return criadaEm; }
    public Instant getExpiraEm() { return expiraEm; }
}
