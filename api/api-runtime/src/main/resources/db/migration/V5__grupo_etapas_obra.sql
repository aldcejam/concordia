-- GrupoEtapas passa a ser abstrato no ChronosFramework; a classe concreta da aplicação é GrupoEtapasObra.
-- Na herança JOINED cada concreta tem sua tabela, ligada pelo mesmo id da tabela da abstrata.
CREATE TABLE IF NOT EXISTS grupo_etapas_obra (
    id UUID PRIMARY KEY REFERENCES grupo_etapas (id) ON DELETE CASCADE
);

-- Grupos já gravados viram GrupoEtapasObra; sem esta linha eles ficariam só na tabela da classe abstrata
-- e o Hibernate não teria classe concreta para instanciar ao carregá-los.
INSERT INTO grupo_etapas_obra (id)
SELECT g.id FROM grupo_etapas g
WHERE NOT EXISTS (SELECT 1 FROM grupo_etapas_obra o WHERE o.id = g.id);
