// Ranking deste aparelho (localStorage). Só vitórias, melhores primeiro, como o ServicoRanking do core.
const CHAVE = 'missao-marte.ranking';
const GUARDAR = 50;

export class RankingLocal {
  constructor(armazem) {
    this.armazem = armazem;
  }

  #listar() {
    try {
      const itens = JSON.parse(this.armazem.getItem(CHAVE) ?? '[]');
      return Array.isArray(itens) ? itens : [];
    } catch {
      return [];
    }
  }

  registrar(piloto, resumo) {
    if (resumo.estado !== 'VITORIA') return false;
    const itens = [...this.#listar(), { piloto, ...resumo }]
      .sort((a, b) => b.pontuacao - a.pontuacao)
      .slice(0, GUARDAR);
    try {
      this.armazem.setItem(CHAVE, JSON.stringify(itens));
      return true;
    } catch {
      return false; // armazenamento cheio ou bloqueado: o jogo segue
    }
  }

  top(dificuldade = null, n = 10) {
    return this.#listar()
      .filter((r) => !dificuldade || r.dificuldade === dificuldade)
      .sort((a, b) => b.pontuacao - a.pontuacao)
      .slice(0, n);
  }
}
