// Cliente da API de ranking (contrato: docs/api/openapi.yaml). Mesma origem da página.
// O token fica só em memória, como no cliente Java: recarregar a página pede login de novo.

const PRAZO_MS = 10_000;

export class ErroApi extends Error {
  constructor(mensagem, codigo) {
    super(mensagem);
    this.codigo = codigo;
  }
}

export function criarUuid() {
  if (globalThis.crypto?.randomUUID) return crypto.randomUUID();
  // randomUUID só existe em contexto seguro (https/localhost).
  const b = crypto.getRandomValues(new Uint8Array(16));
  b[6] = (b[6] & 0x0f) | 0x40;
  b[8] = (b[8] & 0x3f) | 0x80;
  const h = [...b].map((n) => n.toString(16).padStart(2, '0')).join('');
  return `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`;
}

/** Devolve a mensagem de erro ou null. Mesma regra do contrato (3–16 caracteres). */
export function validarNome(nome) {
  if (!/^[\p{L}\p{N}][\p{L}\p{N} .-]{2,15}$/u.test(nome.trim())) {
    return 'O nome precisa de 3 a 16 caracteres e deve começar com letra ou número.';
  }
  return null;
}

/** Devolve a mensagem de erro ou null. Mesmas regras do contrato (senha 8+ e até 72 bytes). */
export function validarCredenciais(nome, senha, cadastro) {
  const erroNome = validarNome(nome);
  if (erroNome) return erroNome;
  if (cadastro && senha.length > 0 && senha.trim() === '') return 'A senha não pode ser só de espaços.';
  if (senha.length < 8) return 'A senha precisa de pelo menos 8 caracteres.';
  if (new TextEncoder().encode(senha).length > 72) return 'A senha é longa demais.';
  return null;
}

export class Api {
  #token = null;

  constructor(base = '', buscar = (...a) => fetch(...a)) {
    this.base = base;
    this.buscar = buscar;
    this.usuario = null;
  }

  get conectado() {
    return this.#token !== null;
  }

  async #pedir(metodo, caminho, { corpo, autenticar = false, cabecalhos = {} } = {}) {
    const headers = { Accept: 'application/json', ...cabecalhos };
    if (corpo) headers['Content-Type'] = 'application/json';
    if (autenticar) headers.Authorization = `Bearer ${this.#token}`;
    let resposta;
    try {
      resposta = await this.buscar(this.base + caminho, {
        method: metodo, headers, body: corpo ? JSON.stringify(corpo) : undefined, signal: AbortSignal.timeout(PRAZO_MS),
      });
    } catch {
      throw new ErroApi('Sem resposta do servidor. Verifique a conexão e tente de novo.', 'SEM_CONEXAO');
    }
    if (resposta.status === 204) return null;
    const dados = await resposta.json().catch(() => null);
    if (!resposta.ok) {
      if (resposta.status === 401 && autenticar) this.#esquecer();
      const detalhe = dados?.erros?.[0]?.mensagem ?? dados?.detail;
      throw new ErroApi(detalhe ?? 'O servidor não conseguiu atender. Tente de novo.', dados?.codigo ?? 'ERRO_INTERNO');
    }
    return dados;
  }

  #esquecer() {
    this.#token = null;
    this.usuario = null;
  }

  #abrir(sessao) {
    this.#token = sessao.token;
    this.usuario = sessao.usuario;
    return sessao.usuario;
  }

  async cadastrar(nome, senha) {
    return this.#abrir(await this.#pedir('POST', '/api/v1/auth/cadastro', { corpo: { nome: nome.trim(), senha } }));
  }

  async entrar(nome, senha) {
    return this.#abrir(await this.#pedir('POST', '/api/v1/auth/login', { corpo: { nome: nome.trim(), senha } }));
  }

  /** Client ID público, ou vazio quando o servidor não tem login com Google. */
  async clientIdGoogle() {
    return (await this.#pedir('GET', '/api/v1/auth/google')).clientId;
  }

  /** Sem nome, o primeiro acesso falha com NOME_NECESSARIO: repetir a mesma credencial com o nome escolhido. */
  async entrarComGoogle(credencial, nome = null) {
    const corpo = nome === null ? { credencial } : { credencial, nome: nome.trim() };
    return this.#abrir(await this.#pedir('POST', '/api/v1/auth/google', { corpo }));
  }

  async sair() {
    try {
      await this.#pedir('POST', '/api/v1/auth/logout', { autenticar: true });
    } finally {
      this.#esquecer();
    }
  }

  /** A mesma chave em todas as tentativas: o servidor grava a partida uma vez só. */
  async enviarPartida(resumo, chave) {
    return this.#pedir('POST', '/api/v1/partidas', {
      corpo: resumo, autenticar: true, cabecalhos: { 'Idempotency-Key': chave },
    });
  }

  async ranking(dificuldade = null) {
    const filtro = dificuldade ? `&dificuldade=${encodeURIComponent(dificuldade)}` : '';
    return (await this.#pedir('GET', `/api/v1/ranking?limite=10${filtro}`)).itens;
  }
}
