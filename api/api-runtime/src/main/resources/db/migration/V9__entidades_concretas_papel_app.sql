-- Entidades concretas das aplicações passam a seguir <Papel do framework><Aplicação>,
-- o mesmo padrão de GerenciadorMedicoesObra e VerificadorAtrasosDevFlow:
--   obra              -> projeto_obra        projeto_software -> projeto_devflow
--   grupo_etapas_obra -> agrupamento_obra    epico            -> agrupamento_devflow
--   item_obra_sinapi  -> atividade_obra      user_story_task  -> atividade_devflow
-- As FKs de outras tabelas acompanham a tabela renomeada automaticamente.

ALTER TABLE IF EXISTS obra RENAME TO projeto_obra;
ALTER TABLE IF EXISTS grupo_etapas_obra RENAME TO agrupamento_obra;
ALTER TABLE IF EXISTS item_obra_sinapi RENAME TO atividade_obra;
ALTER TABLE IF EXISTS projeto_software RENAME TO projeto_devflow;
ALTER TABLE IF EXISTS epico RENAME TO agrupamento_devflow;
ALTER TABLE IF EXISTS user_story_task RENAME TO atividade_devflow;

ALTER TABLE item_orcamento RENAME COLUMN id_item_obra_sinapi TO id_atividade_obra;

-- Constraints nomeadas explicitamente (V4) e as geradas pelo Postgres a partir do nome antigo da tabela.
DO $$
DECLARE
    r RECORD;
BEGIN
    FOR r IN
        SELECT c.conrelid::regclass AS tabela, c.conname AS antigo,
               regexp_replace(
                   replace(replace(replace(replace(replace(c.conname,
                       'grupo_etapas_obra', 'agrupamento_obra'),
                       'item_obra_sinapi', 'atividade_obra'),
                       'projeto_software', 'projeto_devflow'),
                       'user_story_task', 'atividade_devflow'),
                       'epico_', 'agrupamento_devflow_'),
                   '^obra_', 'projeto_obra_') AS novo
        FROM pg_constraint c
        WHERE c.conrelid::regclass::text IN (
            'projeto_obra', 'agrupamento_obra', 'atividade_obra',
            'projeto_devflow', 'agrupamento_devflow', 'atividade_devflow', 'item_orcamento')
    LOOP
        IF r.antigo <> r.novo THEN
            EXECUTE format('ALTER TABLE %s RENAME CONSTRAINT %I TO %I', r.tabela, r.antigo, r.novo);
        END IF;
    END LOOP;
END $$;
