package com.fernando.pacoca;

import net.minecraft.ChatFormatting;

/**
 * As cinco faixas de peso do documento de design.
 *
 * "enum" em Java é parecido com um union de strings do TS ("abaixo" | "leve" | ...), mas cada valor
 * é um objeto de verdade: pode ter campos (o peso máximo, a cor) e métodos. E só existem estes cinco;
 * ninguém consegue criar um sexto com "new".
 */
public enum FaixaDePeso {
	//          id               até   cor no HUD   cor no texto
	ABAIXO_DO_PESO("abaixo_do_peso", 19, 0xFF5DADE2, ChatFormatting.AQUA),
	LEVE("leve", 39, 0xFFA8D86B, ChatFormatting.GREEN),
	PESO_IDEAL("peso_ideal", 60, 0xFF3FBF3F, ChatFormatting.DARK_GREEN),
	ACIMA_DO_PESO("acima_do_peso", 80, 0xFFF5A623, ChatFormatting.GOLD),
	MUITO_ACIMA("muito_acima", 100, 0xFFE0433A, ChatFormatting.RED);

	/** Usado nas chaves de tradução: pacoca.peso.faixa.<id>. */
	public final String id;
	/** O maior peso (arredondado) que ainda é desta faixa. */
	public final int ate;
	/** Cor da barra no HUD, no formato 0xAARRGGBB. */
	public final int corDaBarra;
	/** Cor do nome da faixa nas mensagens. */
	public final ChatFormatting corDoTexto;

	// O construtor de um enum é chamado uma vez para cada valor lá em cima.
	FaixaDePeso(String id, int ate, int corDaBarra, ChatFormatting corDoTexto) {
		this.id = id;
		this.ate = ate;
		this.corDaBarra = corDaBarra;
		this.corDoTexto = corDoTexto;
	}

	/** Em que faixa está este peso. values() devolve todos os valores, na ordem em que foram escritos. */
	public static FaixaDePeso de(double peso) {
		long arredondado = Math.round(peso);
		for (FaixaDePeso faixa : values()) {
			if (arredondado <= faixa.ate) {
				return faixa;
			}
		}
		return MUITO_ACIMA;
	}

	public String chaveDoNome() {
		return "pacoca.peso.faixa." + id;
	}

	public String chaveDoEfeito() {
		return "pacoca.peso.faixa." + id + ".efeito";
	}
}
