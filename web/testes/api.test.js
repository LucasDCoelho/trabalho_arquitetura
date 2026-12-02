import test from 'node:test';
import assert from 'node:assert/strict';
import { Api, criarUuid, validarCredenciais, validarNome } from '../src/api.js';
import { RankingLocal } from '../src/ranking-local.js';

const responder = (status, corpo) => new Response(corpo === null ? null : JSON.stringify(corpo), { status });

test('login guarda a sessão e a partida vai com token e Idempotency-Key', async () => {
  const pedidos = [];
  const api = new Api('', async (url, opcoes) => {
    pedidos.push({ url, ...opcoes });
    return url.endsWith('/login') ? responder(200, { token: 'abc', usuario: { id: 1, nome: 'Ana' } }) : responder(201, { id: 9 });
  });
  await api.entrar(' Ana ', 'senha-longa');
  assert.ok(api.conectado);
  assert.equal(JSON.parse(pedidos[0].body).nome, 'Ana');
  await api.enviarPartida({ estado: 'VITORIA' }, 'chave-1');
  assert.equal(pedidos[1].headers.Authorization, 'Bearer abc');
  assert.equal(pedidos[1].headers['Idempotency-Key'], 'chave-1');
});

test('login com Google repete a credencial com o nome escolhido e abre a sessão', async () => {
  const corpos = [];
  const api = new Api('', async (url, { body }) => {
    corpos.push(JSON.parse(body));
    return corpos.at(-1).nome
      ? responder(200, { token: 'abc', usuario: { id: 1, nome: 'Ana' } })
      : responder(409, { codigo: 'NOME_NECESSARIO', detail: 'Escolha um nome.' });
  });
  await assert.rejects(api.entrarComGoogle('jwt'), { codigo: 'NOME_NECESSARIO' });
  assert.equal(api.conectado, false);
  await api.entrarComGoogle('jwt', ' Ana ');
  assert.ok(api.conectado);
  assert.deepEqual(corpos, [{ credencial: 'jwt' }, { credencial: 'jwt', nome: 'Ana' }]);
  assert.equal(validarNome('Ana'), null);
  assert.ok(validarNome('-x'));
});

test('erro da API vira mensagem em português e 401 encerra a sessão', async () => {
  let resposta = () => responder(200, { token: 't', usuario: { nome: 'Ana' } });
  const api = new Api('', async () => resposta());
  await api.entrar('Ana', 'senha-longa');
  resposta = () => responder(401, { codigo: 'NAO_AUTENTICADO', detail: 'Token expirado.' });
  await assert.rejects(api.enviarPartida({}, 'x'), { message: 'Token expirado.', codigo: 'NAO_AUTENTICADO' });
  assert.equal(api.conectado, false);
});

test('rede fora do ar não vaza erro técnico', async () => {
  const api = new Api('', async () => { throw new TypeError('fetch failed'); });
  await assert.rejects(api.ranking(), { codigo: 'SEM_CONEXAO' });
});

test('logout esquece a sessão mesmo se o servidor falhar', async () => {
  let falhar = false;
  const api = new Api('', async () => (falhar ? responder(500, {}) : responder(200, { token: 't', usuario: { nome: 'Ana' } })));
  await api.entrar('Ana', 'senha-longa');
  falhar = true;
  await assert.rejects(api.sair());
  assert.equal(api.conectado, false);
});

test('validação de credenciais segue o contrato', () => {
  assert.equal(validarCredenciais('Ana Silva', '12345678', true), null);
  assert.equal(validarCredenciais('Érica', '12345678', true), null);
  assert.ok(validarCredenciais('ab', '12345678', true));
  assert.ok(validarCredenciais('-ana', '12345678', true));
  assert.ok(validarCredenciais('Ana', '1234567', true));
  assert.ok(validarCredenciais('Ana', '         ', true));
  assert.ok(validarCredenciais('Ana', 'á'.repeat(40), true));
});

test('uuid tem o formato aceito pelo servidor', () => {
  assert.match(criarUuid(), /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/);
});

test('ranking local só guarda vitórias, ordena e sobrevive a dado corrompido', () => {
  const dados = new Map([['missao-marte.ranking', '{quebrado']]);
  const r = new RankingLocal({ getItem: (k) => dados.get(k) ?? null, setItem: (k, v) => dados.set(k, v) });
  assert.deepEqual(r.top(), []);
  assert.equal(r.registrar('A', { estado: 'ABORTADA', pontuacao: 99, dificuldade: 'FACIL' }), false);
  r.registrar('A', { estado: 'VITORIA', pontuacao: 10, dificuldade: 'FACIL' });
  r.registrar('B', { estado: 'VITORIA', pontuacao: 30, dificuldade: 'INSANO' });
  assert.deepEqual(r.top().map((x) => x.piloto), ['B', 'A']);
  assert.deepEqual(r.top('FACIL').map((x) => x.piloto), ['A']);
});
