package br.com.concordia.apps.thesisflow.services.hot.importacao.dtos;

import java.util.List;

public record EstruturaTccImportada(
        String titulo, String autor, String orientador, String programa, List<BlocoTccImportado> blocos) {}
