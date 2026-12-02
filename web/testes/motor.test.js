import test from 'node:test';
import assert from 'node:assert/strict';
import { DIFICULDADES, Partida, gerarMissao, passoAleatorio, passoCacador, raioMinimo } from '../src/motor.js';

const parado = () => 0.5; // floor(0.5 * 3) - 1 = 0: inimigo aleatório não sai do lugar

function partida({ dificuldade = DIFICULDADES.FACIL, missao = {}, nave = {}, agora = () => 0 } = {}) {
  return new Partida({
    piloto: 'Teste', dificuldade, sorteio: parado, agora,
    missao: {
      raio: 5,
      nave: { x: 0, y: 0, vidas: 3, capacidade: 4, aBordo: [], ...nave },
      passageiros: [{ tipo: 'PROFESSOR', nome: 'Dr. Silva', pontos: 15, x: 5, y: 5 }],
      asteroides: [], inimigos: [], ...missao,
    },
  });
}

test('missão gerada tem as quantidades da dificuldade, em células distintas e fora da plataforma', () => {
  for (const d of Object.values(DIFICULDADES)) {
    const m = gerarMissao(d, raioMinimo(d));
    const todas = [...m.passageiros, ...m.asteroides, ...m.inimigos];
    assert.equal(m.passageiros.length, d.passageiros);
    assert.equal(m.asteroides.length, d.asteroides);
    assert.equal(m.inimigos.length, d.inimigos);
    assert.equal(new Set(todas.map((e) => `${e.x},${e.y}`)).size, todas.length);
    assert.ok(!todas.some((e) => e.x === 0 && e.y === 0));
  }
});

test('mapa pequeno demais é recusado', () => {
  assert.throws(() => gerarMissao(DIFICULDADES.DIFICIL, 1));
  assert.equal(raioMinimo(DIFICULDADES.FACIL), 1);
  assert.equal(raioMinimo(DIFICULDADES.MEDIO), 2);
});

test('mover custa um ponto, inclusive contra a borda', () => {
  const p = partida({ nave: { x: 5 } });
  assert.deepEqual(p.executar('DIREITA').eventos, ['NAVE_BLOQUEADA_NA_BORDA']);
  assert.deepEqual(p.executar('CIMA').eventos, ['NAVE_MOVEU']);
  assert.equal(p.pontuacao, 28);
  assert.equal(p.movimentos, 2);
  assert.equal(p.missao.nave.x, 5);
  assert.equal(p.missao.nave.y, 1);
});

test('embarcar soma os pontos do passageiro e não gasta movimento', () => {
  const p = partida({ nave: { x: 5, y: 5 } });
  const r = p.executar('EMBARCAR');
  assert.equal(r.embarcado.nome, 'Dr. Silva');
  assert.deepEqual(r.eventos, ['PASSAGEIRO_EMBARCOU', 'TODOS_RESGATADOS_RETORNE']);
  assert.equal(p.pontuacao, 45);
  assert.equal(p.movimentos, 0);
});

test('embarcar sem passageiro ou com a nave cheia só avisa', () => {
  assert.deepEqual(partida().executar('EMBARCAR').eventos, ['NENHUM_PASSAGEIRO_AQUI']);
  const cheia = partida({ nave: { x: 5, y: 5, capacidade: 0 } });
  assert.deepEqual(cheia.executar('EMBARCAR').eventos, ['NAVE_CHEIA']);
});

test('colisão tira uma vida e a última destrói a nave', () => {
  const p = partida({ missao: { asteroides: [{ x: 1, y: 0 }] }, nave: { vidas: 2 } });
  assert.deepEqual(p.executar('DIREITA').eventos, ['NAVE_MOVEU', 'COLISAO']);
  assert.equal(p.missao.nave.vidas, 1);
  p.executar('ESQUERDA');
  assert.deepEqual(p.executar('DIREITA').eventos, ['NAVE_MOVEU', 'NAVE_DESTRUIDA']);
  assert.equal(p.estado, 'DERROTA_NAVE_DESTRUIDA');
  assert.throws(() => p.executar('CIMA'));
});

test('pontuação zerada é derrota por combustível', () => {
  const p = partida();
  p.pontuacao = 1;
  assert.deepEqual(p.executar('CIMA').eventos, ['NAVE_MOVEU', 'SEM_COMBUSTIVEL']);
  assert.equal(p.estado, 'DERROTA_SEM_COMBUSTIVEL');
});

test('nave destruída tem precedência sobre falta de combustível', () => {
  const p = partida({ missao: { asteroides: [{ x: 0, y: 1 }] }, nave: { vidas: 1 } });
  p.pontuacao = 1;
  assert.deepEqual(p.executar('CIMA').eventos, ['NAVE_MOVEU', 'NAVE_DESTRUIDA']);
});

test('todos resgatados e de volta à plataforma é vitória', () => {
  let relogio = 0;
  const p = partida({ missao: { passageiros: [] }, nave: { x: 1 }, agora: () => relogio });
  relogio = 12_900;
  assert.deepEqual(p.executar('ESQUERDA').eventos, ['NAVE_MOVEU', 'MISSAO_CUMPRIDA']);
  relogio = 99_000;
  assert.deepEqual(p.resumo(), {
    dificuldade: 'FACIL', estado: 'VITORIA', pontuacao: 29, movimentos: 1, passageirosResgatados: 0, tempoSegundos: 12,
  });
});

test('abortar encerra sem mover inimigos', () => {
  const p = partida();
  assert.deepEqual(p.executar('ABORTAR').eventos, ['MISSAO_ABORTADA']);
  assert.equal(p.estado, 'ABORTADA');
});

test('inimigo aleatório anda de -1 a 1 e não sai do mapa', () => {
  assert.deepEqual(passoAleatorio(() => 0), { dx: -1, dy: -1 });
  assert.deepEqual(passoAleatorio(() => 0.999), { dx: 1, dy: 1 });
  const p = partida({ missao: { inimigos: [{ x: -5, y: -5 }] } });
  p.sorteio = () => 0;
  p.executar('CIMA');
  assert.deepEqual(p.missao.inimigos[0], { x: -5, y: -5 });
});

test('caçador persegue pelo eixo maior dentro do raio e vaga fora dele', () => {
  assert.deepEqual(passoCacador({ x: 3, y: 1 }, { x: 0, y: 0 }, parado), { dx: -1, dy: 0 });
  assert.deepEqual(passoCacador({ x: 1, y: -3 }, { x: 0, y: 0 }, parado), { dx: 0, dy: 1 });
  assert.deepEqual(passoCacador({ x: 2, y: 2 }, { x: 0, y: 0 }, () => 0.2), { dx: -1, dy: 0 });
  assert.deepEqual(passoCacador({ x: 2, y: 2 }, { x: 0, y: 0 }, () => 0.8), { dx: 0, dy: -1 });
  assert.deepEqual(passoCacador({ x: 0, y: 0 }, { x: 0, y: 0 }, parado), { dx: 0, dy: 0 });
  assert.deepEqual(passoCacador({ x: 5, y: 0 }, { x: 0, y: 0 }, () => 0), { dx: -1, dy: -1 });
});
