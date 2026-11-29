-- ChronosFramework com vocabulário próprio, sem termos das aplicações:
--   componente_cronograma -> cronograma     grupo_etapas  -> agrupamento
--   recurso_etapa         -> atividade      medicao_etapa -> medicao
--   dependencia_etapa     -> dependencia
-- As tabelas das aplicações são renomeadas na V9; as FKs delas acompanham a tabela renomeada automaticamente.

ALTER TABLE IF EXISTS componente_cronograma RENAME TO cronograma;
ALTER TABLE IF EXISTS grupo_etapas RENAME TO agrupamento;
ALTER TABLE IF EXISTS recurso_etapa RENAME TO atividade;
ALTER TABLE IF EXISTS medicao_etapa RENAME TO medicao;
ALTER TABLE IF EXISTS dependencia_etapa RENAME TO dependencia;

ALTER TABLE medicao RENAME COLUMN id_recurso_etapa TO id_atividade;
ALTER TABLE dependencia RENAME COLUMN id_etapa_predecessora TO id_atividade_predecessora;
ALTER TABLE dependencia RENAME COLUMN id_etapa_sucessora TO id_atividade_sucessora;

ALTER INDEX IF EXISTS uk_componente_cronograma_id_projeto_codigo RENAME TO uk_cronograma_id_projeto_codigo;
ALTER INDEX IF EXISTS idx_dependencia_etapa_projeto RENAME TO idx_dependencia_projeto;

-- Constraints nomeadas explicitamente (V4) e as geradas pelo Postgres a partir do nome antigo da tabela.
DO $$
DECLARE
    r RECORD;
BEGIN
    FOR r IN
        SELECT c.conrelid::regclass AS tabela, c.conname AS antigo,
               replace(replace(replace(replace(replace(replace(replace(c.conname,
                   'componente_cronograma', 'cronograma'),
                   'grupo_etapas', 'agrupamento'),
                   'recurso_etapa', 'atividade'),
                   'medicao_etapa', 'medicao'),
                   'dependencia_etapa', 'dependencia'),
                   'id_etapa_', 'id_atividade_'),
                   'id_recurso_etapa', 'id_atividade') AS novo
        FROM pg_constraint c
        WHERE c.conrelid::regclass::text IN ('cronograma', 'agrupamento', 'atividade', 'medicao', 'dependencia')
    LOOP
        IF r.antigo <> r.novo THEN
            EXECUTE format('ALTER TABLE %s RENAME CONSTRAINT %I TO %I', r.tabela, r.antigo, r.novo);
        END IF;
    END LOOP;
END $$;
