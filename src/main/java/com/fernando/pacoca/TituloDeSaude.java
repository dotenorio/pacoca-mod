package com.fernando.pacoca;

/**
 * Os títulos do Nível de Saúde (documento de design, seção 3). Cada um começa num percentual
 * e libera coisas novas. Como na FaixaDePeso, um enum com campos.
 */
public enum TituloDeSaude {
	FORMIGUINHA("formiguinha", 0),
	INICIANTE("iniciante", 20),
	ATIVO("ativo", 40),
	FUNCIONAL("funcional", 60),
	ATLETA("atleta", 80),
	SAUDAVEL("saudavel", 100);

	public final String id;
	/** A partir de quantos % de saúde o jogador ganha este título. */
	public final int aPartirDe;

	TituloDeSaude(String id, int aPartirDe) {
		this.id = id;
		this.aPartirDe = aPartirDe;
	}

	/** O título de quem tem esta saúde: o último cujo "aPartirDe" já foi alcançado. */
	public static TituloDeSaude de(double saude) {
		TituloDeSaude resultado = FORMIGUINHA;
		for (TituloDeSaude titulo : values()) {
			if (saude >= titulo.aPartirDe) {
				resultado = titulo;
			}
		}
		return resultado;
	}

	public String chaveDoNome() {
		return "pacoca.saude.titulo." + id;
	}

	/** O que este título libera, ex.: "Libera: Esteira, Tênis de Corrida e as primeiras receitas fit". */
	public String chaveDoQueLibera() {
		return "pacoca.saude.titulo." + id + ".libera";
	}
}
