package br.com.concordia.apps.devflow.services.projeto;

import br.com.concordia.apps.devflow.entities.hierarquia.AgrupamentoDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.ProjetoDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.valueobjects.TipoItemBacklog;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.test.util.ReflectionTestUtils;

/** Monta um backlog pequeno em memória, com ids atribuídos como se viesse do banco. */
final class DevFlowTestData {

    final ProjetoDevFlow projeto;
    final AgrupamentoDevFlow epico;

    DevFlowTestData(int velocity) {
        projeto = new ProjetoDevFlow("Checkout v2", velocity, "github.com/exemplo/checkout");
        ReflectionTestUtils.setField(projeto, "id", UUID.randomUUID());
        epico = new AgrupamentoDevFlow(projeto, "Pagamentos", "EP-1", null, 1000.0, "Novo fluxo de pagamento");
        ReflectionTestUtils.setField(epico, "id", UUID.randomUUID());
        projeto.adicionarCronograma(epico, null);
    }

    AtividadeDevFlow item(String chave, int pontos, int valor, double horas, double posicao) {
        AtividadeDevFlow item = new AtividadeDevFlow(
                projeto,
                chave,
                "Item " + chave,
                null,
                epico,
                posicao,
                null,
                null,
                TipoItemBacklog.HISTORIA,
                pontos,
                valor,
                "squad-pagamentos",
                "feature/" + chave.toLowerCase(),
                BigDecimal.valueOf(horas),
                "Dado/Quando/Então");
        ReflectionTestUtils.setField(item, "id", UUID.randomUUID());
        projeto.adicionarCronograma(item, epico);
        return item;
    }
}
