package br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects;

public enum TipoSecaoPesquisa {
    TEXTUAL,
    EMPIRICA,
    FORMATACAO;

    public static final String UNIDADE_PAGINAS = "PAGINAS";
    public static final String UNIDADE_PADRAO_EMPIRICA = "UNIDADES";

    public boolean medidaEmPaginas() {
        return this != EMPIRICA;
    }

    public NaturezaSecao naturezaPadrao() {
        return switch (this) {
            case TEXTUAL -> NaturezaSecao.TEXTO_GERAL;
            case EMPIRICA -> NaturezaSecao.COLETA_CAMPO;
            case FORMATACAO -> NaturezaSecao.ABNT_BIBTEX;
        };
    }
}
