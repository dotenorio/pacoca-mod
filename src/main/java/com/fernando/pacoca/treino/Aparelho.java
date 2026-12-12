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
 * @param metrosPorRep     nos aparelhos de distância (bicicleta, remo, trenó), quantos metros vale cada
 *                         "repetição"; 0 nos outros. Com isso a tela mostra km e metros em vez de repetições.
 */
public record Aparelho(String id, Estilo estilo, Modo modo, int ticksEntreReps, double queima, float fome, double metrosPorRep) {

	/** Atalho para os aparelhos que contam repetições (sem distância). Como um parâmetro com valor padrão no TS. */
	public Aparelho(String id, Estilo estilo, Modo modo, int ticksEntreReps, double queima, float fome) {
		this(id, estilo, modo, ticksEntreReps, queima, fome, 0);
	}

	/** Conta distância (bicicleta, remo, trenó) em vez de repetições? */
	public boolean contaDistancia() {
		return metrosPorRep > 0;
	}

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
		PULO,
		/** Sentado no aparelho (botão direito senta, Shift levanta), segurando W: conta distância. */
		PEDALAR,
		/** Sentado no banco, cada Espaço é uma repetição (os dois braços empurram). */
		SENTADO_EMPURRAR,
		/** Em pé entre as colunas, cada pulo (Espaço) é uma barra. */
		PENDURAR,
		/** Encostado atrás do aparelho, olhando para ele e segurando W: empurra e conta distância. */
		EMPURRAR
	}

	public String chaveDoNome() {
		return "pacoca.treino." + id;
	}
}
