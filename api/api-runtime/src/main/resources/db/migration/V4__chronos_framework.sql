-- ChronosFramework: extração do núcleo genérico com herança JPA JOINED.
-- Banco recriado em dev (ddl-auto=create) e schema alvo em prod (validate).

CREATE TABLE IF NOT EXISTS projeto (
    id                   UUID PRIMARY KEY,
    descricao            VARCHAR(255) NOT NULL,
    status               VARCHAR(20)  NOT NULL,
    nivel_maximo_filhos  INTEGER
);

CREATE TABLE IF NOT EXISTS obra (
    id           UUID PRIMARY KEY REFERENCES projeto (id) ON DELETE CASCADE,
    id_empresa   UUID REFERENCES empresa (id),
    uf           VARCHAR(2)  NOT NULL,
    fuso_horario VARCHAR(50) NOT NULL
);

CREATE TABLE IF NOT EXISTS componente_cronograma (
    id         UUID PRIMARY KEY,
    id_projeto UUID             NOT NULL REFERENCES projeto (id) ON DELETE CASCADE,
    id_pai     UUID REFERENCES componente_cronograma (id) ON DELETE CASCADE,
    nome       VARCHAR(2000)    NOT NULL,
    codigo_eap VARCHAR(80),
    posicao    DOUBLE PRECISION NOT NULL DEFAULT 1000.0
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_componente_cronograma_id_projeto_codigo_eap
    ON componente_cronograma (id_projeto, codigo_eap)
    WHERE codigo_eap IS NOT NULL;

CREATE TABLE IF NOT EXISTS grupo_etapas (
    id                   UUID PRIMARY KEY REFERENCES componente_cronograma (id) ON DELETE CASCADE,
    progresso_consolidado NUMERIC(7, 4) DEFAULT 0
);

CREATE TABLE IF NOT EXISTS recurso_etapa (
    id                  UUID PRIMARY KEY REFERENCES componente_cronograma (id) ON DELETE CASCADE,
    descricao           VARCHAR(2000) NOT NULL,
    inicio              TIMESTAMP(6) WITH TIME ZONE,
    fim                 TIMESTAMP(6) WITH TIME ZONE,
    prazo_esperado_dias INTEGER,
    early_start         TIMESTAMP(6) WITH TIME ZONE,
    early_finish        TIMESTAMP(6) WITH TIME ZONE,
    late_start          TIMESTAMP(6) WITH TIME ZONE,
    late_finish         TIMESTAMP(6) WITH TIME ZONE,
    folga_dias          INTEGER,
    caminho_critico     BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS item_obra_sinapi (
    id                    UUID PRIMARY KEY REFERENCES recurso_etapa (id) ON DELETE CASCADE,
    banco_orcamento       VARCHAR(80),
    codigo_composicao     VARCHAR(80),
    tipo_composicao       VARCHAR(160),
    macroetapa            VARCHAR(255),
    unidade_orcamento     VARCHAR(40),
    quantidade_orcada     NUMERIC(19, 4),
    valor_unitario_orcado NUMERIC(19, 4),
    valor_unitario_base   NUMERIC(19, 4),
    percentual_bdi        NUMERIC(7, 4),
    valor_total_orcado    NUMERIC(19, 2)
);

CREATE TABLE IF NOT EXISTS medicao_etapa (
    id                   UUID PRIMARY KEY,
    id_recurso_etapa     UUID         NOT NULL REFERENCES recurso_etapa (id) ON DELETE CASCADE,
    percentual_executado NUMERIC(5, 2)  NOT NULL,
    quantidade_executada NUMERIC(15, 2) NOT NULL,
    observacao           VARCHAR(1000),
    motivo_atraso        VARCHAR(500),
    dias_atraso          INTEGER,
    registrada_em        TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE TABLE IF NOT EXISTS dependencia_etapa (
    id                    UUID PRIMARY KEY,
    id_projeto            UUID       NOT NULL REFERENCES projeto (id) ON DELETE CASCADE,
    id_etapa_predecessora UUID       NOT NULL REFERENCES recurso_etapa (id) ON DELETE CASCADE,
    id_etapa_sucessora    UUID       NOT NULL REFERENCES recurso_etapa (id) ON DELETE CASCADE,
    tipo                  VARCHAR(2) NOT NULL CHECK (tipo IN ('FI', 'II', 'FF')),
    desfasamento_dias     INTEGER    NOT NULL DEFAULT 0,
    obrigatoria           BOOLEAN    NOT NULL DEFAULT TRUE,
    criada_em             TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_dependencia_etapa_par UNIQUE (id_etapa_predecessora, id_etapa_sucessora),
    CONSTRAINT ck_dependencia_etapa_distintas CHECK (id_etapa_predecessora <> id_etapa_sucessora)
);

CREATE INDEX IF NOT EXISTS idx_dependencia_etapa_projeto ON dependencia_etapa (id_projeto);

ALTER TABLE item_orcamento DROP CONSTRAINT IF EXISTS item_orcamento_id_etapa_obra_fkey;
ALTER TABLE item_orcamento RENAME COLUMN id_etapa_obra TO id_item_obra_sinapi;
ALTER TABLE item_orcamento
    ADD CONSTRAINT fk_item_orcamento_item_obra_sinapi
        FOREIGN KEY (id_item_obra_sinapi) REFERENCES item_obra_sinapi (id) ON DELETE CASCADE;
