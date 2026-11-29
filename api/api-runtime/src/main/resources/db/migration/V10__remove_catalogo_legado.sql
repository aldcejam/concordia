-- Remove o catálogo orçamentário legado (insumos, composições e itens de orçamento).
-- O papel de item concreto do orçamento é da AtividadeObra, que já guarda banco, código e tipo
-- da composição e os valores vindos da planilha; nada no código lia ou gravava estas tabelas.
-- Ordem: item_orcamento referencia composicao/insumo; composicao e insumo herdam de item_composicao (JOINED).
DROP TABLE IF EXISTS item_orcamento CASCADE;
DROP TABLE IF EXISTS composicao CASCADE;
DROP TABLE IF EXISTS insumo CASCADE;
DROP TABLE IF EXISTS item_composicao CASCADE;
