package br.com.concordia.apps.concordia.port;

import br.com.concordia.apps.concordia.port.dtos.EtapaCandidata;
import br.com.concordia.apps.concordia.port.dtos.RespostaIa;
import java.util.List;

/**
 * Porta de domínio para consulta a modelos de inteligência artificial
 * para reprogramação e adiantamento de etapas de cronograma.
 */
public interface IIaReprogramacaoClient {

    RespostaIa sugerirAdiantamento(
            EtapaCandidata etapaAtrasada, String motivo, int diasAtraso, List<EtapaCandidata> outrasEtapas);
}
