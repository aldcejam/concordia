package br.com.concordia.apps.concordia.infra.interceptors;

import br.com.concordia.apps.concordia.exceptions.PlanilhaInvalidaException;
import br.com.concordia.apps.concordia.infra.controllers.obra.dtos.ErroImportacaoResponse;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ConcordiaExceptionHandler {

    @ExceptionHandler(PlanilhaInvalidaException.class)
    public ProblemDetail handlePlanilhaInvalida(PlanilhaInvalidaException ex) {
        ProblemDetail problemDetail =
                ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage());
        problemDetail.setTitle("Planilha Inválida");
        problemDetail.setProperty(
                "erros",
                ex.getErros().stream().map(ErroImportacaoResponse::from).toList());
        return problemDetail;
    }
}
