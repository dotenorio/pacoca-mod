package com.fernando.pacoca.treino;

import java.util.List;

import com.fernando.pacoca.treino.Aparelho.Estilo;
import com.fernando.pacoca.treino.Aparelho.Modo;

/**
 * Todos os aparelhos da Academia e do Treino Funcional (passo 7), com os seus números.
 *
 * Para comparar: correr 200 blocos na rua queima 1 de peso. Na academia, ~7 repetições de supino fazem o mesmo.
 * O funcional queima mais rápido, e a fome também vem mais rápido (é o "treino rápido e intenso").
 *
 * A fome é uns 4 de exaustão para cada 1 de peso (Treino.FOME_POR_PESO): queimar 1 de peso custa meia coxinha.
 * Uma paçoca devolve duas coxinhas e engorda 3, então quem treina emagrece, mas precisa comer no caminho.
 */
public final class Aparelhos {
	private Aparelhos() {
	}

	//                                         id                 estilo            modo         ticks  queima  fome
	/** Supino: senta no banco (botão direito) e cada Espaço é uma repetição. */
	public static final Aparelho SUPINO = new Aparelho("supino", Estilo.ACADEMIA, Modo.SENTADO_EMPURRAR, 20, 0.15, 0.6f);
	/** Barra fixa: em pé entre as colunas, cada pulo é uma barra. */
	public static final Aparelho BARRA_FIXA = new Aparelho("barra_fixa", Estilo.ACADEMIA, Modo.PENDURAR, 20, 0.15, 0.6f);
	/** Bicicleta: sentado, segurando W. Cada segundo pedalando vale 10 m (36 km/h). */
	public static final Aparelho BICICLETA = new Aparelho("bicicleta", Estilo.ACADEMIA, Modo.PEDALAR, 20, 0.15, 0.6f, 10);
	/** Remo: sentado, segurando W. Cada segundo remando vale 5 m (uma remada forte). */
	public static final Aparelho REMO = new Aparelho("remo", Estilo.ACADEMIA, Modo.PEDALAR, 20, 0.16, 0.64f, 5);
	public static final Aparelho HALTERES = new Aparelho("halteres", Estilo.ACADEMIA, Modo.CLIQUE, 15, 0.10, 0.4f);
	/** O rack é o que mais queima na academia. Cada agachamento = Shift e soltar, em pé dentro dele. */
	public static final Aparelho RACK = new Aparelho("rack", Estilo.ACADEMIA, Modo.AGACHAR, 10, 0.25, 1.0f);

	public static final Aparelho KETTLEBELL = new Aparelho("kettlebell", Estilo.FUNCIONAL, Modo.CLIQUE, 12, 0.18, 0.8f);
	public static final Aparelho CAIXA_DE_SALTO = new Aparelho("caixa_de_salto", Estilo.FUNCIONAL, Modo.PULO, 10, 0.20, 0.8f);
	public static final Aparelho CORDA_NAVAL = new Aparelho("corda_naval", Estilo.FUNCIONAL, Modo.CLIQUE, 6, 0.10, 0.5f);
	public static final Aparelho PNEU = new Aparelho("pneu", Estilo.FUNCIONAL, Modo.CLIQUE, 30, 0.35, 1.2f);
	/** Trenó: encostado atrás dele, segurando W. Cada 3/4 de segundo empurrando vale 2 m. */
	public static final Aparelho TRENO = new Aparelho("treno", Estilo.FUNCIONAL, Modo.EMPURRAR, 15, 0.20, 0.8f, 2);

	/** Os cinco do Treino Funcional (a conquista Funcional pede 10 repetições em cada). */
	public static final List<Aparelho> TREINO_FUNCIONAL = List.of(KETTLEBELL, CAIXA_DE_SALTO, CORDA_NAVAL, PNEU, TRENO);

	/** Todos os aparelhos que contam repetição (a conquista Rato de Academia pede pelo menos uma em cada, e a esteira). */
	public static final List<Aparelho> TODOS = List.of(SUPINO, BARRA_FIXA, BICICLETA, REMO, HALTERES, RACK,
			KETTLEBELL, CAIXA_DE_SALTO, CORDA_NAVAL, PNEU, TRENO);
}
