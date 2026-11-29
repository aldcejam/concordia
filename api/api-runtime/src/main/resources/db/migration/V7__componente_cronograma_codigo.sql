-- O identificador do componente pertence ao framework e não ao vocabulário de uma aplicação
-- (código EAP na obra, chave da história no DevFlow): passa a se chamar apenas "codigo".
ALTER TABLE componente_cronograma RENAME COLUMN codigo_eap TO codigo;

ALTER INDEX IF EXISTS uk_componente_cronograma_id_projeto_codigo_eap
    RENAME TO uk_componente_cronograma_id_projeto_codigo;
