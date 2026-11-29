-- DevFlow: segunda aplicação do ChronosFramework (sprints ágeis).
-- Cada classe concreta da aplicação ganha a sua tabela, ligada pelo mesmo id à tabela da classe abstrata do núcleo.

CREATE TABLE IF NOT EXISTS projeto_software (
    id              UUID PRIMARY KEY REFERENCES projeto (id) ON DELETE CASCADE,
    velocity_pontos INTEGER NOT NULL CHECK (velocity_pontos > 0),
    repositorio     VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS epico (
    id       UUID PRIMARY KEY REFERENCES grupo_etapas (id) ON DELETE CASCADE,
    objetivo VARCHAR(1000)
);

CREATE TABLE IF NOT EXISTS user_story_task (
    id                  UUID PRIMARY KEY REFERENCES recurso_etapa (id) ON DELETE CASCADE,
    tipo                VARCHAR(10)   NOT NULL CHECK (tipo IN ('HISTORIA', 'TAREFA')),
    story_points        INTEGER       NOT NULL CHECK (story_points IN (1, 2, 3, 5, 8, 13, 21)),
    valor_negocio       INTEGER       NOT NULL CHECK (valor_negocio >= 0),
    squad               VARCHAR(80),
    branch              VARCHAR(255),
    horas_estimadas     NUMERIC(9, 2) NOT NULL CHECK (horas_estimadas > 0),
    criterios_aceite    VARCHAR(4000),
    criterios_atendidos BOOLEAN       NOT NULL DEFAULT FALSE
);
