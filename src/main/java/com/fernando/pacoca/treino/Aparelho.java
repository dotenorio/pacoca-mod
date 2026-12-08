package com.fernando.pacoca.treino;

import com.fernando.pacoca.TituloDeSaude;

/**
 * A "ficha" de um aparelho de treino: tudo o que muda de um para outro. O código que faz a
 * repetição (Treino.repeticao) é um só, e lê os números daqui. É como um objeto de configuração
 * { id, estilo, modo, ... } passado para uma função genérica em TS.
 *
 * @param id               usado nas traduções (pacoca.treino.<id>) e na contagem de repetições
 * @param estilo           academia ou treino funcional (muda o título exigido e os acessórios que ajudam)
 * @param modo             como se faz uma repetição
 * @param ticksEntreReps   o mínimo de ticks entre duas repetições (20 ticks = 1 segundo)
 * @param queima           quanto peso cada repetição queima
 * @param fome             quanta "exaustão" cada repetição gasta (4 de exaustão = 1 ponto da barra de fome)
 */
public record Aparelho(String id, Estilo estilo, Modo modo, int ticksEntreReps, double queima, float fome) {

	public enum Estilo {
		ACADEMIA(TituloDeSaude.ATIVO),
		FUNCIONAL(TituloDeSaude.FUNCIONAL);

		/** O título que libera a receita destes aparelhos (com a maldição ligada). */
		public final TituloDeSaude titulo;

		Estilo(TituloDeSaude titulo) {
			this.titulo = titulo;
		}
	}

	public enum Modo {
		/** Botão direito no aparelho (ou com o item na mão). */
		CLIQUE,
		/** Em pé dentro do aparelho, agachar e levantar (Shift). Cada vez que levanta conta uma. */
		AGACHAR,
		/** Pular e cair em cima do aparelho. */
		PULO
	}

	public String chaveDoNome() {
		return "pacoca.treino." + id;
	}
}
