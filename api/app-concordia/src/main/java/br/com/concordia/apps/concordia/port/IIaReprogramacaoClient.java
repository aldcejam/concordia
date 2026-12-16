package br.com.concordia.apps.concordia.port;

import br.com.concordia.apps.concordia.port.dtos.EtapaCandidata;
import br.com.concordia.apps.concordia.port.dtos.RespostaIa;
import java.util.List;

public interface IIaReprogramacaoClient {

    RespostaIa sugerirAdiantamento(
            EtapaCandidata etapaAtrasada, String motivo, int diasAtraso, List<EtapaCandidata> outrasEtapas);
}
