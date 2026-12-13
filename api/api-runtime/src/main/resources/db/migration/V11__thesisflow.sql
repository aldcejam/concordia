-- ThesisFlow: terceira aplicação do ChronosFramework (TCC e pesquisa).
-- Segue o padrão <Papel do framework><Aplicação> da V9: cada classe concreta ganha a sua tabela, ligada pelo mesmo id
-- à tabela da classe abstrata do núcleo (herança JOINED).

CREATE TABLE IF NOT EXISTS projeto_thesisflow (
    id         UUID PRIMARY KEY REFERENCES projeto (id) ON DELETE CASCADE,
    autor      VARCHAR(160),
    orientador VARCHAR(160) NOT NULL,
    programa   VARCHAR(160)
);

CREATE TABLE IF NOT EXISTS agrupamento_thesisflow (
    id     UUID PRIMARY KEY REFERENCES agrupamento (id) ON DELETE CASCADE,
    ementa VARCHAR(1000)
);

-- PV1 (CapituloPesquisa). Seções textuais e de formatação são medidas em páginas e avançam pelas páginas validadas
-- pelo orientador; as páginas escritas ficam na quantidade_executada da medição.
CREATE TABLE IF NOT EXISTS atividade_thesisflow (
    id                  UUID PRIMARY KEY REFERENCES atividade (id) ON DELETE CASCADE,
    tipo                VARCHAR(20)   NOT NULL CHECK (tipo IN ('TEXTUAL', 'EMPIRICA', 'FORMATACAO')),
    natureza            VARCHAR(30)   NOT NULL CHECK (natureza IN (
                            'FUNDAMENTACAO', 'SLR', 'TEXTO_GERAL', 'COLETA_CAMPO',
                            'BENCHMARK_CLUSTER', 'ANALISE_RESULTADOS', 'ABNT_BIBTEX')),
    meta_quantidade     NUMERIC(9, 2) NOT NULL CHECK (meta_quantidade > 0),
    unidade_medida      VARCHAR(30)   NOT NULL,
    peso_estimado       NUMERIC(9, 2) NOT NULL CHECK (peso_estimado > 0),
    requer_comite_etica BOOLEAN       NOT NULL DEFAULT FALSE,
    requer_cluster      BOOLEAN       NOT NULL DEFAULT FALSE,
    paginas_validadas   NUMERIC(9, 2) NOT NULL DEFAULT 0 CHECK (paginas_validadas >= 0)
);
