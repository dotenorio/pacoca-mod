package com.fernando.pacoca.treino;

import java.util.List;

import com.fernando.pacoca.treino.Aparelho.Estilo;
import com.fernando.pacoca.treino.Aparelho.Modo;

/**
 * Todos os aparelhos da Academia e do Treino Funcional (passo 7), com os seus números.
 *
 * Para comparar: correr 40 blocos queima 1 de peso. Na academia, ~7 repetições de supino fazem o mesmo.
 * O funcional queima mais por repetição, mas gasta muito mais fome (é o "treino rápido e intenso").
 */
public final class Aparelhos {
	private Aparelhos() {
	}

	//                                         id                 estilo            modo         ticks  queima  fome
	public static final Aparelho SUPINO = new Aparelho("supino", Estilo.ACADEMIA, Modo.CLIQUE, 20, 0.15, 0.3f);
	public static final Aparelho BARRA_FIXA = new Aparelho("barra_fixa", Estilo.ACADEMIA, Modo.CLIQUE, 20, 0.15, 0.3f);
	public static final Aparelho BICICLETA = new Aparelho("bicicleta", Estilo.ACADEMIA, Modo.CLIQUE, 8, 0.06, 0.1f);
	public static final Aparelho REMO = new Aparelho("remo", Estilo.ACADEMIA, Modo.CLIQUE, 10, 0.08, 0.15f);
	public static final Aparelho HALTERES = new Aparelho("halteres", Estilo.ACADEMIA, Modo.CLIQUE, 15, 0.10, 0.2f);
	/** O rack é o que mais queima na academia. Cada agachamento = Shift e soltar, em pé dentro dele. */
	public static final Aparelho RACK = new Aparelho("rack", Estilo.ACADEMIA, Modo.AGACHAR, 10, 0.25, 0.4f);

	public static final Aparelho KETTLEBELL = new Aparelho("kettlebell", Estilo.FUNCIONAL, Modo.CLIQUE, 12, 0.18, 0.8f);
	public static final Aparelho CAIXA_DE_SALTO = new Aparelho("caixa_de_salto", Estilo.FUNCIONAL, Modo.PULO, 10, 0.20, 0.8f);
	public static final Aparelho CORDA_NAVAL = new Aparelho("corda_naval", Estilo.FUNCIONAL, Modo.CLIQUE, 6, 0.10, 0.5f);
	public static final Aparelho PNEU = new Aparelho("pneu", Estilo.FUNCIONAL, Modo.CLIQUE, 30, 0.35, 1.2f);
	public static final Aparelho TRENO = new Aparelho("treno", Estilo.FUNCIONAL, Modo.CLIQUE, 15, 0.20, 0.8f);

	/** Os cinco do Treino Funcional (a conquista Funcional pede 10 repetições em cada). */
	public static final List<Aparelho> TREINO_FUNCIONAL = List.of(KETTLEBELL, CAIXA_DE_SALTO, CORDA_NAVAL, PNEU, TRENO);

	/** Todos os aparelhos que contam repetição (a conquista Rato de Academia pede pelo menos uma em cada, e a esteira). */
	public static final List<Aparelho> TODOS = List.of(SUPINO, BARRA_FIXA, BICICLETA, REMO, HALTERES, RACK,
			KETTLEBELL, CAIXA_DE_SALTO, CORDA_NAVAL, PNEU, TRENO);
}
