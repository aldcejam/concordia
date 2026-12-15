package br.com.chronos.services.frozen.acesso;

import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.port.IRepositorioProjeto;
import jakarta.persistence.EntityNotFoundException;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.core.GenericTypeResolver;

public final class AcessoProjeto<P extends Projeto, A extends Atividade> {

    private final IRepositorioProjeto<P> repositorio;
    private final Class<A> tipoAtividade;

    public AcessoProjeto(IRepositorioProjeto<P> repositorio, Class<A> tipoAtividade) {
        this.repositorio = Objects.requireNonNull(repositorio, "O acesso ao projeto exige o repositório da aplicação.");
        this.tipoAtividade = Objects.requireNonNull(tipoAtividade, "O acesso ao projeto exige o tipo de atividade.");
    }

    @SuppressWarnings("unchecked")
    public static <T extends Atividade> Class<T> tipoAtividadeDeclarado(
            Class<?> subclasse, Class<?> template, int indice) {
        Class<?>[] argumentos = GenericTypeResolver.resolveTypeArguments(subclasse, template);
        if (argumentos == null
                || indice >= argumentos.length
                || !Atividade.class.isAssignableFrom(argumentos[indice])) {
            throw new IllegalStateException("%s precisa estender %s com o tipo concreto de atividade da aplicação."
                    .formatted(subclasse.getName(), template.getSimpleName()));
        }
        return (Class<T>) argumentos[indice];
    }

    public Class<A> getTipoAtividade() {
        return tipoAtividade;
    }

    public P carregar(UUID projetoId) {
        return repositorio
                .findById(projetoId)
                .orElseThrow(
                        () -> new EntityNotFoundException("Projeto com ID %s não foi encontrado".formatted(projetoId)));
    }

    public P salvar(P projeto) {
        return repositorio.save(projeto);
    }

    public List<A> atividades(P projeto) {
        return tipar(projeto.listarAtividades());
    }

    public Optional<A> buscarAtividade(P projeto, UUID atividadeId) {
        return projeto.listarAtividades().stream()
                .filter(a -> a.getId() != null && a.getId().equals(atividadeId))
                .findFirst()
                .map(this::tipar);
    }

    public List<A> tipar(Collection<? extends Atividade> atividades) {
        return atividades.stream().map(this::tipar).toList();
    }

    private A tipar(Atividade atividade) {
        if (!tipoAtividade.isInstance(atividade)) {
            throw new IllegalStateException("A atividade %s é %s, mas esta aplicação trabalha com %s."
                    .formatted(atividade.getId(), atividade.getClass().getName(), tipoAtividade.getSimpleName()));
        }
        return tipoAtividade.cast(atividade);
    }
}
