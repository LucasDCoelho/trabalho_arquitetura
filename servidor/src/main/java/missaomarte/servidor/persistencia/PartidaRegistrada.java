package missaomarte.servidor.persistencia;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "partidas", uniqueConstraints = @UniqueConstraint(name = "uk_partidas_usuario_chave", columnNames = {"usuario_id", "chave_idempotencia"}))
public class PartidaRegistrada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(name = "dificuldade", nullable = false, length = 20)
    private Dificuldade dificuldade;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 30)
    private EstadoFinal estado;

    @Column(name = "pontuacao", nullable = false)
    private int pontuacao;

    @Column(name = "movimentos", nullable = false)
    private int movimentos;

    @Column(name = "passageiros_resgatados", nullable = false)
    private int passageirosResgatados;

    @Column(name = "tempo_segundos", nullable = false)
    private long tempoSegundos;

    @Column(name = "registrada_em", nullable = false)
    private Instant registradaEm;

    @Column(name = "chave_idempotencia", length = 36)
    private String chaveIdempotencia;

    protected PartidaRegistrada() {
    }

    public PartidaRegistrada(Usuario usuario, Dificuldade dificuldade, EstadoFinal estado, int pontuacao,
                             int movimentos, int passageirosResgatados, long tempoSegundos, Instant registradaEm) {
        this(usuario, dificuldade, estado, pontuacao, movimentos, passageirosResgatados, tempoSegundos,
                registradaEm, null);
    }

    public PartidaRegistrada(Usuario usuario, Dificuldade dificuldade, EstadoFinal estado, int pontuacao,
                             int movimentos, int passageirosResgatados, long tempoSegundos, Instant registradaEm,
                             String chaveIdempotencia) {
        this.usuario = usuario;
        this.dificuldade = dificuldade;
        this.estado = estado;
        this.pontuacao = pontuacao;
        this.movimentos = movimentos;
        this.passageirosResgatados = passageirosResgatados;
        this.tempoSegundos = tempoSegundos;
        this.registradaEm = registradaEm;
        this.chaveIdempotencia = chaveIdempotencia;
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public Dificuldade getDificuldade() { return dificuldade; }
    public EstadoFinal getEstado() { return estado; }
    public int getPontuacao() { return pontuacao; }
    public int getMovimentos() { return movimentos; }
    public int getPassageirosResgatados() { return passageirosResgatados; }
    public long getTempoSegundos() { return tempoSegundos; }
    public Instant getRegistradaEm() { return registradaEm; }
    public String getChaveIdempotencia() { return chaveIdempotencia; }
}
