// Conexão com a sala do multiplayer (contrato: docs/api/multijogador.md). Não conhece DOM nem regras do jogo.
// Em queda no meio da sala, tenta voltar sozinha enquanto o servidor guarda o lugar.

const PING_MS = 25_000;
const ESPERA_MS = 1_500;
const DESISTIR_MS = 30_000;
const PRAZO_CONEXAO_MS = 10_000;

export function enderecoDaSala(local = location) {
  return `${local.protocol === 'https:' ? 'wss' : 'ws'}://${local.host}/api/v1/multijogador`;
}

export class Sala {
  #soquete = null;
  #pedido = null;
  #ping = 0;
  #espera = 0;
  #prazo = 0;
  #caiuEm = null;

  /** `ouvir(tipo, dados)`: ENTROU, SALA, INICIO, COMANDO, ERRO, CAIU, FIM. */
  constructor(ouvir, { criarSoquete = () => new WebSocket(enderecoDaSala()), agora = Date.now } = {}) {
    this.ouvir = ouvir;
    this.criarSoquete = criarSoquete;
    this.agora = agora;
    this.#zerar();
  }

  #zerar() {
    this.codigo = null;
    this.voce = null;
    this.chave = null;
    this.estado = null;
    this.#caiuEm = null;
  }

  get dentro() { return this.chave !== null; }
  get conectada() { return this.dentro && this.#caiuEm === null; }
  get souAnfitriao() { return this.estado?.anfitriao === this.voce; }

  criar(nome, dificuldade, raio) {
    this.#abrir({ tipo: 'CRIAR', nome, dificuldade, raio });
  }

  entrar(codigo, nome) {
    this.#abrir({ tipo: 'ENTRAR', sala: codigo, nome });
  }

  iniciar() {
    return this.#enviar({ tipo: 'INICIAR' });
  }

  comandar(comando) {
    return this.conectada && this.#enviar({ tipo: 'COMANDO', comando });
  }

  sair() {
    this.#enviar({ tipo: 'SAIR' });
    this.#soltar();
    this.#zerar();
  }

  #enviar(mensagem) {
    if (this.#soquete?.readyState !== 1) return false;
    this.#soquete.send(JSON.stringify(mensagem));
    return true;
  }

  /** Larga o soquete atual sem reagir ao fechamento dele. */
  #soltar() {
    clearInterval(this.#ping);
    clearTimeout(this.#espera);
    clearTimeout(this.#prazo);
    const antigo = this.#soquete;
    this.#soquete = null;
    antigo?.close();
  }

  #abrir(pedido) {
    this.#soltar();
    this.#pedido = pedido;
    let soquete;
    try {
      soquete = this.criarSoquete();
    } catch {
      this.#caiu();
      return;
    }
    this.#soquete = soquete;
    // Cobre o servidor dormindo e a rede que aceita a conexão e não responde.
    this.#prazo = setTimeout(() => { if (this.#soquete === soquete) this.#caiu(); }, PRAZO_CONEXAO_MS);
    soquete.onopen = () => {
      if (this.#soquete !== soquete) return;
      this.#enviar(this.#pedido);
      this.#ping = setInterval(() => this.#enviar({ tipo: 'PING' }), PING_MS);
    };
    soquete.onmessage = ({ data }) => { if (this.#soquete === soquete) this.#receber(JSON.parse(data)); };
    soquete.onclose = () => { if (this.#soquete === soquete) this.#caiu(); };
  }

  #receber(m) {
    if (m.tipo === 'ENTROU') {
      clearTimeout(this.#prazo);
      this.#caiuEm = null;
      this.codigo = m.sala;
      this.voce = m.voce;
      this.chave = m.chave;
    } else if (m.tipo === 'SALA') {
      this.estado = m;
    } else if (m.tipo === 'ERRO' && (!this.dentro || this.#caiuEm !== null)) {
      // Recusado na porta, ou o lugar já foi liberado durante a queda.
      this.#encerrar(m.mensagem);
      return;
    }
    this.ouvir(m.tipo, m);
  }

  #caiu() {
    this.#soltar();
    if (!this.dentro) {
      this.#encerrar('Sem resposta do servidor. Ele pode estar acordando: tente de novo em um minuto.');
      return;
    }
    const primeira = this.#caiuEm === null;
    this.#caiuEm ??= this.agora();
    if (this.agora() - this.#caiuEm > DESISTIR_MS) {
      this.#encerrar('A conexão com a sala foi perdida.');
      return;
    }
    if (primeira) this.ouvir('CAIU', {});
    this.#espera = setTimeout(
      () => this.#abrir({ tipo: 'VOLTAR', sala: this.codigo, chave: this.chave }), ESPERA_MS);
  }

  #encerrar(mensagem) {
    this.#soltar();
    this.#zerar();
    this.ouvir('FIM', { mensagem });
  }
}
