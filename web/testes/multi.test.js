import test from 'node:test';
import assert from 'node:assert/strict';
import { DIFICULDADES } from '../src/motor.js';
import { PartidaMulti, criarSorteio } from '../src/motor-multi.js';
import { Sala, enderecoDaSala } from '../src/sala.js';

const ANA = { id: 1, nome: 'Ana' };
const BIA = { id: 2, nome: 'Bia' };
const passageiro = (x, y) => ({ tipo: 'PROFESSOR', nome: 'Dr. Silva', pontos: 15, x, y });

function corrida({ missao = {}, jogadores = [ANA, BIA], dificuldade = DIFICULDADES.FACIL, voce = 1 } = {}) {
  return new PartidaMulti({
    semente: 7, dificuldade, raio: 5, jogadores, voce,
    missao: {
      raio: 5, nave: { x: 0, y: 0, vidas: 3, capacidade: 4, aBordo: [] },
      passageiros: [passageiro(1, 0)], asteroides: [], inimigos: [], ...missao,
    },
  });
}
const foto = (p) => JSON.stringify([p.naves, p.missao.passageiros, p.missao.inimigos]);
const eventosDe = (resultados, id) => resultados.find((r) => r.nave.id === id)?.eventos ?? [];

test('mesma semente e mesmos comandos dão o mesmo estado nos dois navegadores', () => {
  const comandos = ['CIMA', 'BAIXO', 'ESQUERDA', 'DIREITA', 'EMBARCAR'];
  for (const dificuldade of Object.values(DIFICULDADES)) {
    for (let semente = -20; semente < 20; semente++) {
      const base = { semente: semente * 99_999_989, dificuldade, raio: 4, jogadores: [ANA, BIA] };
      const a = new PartidaMulti({ ...base, voce: 1 });
      const b = new PartidaMulti({ ...base, voce: 2 });
      assert.equal(foto(a), foto(b));
      const acaso = criarSorteio(semente);
      for (let i = 0; i < 80; i++) {
        const id = acaso() < 0.5 ? 1 : 2;
        const comando = comandos[Math.floor(acaso() * comandos.length)];
        a.executar(id, comando);
        b.executar(id, comando);
      }
      assert.equal(foto(a), foto(b));
    }
  }
});

test('sementes diferentes dão mapas diferentes e o sorteio fica em [0, 1)', () => {
  const base = { dificuldade: DIFICULDADES.MEDIO, raio: 5, jogadores: [ANA, BIA], voce: 1 };
  assert.notEqual(foto(new PartidaMulti({ ...base, semente: 1 })), foto(new PartidaMulti({ ...base, semente: 2 })));
  const s = criarSorteio(-2147483648);
  for (let i = 0; i < 1000; i++) {
    const n = s();
    assert.ok(n >= 0 && n < 1);
  }
});

test('mapa pequeno demais para a dificuldade cresce até caber', () => {
  const p = new PartidaMulti({ semente: 1, dificuldade: DIFICULDADES.INSANO, raio: 1, jogadores: [ANA, BIA], voce: 1 });
  assert.equal(p.missao.raio, 2);
});

test('o passageiro é de quem embarcou primeiro e cada nave paga o próprio combustível', () => {
  const p = corrida({ missao: { passageiros: [passageiro(1, 0), passageiro(5, 5)] } });
  p.executar(1, 'DIREITA');
  p.executar(2, 'DIREITA');
  assert.equal(p.executar(2, 'EMBARCAR')[0].embarcado.nome, 'Dr. Silva');
  assert.deepEqual(eventosDe(p.executar(1, 'EMBARCAR'), 1), ['NENHUM_PASSAGEIRO_AQUI']);
  assert.deepEqual(p.naves.map((n) => n.pontuacao), [29, 44]);
});

test('inimigos andam uma vez a cada rodada de naves ativas', () => {
  const p = corrida({ missao: { inimigos: [{ x: 4, y: 4 }], passageiros: [passageiro(5, 5)] }, dificuldade: DIFICULDADES.FACIL });
  p.sorteio = () => 0; // passo (-1, -1)
  p.executar(1, 'CIMA');
  assert.deepEqual(p.missao.inimigos[0], { x: 4, y: 4 });
  p.executar(1, 'CIMA');
  assert.deepEqual(p.missao.inimigos[0], { x: 3, y: 3 });
  p.executar(2, 'ABORTAR');
  p.executar(1, 'CIMA');
  assert.deepEqual(p.missao.inimigos[0], { x: 2, y: 2 });
});

test('caçador persegue a nave ativa mais próxima', () => {
  const p = corrida({ missao: { inimigos: [{ x: 5, y: 1 }], passageiros: [passageiro(-5, -5)] }, dificuldade: DIFICULDADES.INSANO });
  p.naves[0].x = -5;
  p.naves[1].x = 3;
  p.executar(1, 'EMBARCAR');
  p.executar(1, 'EMBARCAR');
  assert.deepEqual(p.missao.inimigos[0], { x: 4, y: 1 });
});

test('inimigo que anda no comando de outro também atinge a nave parada', () => {
  const p = corrida({ missao: { inimigos: [{ x: 1, y: 1 }], passageiros: [passageiro(5, 5)] } });
  p.sorteio = () => 0;
  p.naves[0].x = -3;
  p.naves[1].vidas = 1;
  p.executar(1, 'CIMA');
  assert.deepEqual(eventosDe(p.executar(1, 'CIMA'), 2), ['NAVE_DESTRUIDA']);
  assert.equal(p.naves[1].estado, 'DERROTA_NAVE_DESTRUIDA');
  assert.deepEqual(p.executar(2, 'CIMA'), []);
});

test('último embarque manda voltar quem tem passageiro e tira quem está vazio', () => {
  const p = corrida();
  p.executar(1, 'DIREITA');
  const r = p.executar(1, 'EMBARCAR');
  assert.deepEqual(eventosDe(r, 1), ['PASSAGEIRO_EMBARCOU', 'TODOS_RESGATADOS_RETORNE']);
  assert.deepEqual(eventosDe(r, 2), ['SEM_RESGATE']);
  assert.equal(p.vencedor(), null);
  assert.deepEqual(eventosDe(p.executar(1, 'ESQUERDA'), 1), ['NAVE_MOVEU', 'MISSAO_CUMPRIDA']);
  assert.ok(p.terminou);
  assert.equal(p.vencedor().nome, 'Ana');
});

test('classificação: quem voltou, depois pontos, resgatados e chegada', () => {
  const p = corrida({ jogadores: [ANA, BIA, { id: 3, nome: 'Caio' }, { id: 4, nome: 'Duda' }] });
  const definir = (i, dados) => Object.assign(p.naves[i], dados);
  definir(0, { estado: 'DERROTA_SEM_COMBUSTIVEL', pontuacao: 90 });
  definir(1, { estado: 'VITORIA', pontuacao: 40, chegada: 2 });
  definir(2, { estado: 'VITORIA', pontuacao: 40, chegada: 1 });
  definir(3, { estado: 'VITORIA', pontuacao: 41, chegada: 3 });
  assert.deepEqual(p.classificacao().map((n) => n.nome), ['Duda', 'Caio', 'Bia', 'Ana']);
});

test('sem ninguém de volta não há vencedor', () => {
  const p = corrida();
  p.executar(1, 'ABORTAR');
  p.executar(2, 'ABORTAR');
  assert.ok(p.terminou);
  assert.equal(p.vencedor(), null);
});

// ---------- Sala ----------
function montar(t) {
  t.mock.timers.enable({ apis: ['setTimeout', 'setInterval'] });
  const soquetes = [];
  const ouvidos = [];
  const relogio = { agora: 0 };
  const sala = new Sala((tipo, dados) => ouvidos.push([tipo, dados]), {
    agora: () => relogio.agora,
    criarSoquete: () => {
      const s = {
        readyState: 0, enviadas: [], fechado: false,
        send(m) { this.enviadas.push(JSON.parse(m)); },
        close() { this.fechado = true; this.readyState = 3; this.onclose?.(); },
        abrir() { this.readyState = 1; this.onopen(); },
        chegar(m) { this.onmessage({ data: JSON.stringify(m) }); },
      };
      soquetes.push(s);
      return s;
    },
  });
  return { sala, soquetes, ouvidos, relogio, tipos: () => ouvidos.map(([tipo]) => tipo) };
}
const ENTROU = { tipo: 'ENTROU', sala: 'ABCD', voce: 1, chave: 'k' };

test('endereço segue o protocolo da página', () => {
  assert.equal(enderecoDaSala({ protocol: 'https:', host: 'a.b' }), 'wss://a.b/api/v1/multijogador');
  assert.equal(enderecoDaSala({ protocol: 'http:', host: 'a:1' }), 'ws://a:1/api/v1/multijogador');
});

test('cria, entra na sala e comanda', (t) => {
  const { sala, soquetes, tipos } = montar(t);
  sala.criar('Ana', 'FACIL', 4);
  soquetes[0].abrir();
  assert.deepEqual(soquetes[0].enviadas, [{ tipo: 'CRIAR', nome: 'Ana', dificuldade: 'FACIL', raio: 4 }]);
  assert.equal(sala.comandar('CIMA'), false);
  soquetes[0].chegar(ENTROU);
  soquetes[0].chegar({ tipo: 'SALA', anfitriao: 1, jogadores: [] });
  assert.ok(sala.souAnfitriao);
  assert.equal(sala.comandar('CIMA'), true);
  assert.deepEqual(tipos(), ['ENTROU', 'SALA']);
});

test('queda: volta com a chave e, se o lugar sumiu, encerra', (t) => {
  const { sala, soquetes, tipos, relogio } = montar(t);
  sala.entrar('ABCD', 'Ana');
  soquetes[0].abrir();
  soquetes[0].chegar(ENTROU);
  soquetes[0].close();
  assert.equal(sala.conectada, false);
  assert.equal(sala.comandar('CIMA'), false);
  t.mock.timers.tick(1500);
  soquetes[1].abrir();
  assert.deepEqual(soquetes[1].enviadas[0], { tipo: 'VOLTAR', sala: 'ABCD', chave: 'k' });
  soquetes[1].chegar(ENTROU);
  assert.ok(sala.conectada);
  soquetes[1].close();
  relogio.agora = 20_000;
  t.mock.timers.tick(1500);
  soquetes[2].abrir();
  soquetes[2].chegar({ tipo: 'ERRO', codigo: 'SALA_NAO_ENCONTRADA', mensagem: 'x' });
  assert.deepEqual(tipos(), ['ENTROU', 'CAIU', 'ENTROU', 'CAIU', 'FIM']);
  assert.equal(sala.dentro, false);
});

test('desiste depois da tolerância', (t) => {
  const { sala, soquetes, tipos, relogio } = montar(t);
  sala.entrar('ABCD', 'Ana');
  soquetes[0].abrir();
  soquetes[0].chegar(ENTROU);
  soquetes[0].close();
  relogio.agora = 31_000;
  t.mock.timers.tick(1500);
  soquetes[1].close();
  assert.deepEqual(tipos(), ['ENTROU', 'CAIU', 'FIM']);
});

test('servidor que não responde e pedido recusado viram FIM; sair não vira', (t) => {
  const { sala, soquetes, tipos } = montar(t);
  sala.criar('Ana', 'FACIL', 4);
  t.mock.timers.tick(10_000);
  assert.deepEqual(tipos(), ['FIM']);
  sala.entrar('ZZZZ', 'Ana');
  soquetes[1].abrir();
  soquetes[1].chegar({ tipo: 'ERRO', codigo: 'SALA_NAO_ENCONTRADA', mensagem: 'x' });
  assert.deepEqual(tipos(), ['FIM', 'FIM']);
  sala.entrar('ABCD', 'Ana');
  soquetes[2].abrir();
  soquetes[2].chegar(ENTROU);
  sala.sair();
  assert.equal(soquetes[2].enviadas.at(-1).tipo, 'SAIR');
  assert.deepEqual(tipos(), ['FIM', 'FIM', 'ENTROU']);
  assert.equal(sala.dentro, false);
});
