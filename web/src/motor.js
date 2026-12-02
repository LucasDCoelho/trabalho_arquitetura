// Motor da partida: espelho das regras do módulo `core` (Partida, Missao, Nave, GeradorMissao, Movimento*).
// Não conhece DOM nem three.js. O acaso e o relógio entram por parâmetro, para os testes serem determinísticos.

export const DIFICULDADES = {
  FACIL: { id: 'FACIL', nome: 'Fácil', passageiros: 4, asteroides: 2, inimigos: 2, pontuacaoInicial: 30, cacam: false },
  MEDIO: { id: 'MEDIO', nome: 'Médio', passageiros: 5, asteroides: 2, inimigos: 2, pontuacaoInicial: 20, cacam: false },
  DIFICIL: { id: 'DIFICIL', nome: 'Difícil', passageiros: 6, asteroides: 3, inimigos: 3, pontuacaoInicial: 15, cacam: false },
  INSANO: { id: 'INSANO', nome: 'Insano', passageiros: 6, asteroides: 3, inimigos: 3, pontuacaoInicial: 15, cacam: true },
};

export const DIRECOES = {
  CIMA: { dx: 0, dy: 1 },
  BAIXO: { dx: 0, dy: -1 },
  ESQUERDA: { dx: -1, dy: 0 },
  DIREITA: { dx: 1, dy: 0 },
};

export const RAIO_PADRAO = 5;
export const RAIO_MAXIMO = 8;
export const RAIO_DETECCAO = 4;
export const VIDAS_INICIAIS = 3;
export const CUSTO_MOVIMENTO = 1;

export const mesmaCelula = (a, b) => a.x === b.x && a.y === b.y;

export function raioMinimo(dificuldade) {
  const total = dificuldade.passageiros + dificuldade.asteroides + dificuldade.inimigos;
  let raio = 1;
  while ((2 * raio + 1) ** 2 - 1 < total) raio++;
  return raio;
}

function criarPassageiro(indice, celula) {
  switch (indice % 3) {
    case 0: return { tipo: 'PROFESSOR', nome: 'Dr. Silva', pontos: 15, ...celula };
    case 1: return { tipo: 'ENGENHEIRO', nome: 'Eng. Rosa', pontos: 20, ...celula };
    default: return { tipo: 'PROFESSOR', nome: 'Dr. Lima', pontos: 15, ...celula };
  }
}

/** Sorteia posições distintas em todas as células, menos a plataforma (0,0). */
export function gerarMissao(dificuldade, raio, sorteio = Math.random) {
  const livres = [];
  for (let x = -raio; x <= raio; x++) {
    for (let y = -raio; y <= raio; y++) {
      if (x !== 0 || y !== 0) livres.push({ x, y });
    }
  }
  const total = dificuldade.passageiros + dificuldade.asteroides + dificuldade.inimigos;
  if (livres.length < total) throw new Error('Mapa pequeno demais para a dificuldade');
  const sortear = () => livres.splice(Math.floor(sorteio() * livres.length), 1)[0];
  const repetir = (n, criar) => Array.from({ length: n }, (_, i) => criar(i));
  return {
    raio,
    nave: { x: 0, y: 0, vidas: VIDAS_INICIAIS, capacidade: dificuldade.passageiros, aBordo: [] },
    passageiros: repetir(dificuldade.passageiros, (i) => criarPassageiro(i, sortear())),
    asteroides: repetir(dificuldade.asteroides, () => ({ ...sortear() })),
    inimigos: repetir(dificuldade.inimigos, () => ({ ...sortear() })),
  };
}

export function passoAleatorio(sorteio) {
  return { dx: Math.floor(sorteio() * 3) - 1, dy: Math.floor(sorteio() * 3) - 1 };
}

/** Até RAIO_DETECCAO (Manhattan), um passo ortogonal rumo à nave pelo eixo maior; empate sorteia o eixo. */
export function passoCacador(inimigo, nave, sorteio) {
  const dx = nave.x - inimigo.x;
  const dy = nave.y - inimigo.y;
  const distancia = Math.abs(dx) + Math.abs(dy);
  if (distancia > RAIO_DETECCAO) return passoAleatorio(sorteio);
  if (distancia === 0) return { dx: 0, dy: 0 };
  const andaEmX = Math.abs(dx) > Math.abs(dy) || (Math.abs(dx) === Math.abs(dy) && sorteio() < 0.5);
  return andaEmX ? { dx: Math.sign(dx), dy: 0 } : { dx: 0, dy: Math.sign(dy) };
}

export class Partida {
  constructor({ piloto, dificuldade, raio, sorteio = Math.random, agora = Date.now, missao = null }) {
    this.piloto = piloto;
    this.dificuldade = dificuldade;
    this.missao = missao ?? gerarMissao(dificuldade, raio, sorteio);
    this.sorteio = sorteio;
    this.agora = agora;
    this.inicio = agora();
    this.fim = null;
    this.pontuacao = dificuldade.pontuacaoInicial;
    this.movimentos = 0;
    this.estado = 'EM_ANDAMENTO';
  }

  get encerrada() {
    return this.estado !== 'EM_ANDAMENTO';
  }

  dentro(x, y) {
    const { raio } = this.missao;
    return Math.abs(x) <= raio && Math.abs(y) <= raio;
  }

  podeMover(comando) {
    const d = DIRECOES[comando];
    return this.dentro(this.missao.nave.x + d.dx, this.missao.nave.y + d.dy);
  }

  passageiroSobANave() {
    return this.missao.passageiros.find((p) => mesmaCelula(p, this.missao.nave)) ?? null;
  }

  /** Comandos: CIMA, BAIXO, ESQUERDA, DIREITA, EMBARCAR, ABORTAR. Ordem do turno igual à do core. */
  executar(comando) {
    if (this.encerrada) throw new Error('A partida já terminou: ' + this.estado);
    const eventos = [];
    if (comando === 'ABORTAR') {
      eventos.push('MISSAO_ABORTADA');
      this.#encerrar('ABORTADA');
      return { eventos, embarcado: null };
    }
    let embarcado = null;
    const direcao = DIRECOES[comando];
    if (direcao) {
      const { nave } = this.missao;
      if (this.podeMover(comando)) {
        nave.x += direcao.dx;
        nave.y += direcao.dy;
        eventos.push('NAVE_MOVEU');
      } else {
        eventos.push('NAVE_BLOQUEADA_NA_BORDA');
      }
      this.pontuacao -= CUSTO_MOVIMENTO;
      this.movimentos++;
    } else if (comando === 'EMBARCAR') {
      embarcado = this.#tentarEmbarcar(eventos);
    } else {
      throw new Error('Comando desconhecido: ' + comando);
    }
    this.#moverInimigos();
    this.#verificarColisao(eventos);
    if (!this.encerrada && this.pontuacao <= 0) {
      eventos.push('SEM_COMBUSTIVEL');
      this.#encerrar('DERROTA_SEM_COMBUSTIVEL');
    }
    this.#verificarVitoria(eventos);
    return { eventos, embarcado };
  }

  #tentarEmbarcar(eventos) {
    const { nave, passageiros } = this.missao;
    const alvo = this.passageiroSobANave();
    if (!alvo) {
      eventos.push('NENHUM_PASSAGEIRO_AQUI');
      return null;
    }
    if (nave.aBordo.length >= nave.capacidade) {
      eventos.push('NAVE_CHEIA');
      return null;
    }
    passageiros.splice(passageiros.indexOf(alvo), 1);
    nave.aBordo.push(alvo);
    this.pontuacao += alvo.pontos;
    eventos.push('PASSAGEIRO_EMBARCOU');
    return alvo;
  }

  #moverInimigos() {
    const { nave, inimigos } = this.missao;
    for (const inimigo of inimigos) {
      const passo = this.dificuldade.cacam
        ? passoCacador(inimigo, nave, this.sorteio)
        : passoAleatorio(this.sorteio);
      const x = inimigo.x + passo.dx;
      const y = inimigo.y + passo.dy;
      if (this.dentro(x, y)) {
        inimigo.x = x;
        inimigo.y = y;
      }
    }
  }

  #verificarColisao(eventos) {
    const { nave, asteroides, inimigos } = this.missao;
    if (![...asteroides, ...inimigos].some((e) => mesmaCelula(e, nave))) return;
    nave.vidas = Math.max(0, nave.vidas - 1);
    if (nave.vidas === 0) {
      eventos.push('NAVE_DESTRUIDA');
      this.#encerrar('DERROTA_NAVE_DESTRUIDA');
    } else {
      eventos.push('COLISAO');
    }
  }

  #verificarVitoria(eventos) {
    const { nave, passageiros } = this.missao;
    if (this.encerrada || passageiros.length > 0) return;
    if (nave.x === 0 && nave.y === 0) {
      eventos.push('MISSAO_CUMPRIDA');
      this.#encerrar('VITORIA');
    } else {
      eventos.push('TODOS_RESGATADOS_RETORNE');
    }
  }

  #encerrar(estado) {
    this.estado = estado;
    this.fim = this.agora();
  }

  /** Mesmos campos do esquema NovaPartida de docs/api/openapi.yaml. */
  resumo() {
    return {
      dificuldade: this.dificuldade.id,
      estado: this.estado,
      pontuacao: this.pontuacao,
      movimentos: this.movimentos,
      passageirosResgatados: this.missao.nave.aBordo.length,
      tempoSegundos: Math.floor(((this.fim ?? this.agora()) - this.inicio) / 1000),
    };
  }
}
