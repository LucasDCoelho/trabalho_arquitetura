// Corrida de 2 a 4 naves no mesmo mapa (regras em .specs/features/multiplayer/spec.md). Determinístico: a mesma semente
// e os mesmos comandos, na ordem do servidor, dão o mesmo estado em todos os navegadores. Nada aqui lê relógio ou acaso.
import { CUSTO_MOVIMENTO, DIRECOES, RAIO_MAXIMO, gerarMissao, mesmaCelula, passoAleatorio, passoCacador, raioMinimo } from './motor.js';

/** mulberry32: só aritmética de 32 bits, igual em qualquer navegador. */
export function criarSorteio(semente) {
  let a = semente | 0;
  return () => {
    a = (a + 0x6d2b79f5) | 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

const distancia = (a, b) => Math.abs(a.x - b.x) + Math.abs(a.y - b.y);

export class PartidaMulti {
  /** `jogadores`: [{ id, nome }] na ordem do servidor; `voce`: id da nave deste navegador. */
  constructor({ semente, dificuldade, raio, jogadores, voce, missao = null }) {
    this.dificuldade = dificuldade;
    this.sorteio = criarSorteio(semente);
    const r = Math.min(RAIO_MAXIMO, Math.max(raio, raioMinimo(dificuldade)));
    const { nave: modelo, ...mapa } = missao ?? gerarMissao(dificuldade, r, this.sorteio);
    this.naves = jogadores.map(({ id, nome }, indice) => ({
      ...modelo, aBordo: [], id, nome, indice,
      pontuacao: dificuldade.pontuacaoInicial, movimentos: 0, estado: 'EM_ANDAMENTO', chegada: null,
    }));
    this.minha = this.naves.find((n) => n.id === voce);
    // Mesma forma da partida solo, para a cena e o painel: `missao.nave` é a nave deste navegador.
    this.missao = { ...mapa, nave: this.minha };
    this.passos = 0;
    this.chegadas = 0;
  }

  get pontuacao() { return this.minha.pontuacao; }
  get movimentos() { return this.minha.movimentos; }
  get estado() { return this.minha.estado; }
  get encerrada() { return this.estado !== 'EM_ANDAMENTO'; }
  get ativas() { return this.naves.filter((n) => n.estado === 'EM_ANDAMENTO'); }
  get terminou() { return this.ativas.length === 0; }

  dentro(x, y) {
    return Math.abs(x) <= this.missao.raio && Math.abs(y) <= this.missao.raio;
  }

  podeMover(comando, nave = this.minha) {
    const d = DIRECOES[comando];
    return this.dentro(nave.x + d.dx, nave.y + d.dy);
  }

  passageiroSobANave(nave = this.minha) {
    return this.missao.passageiros.find((p) => mesmaCelula(p, nave)) ?? null;
  }

  /**
   * Aplica um comando na ordem do servidor. Devolve, por nave afetada, { nave, eventos, embarcado }.
   * Comando de nave fora da corrida é ignorado: pode ter saído do navegador antes de a notícia chegar.
   */
  executar(id, comando) {
    const autora = this.naves.find((n) => n.id === id);
    if (!autora || autora.estado !== 'EM_ANDAMENTO') return [];
    const resultados = new Map();
    const de = (nave) => {
      if (!resultados.has(nave)) resultados.set(nave, { nave, eventos: [], embarcado: null });
      return resultados.get(nave);
    };
    const meu = de(autora);
    if (comando === 'ABORTAR') {
      meu.eventos.push('MISSAO_ABORTADA');
      autora.estado = 'ABORTADA';
    } else {
      this.#agir(autora, comando, meu);
      // O limite usa as naves ativas no momento do comando, igual em todos os navegadores.
      this.passos++;
      const inimigosAndam = this.passos >= this.ativas.length;
      if (inimigosAndam) {
        this.passos = 0;
        this.#moverInimigos();
      }
      for (const nave of this.ativas) {
        if (nave === autora || inimigosAndam) this.#verificarColisao(nave, de);
      }
      if (autora.estado === 'EM_ANDAMENTO' && autora.pontuacao <= 0) {
        meu.eventos.push('SEM_COMBUSTIVEL');
        autora.estado = 'DERROTA_SEM_COMBUSTIVEL';
      }
    }
    if (this.missao.passageiros.length === 0) this.#verificarRetorno(autora, meu, de);
    return [...resultados.values()];
  }

  #agir(nave, comando, resultado) {
    const direcao = DIRECOES[comando];
    if (direcao) {
      if (this.podeMover(comando, nave)) {
        nave.x += direcao.dx;
        nave.y += direcao.dy;
        resultado.eventos.push('NAVE_MOVEU');
      } else {
        resultado.eventos.push('NAVE_BLOQUEADA_NA_BORDA');
      }
      nave.pontuacao -= CUSTO_MOVIMENTO;
      nave.movimentos++;
      return;
    }
    const alvo = this.passageiroSobANave(nave);
    if (!alvo) {
      resultado.eventos.push('NENHUM_PASSAGEIRO_AQUI');
      return;
    }
    const { passageiros } = this.missao;
    passageiros.splice(passageiros.indexOf(alvo), 1);
    nave.aBordo.push(alvo);
    nave.pontuacao += alvo.pontos;
    resultado.embarcado = alvo;
    resultado.eventos.push('PASSAGEIRO_EMBARCOU');
  }

  #moverInimigos() {
    for (const inimigo of this.missao.inimigos) {
      let passo;
      const { ativas } = this;
      if (this.dificuldade.cacam && ativas.length) {
        // Empate de distância: a primeira na ordem do servidor.
        const presa = ativas.reduce((a, b) => (distancia(inimigo, b) < distancia(inimigo, a) ? b : a));
        passo = passoCacador(inimigo, presa, this.sorteio);
      } else {
        passo = passoAleatorio(this.sorteio);
      }
      const x = inimigo.x + passo.dx;
      const y = inimigo.y + passo.dy;
      if (this.dentro(x, y)) {
        inimigo.x = x;
        inimigo.y = y;
      }
    }
  }

  #verificarColisao(nave, de) {
    const { asteroides, inimigos } = this.missao;
    if (![...asteroides, ...inimigos].some((e) => mesmaCelula(e, nave))) return;
    nave.vidas--;
    if (nave.vidas === 0) {
      de(nave).eventos.push('NAVE_DESTRUIDA');
      nave.estado = 'DERROTA_NAVE_DESTRUIDA';
    } else {
      de(nave).eventos.push('COLISAO');
    }
  }

  /** Mapa sem passageiros: quem tem alguém a bordo volta para L; quem está vazio não tem mais o que fazer. */
  #verificarRetorno(autora, meu, de) {
    if (autora.estado === 'EM_ANDAMENTO' && autora.aBordo.length && autora.x === 0 && autora.y === 0) {
      meu.eventos.push('MISSAO_CUMPRIDA');
      autora.estado = 'VITORIA';
      autora.chegada = ++this.chegadas;
    }
    if (!meu.eventos.includes('PASSAGEIRO_EMBARCOU')) return;
    for (const nave of this.ativas) {
      if (nave.aBordo.length) {
        de(nave).eventos.push('TODOS_RESGATADOS_RETORNE');
      } else {
        de(nave).eventos.push('SEM_RESGATE');
        nave.estado = 'SEM_RESGATE';
      }
    }
  }

  /** Quem voltou vem antes; entre elas, pontos, resgatados e ordem de chegada. */
  classificacao() {
    const voltou = (n) => (n.estado === 'VITORIA' ? 1 : 0);
    return [...this.naves].sort((a, b) => voltou(b) - voltou(a)
      || b.pontuacao - a.pontuacao
      || b.aBordo.length - a.aBordo.length
      || (a.chegada ?? 99) - (b.chegada ?? 99)
      || a.indice - b.indice);
  }

  /** Só há vencedor quando a corrida acaba e alguém voltou. */
  vencedor() {
    if (!this.terminou) return null;
    const [primeira] = this.classificacao();
    return primeira.estado === 'VITORIA' ? primeira : null;
  }
}
