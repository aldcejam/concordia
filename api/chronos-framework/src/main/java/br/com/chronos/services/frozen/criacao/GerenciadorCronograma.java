package br.com.chronos.services.frozen.criacao;

import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.entities.dependencia.valueobjects.GrafoDependencias;
import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Cronograma;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.infra.exceptions.ConflitoException;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.port.IRepositorioProjeto;
import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import br.com.chronos.services.hot.criacao.IFabricaCronograma;
import br.com.chronos.services.hot.importacao.ImportadorCronograma;
import br.com.chronos.services.hot.importacao.dtos.VinculoImportado;
import jakarta.annotation.Nullable;
import jakarta.persistence.EntityNotFoundException;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Frozen spot da estrutura do cronograma: cria e remove projetos, monta a árvore pela fábrica (hot spot), grava a
 * importação e cadastra dependências. Tem um só comportamento: os três colaboradores são obrigatórios, então toda
 * aplicação passa pelas mesmas regras de vínculo (sem duplicata, sem ciclo, desfasamento limitado).
 *
 * @param <TipoAgrupamento> agrupamento concreto da aplicação: {@link #criarGrupo} o devolve já tipado
 */
public class GerenciadorCronograma<
        TipoProjeto extends Projeto,
        TipoAgrupamento extends Agrupamento,
        TipoAtividade extends Atividade,
        TipoDadosProjeto,
        TipoDadosAtividade> {
    public static final int DESFASAMENTO_MAXIMO_DIAS = 365;

    private final IFabricaCronograma<TipoProjeto, TipoAgrupamento, TipoAtividade, TipoDadosProjeto, TipoDadosAtividade>
            fabrica;
    private final IRepositorioProjeto<TipoProjeto> repositorio;
    private final IDependenciaRepository dependenciaRepository;

    public GerenciadorCronograma(
            IFabricaCronograma<TipoProjeto, TipoAgrupamento, TipoAtividade, TipoDadosProjeto, TipoDadosAtividade>
                    fabrica,
            IRepositorioProjeto<TipoProjeto> repositorio,
            IDependenciaRepository dependenciaRepository) {
        this.fabrica = Objects.requireNonNull(fabrica, "O GerenciadorCronograma exige a fábrica da aplicação.");
        this.repositorio =
                Objects.requireNonNull(repositorio, "O GerenciadorCronograma exige o repositório de projetos.");
        this.dependenciaRepository = Objects.requireNonNull(
                dependenciaRepository, "O GerenciadorCronograma exige o repositório de dependências.");
    }

    public TipoProjeto criarProjeto(TipoDadosProjeto dados) {
        TipoProjeto projeto = fabrica.criarProjeto(dados);
        return repositorio.save(projeto);
    }

    public List<TipoProjeto> listarProjetos() {
        return repositorio.findAll();
    }

    public TipoProjeto buscarProjeto(UUID projetoId) {
        return carregar(projetoId);
    }

    public void removerProjeto(UUID projetoId) {
        if (!repositorio.existsById(projetoId)) {
            throw new EntityNotFoundException("Projeto com ID %s não foi encontrado".formatted(projetoId));
        }
        repositorio.deleteById(projetoId);
    }

    /**
     * Fluxo fixo da importação: o importador (hot spot) monta o projeto, o núcleo o grava e cadastra cada vínculo
     * declarado pela mesma regra do cadastro manual (recusa duplicata e ciclo).
     */
    public TipoProjeto importar(ImportadorCronograma<TipoProjeto> importador) {
        TipoProjeto projeto = repositorio.save(importador.importar());
        for (VinculoImportado vinculo : importador.getVinculos()) {
            cadastrarDependencia(
                    projeto,
                    vinculo.predecessora(),
                    vinculo.sucessora(),
                    vinculo.tipo(),
                    vinculo.desfasamentoDias(),
                    vinculo.obrigatoria());
        }
        return projeto;
    }

    public TipoAtividade adicionarAtividade(UUID projetoId, TipoDadosAtividade dados, @Nullable UUID paiId) {
        TipoProjeto projeto = carregar(projetoId);
        Agrupamento pai = localizarGrupoPai(projeto, paiId);
        TipoAtividade atividade = fabrica.criarAtividade(projeto, dados);
        return anexar(projeto, atividade, pai);
    }

    public TipoAgrupamento criarGrupo(
            UUID projetoId, String nome, @Nullable String codigo, @Nullable UUID paiId, @Nullable Double posicao) {
        TipoProjeto projeto = carregar(projetoId);
        Agrupamento pai = localizarGrupoPai(projeto, paiId);
        TipoAgrupamento grupo = fabrica.criarGrupo(projeto, nome, codigo, pai, posicao);
        return anexar(projeto, grupo, pai);
    }

    public void removerCronograma(TipoProjeto projeto, Cronograma cronograma) {
        if (cronograma.getPai() != null) {
            cronograma.getPai().remover(cronograma);
        }
        projeto.getCronogramas().remove(cronograma);
    }

    /**
     * Recusa autodependência, vínculo repetido, ciclo e desfasamento fora do limite antes de gravar: a regra vale para
     * todas as aplicações. Sem tipo, o vínculo é Fim → Início; sem obrigatoriedade, é obrigatório; sem desfasamento,
     * começa no mesmo dia.
     */
    public Dependencia cadastrarDependencia(
            TipoProjeto projeto,
            Atividade predecessora,
            Atividade sucessora,
            @Nullable TipoDependencia tipo,
            @Nullable Integer desfasamentoDias,
            @Nullable Boolean obrigatoria) {
        if (predecessora == sucessora) {
            throw new IllegalArgumentException("Uma atividade não pode depender de si mesma.");
        }
        int desfasamento = desfasamentoValido(desfasamentoDias == null ? 0 : desfasamentoDias);
        validarContraExistentes(projeto, predecessora, sucessora);
        Dependencia dependencia = new Dependencia(
                projeto,
                predecessora,
                sucessora,
                tipo == null ? TipoDependencia.FI : tipo,
                desfasamento,
                obrigatoria == null || obrigatoria);
        return dependenciaRepository.save(dependencia);
    }

    public List<Dependencia> listarDependencias(UUID projetoId) {
        return dependenciaRepository.findByProjetoId(projetoId);
    }

    public Dependencia buscarDependencia(UUID projetoId, UUID dependenciaId) {
        return dependenciaRepository
                .findById(dependenciaId)
                .filter(d -> d.getProjeto().getId().equals(projetoId))
                .orElseThrow(() -> new EntityNotFoundException(
                        "Dependência com ID %s não foi encontrada no projeto".formatted(dependenciaId)));
    }

    /** Altera só o que vier preenchido; predecessora e sucessora não mudam, então não há ciclo novo a checar. */
    public Dependencia atualizarDependencia(
            UUID projetoId,
            UUID dependenciaId,
            @Nullable TipoDependencia tipo,
            @Nullable Integer desfasamentoDias,
            @Nullable Boolean obrigatoria) {
        Dependencia dependencia = buscarDependencia(projetoId, dependenciaId);
        dependencia.atualizar(
                tipo == null ? dependencia.getTipo() : tipo,
                desfasamentoDias == null ? dependencia.getDesfasamentoDias() : desfasamentoValido(desfasamentoDias),
                obrigatoria == null ? dependencia.isObrigatoria() : obrigatoria);
        return dependencia;
    }

    public void removerDependencia(UUID projetoId, UUID dependenciaId) {
        dependenciaRepository.delete(buscarDependencia(projetoId, dependenciaId));
    }

    private void validarContraExistentes(TipoProjeto projeto, Atividade predecessora, Atividade sucessora) {
        List<Dependencia> existentes = dependenciaRepository.findByProjetoId(projeto.getId());
        boolean duplicada = existentes.stream()
                .anyMatch(d -> d.getPredecessora().getId().equals(predecessora.getId())
                        && d.getSucessora().getId().equals(sucessora.getId()));
        if (duplicada) {
            throw new ConflitoException(
                    "Já existe um vínculo em que %s depende de %s.".formatted(rotulo(sucessora), rotulo(predecessora)));
        }

        GrafoDependencias grafo = new GrafoDependencias(existentes.stream()
                .map(d -> new GrafoDependencias.Aresta(
                        d.getPredecessora().getId(), d.getSucessora().getId()))
                .toList());
        grafo.detectarCicloAoAdicionar(predecessora.getId(), sucessora.getId()).ifPresent(ciclo -> {
            Map<UUID, Atividade> atividades = projeto.listarAtividades().stream()
                    .collect(Collectors.toMap(Atividade::getId, Function.identity(), (a, b) -> a));
            String caminho = ciclo.stream()
                    .map(id -> atividades.containsKey(id) ? rotulo(atividades.get(id)) : id.toString())
                    .collect(Collectors.joining(" → "));
            throw new ConflitoException(
                    "Vínculo recusado: criaria um ciclo no cronograma (%s). Uma atividade não pode depender, direta ou indiretamente, de si mesma."
                            .formatted(caminho));
        });
    }

    private static int desfasamentoValido(int dias) {
        if (Math.abs(dias) > DESFASAMENTO_MAXIMO_DIAS) {
            throw new IllegalArgumentException("O desfasamento deve estar entre -%d e %d dias."
                    .formatted(DESFASAMENTO_MAXIMO_DIAS, DESFASAMENTO_MAXIMO_DIAS));
        }
        return dias;
    }

    private static String rotulo(Atividade atividade) {
        return atividade.getCodigo() == null ? atividade.getNome() : atividade.getCodigo();
    }

    private TipoProjeto carregar(UUID projetoId) {
        return repositorio
                .findById(projetoId)
                .orElseThrow(
                        () -> new EntityNotFoundException("Projeto com ID %s não foi encontrado".formatted(projetoId)));
    }

    private @Nullable Agrupamento localizarGrupoPai(TipoProjeto projeto, @Nullable UUID paiId) {
        if (paiId == null) {
            return null;
        }
        Cronograma cronograma = projeto.getCronogramas().stream()
                .filter(c -> c.getId().equals(paiId))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException(
                        "Cronograma com ID %s não foi encontrado no projeto".formatted(paiId)));
        if (cronograma instanceof Agrupamento grupo) {
            return grupo;
        }
        throw new IllegalArgumentException("O cronograma pai com ID %s não é um agrupamento.".formatted(paiId));
    }

    /**
     * Encaixa o cronograma na árvore, salva o projeto e devolve a instância que o JPA passou a gerenciar. Quando o
     * projeto já existe, o save faz merge e o cronograma novo vira uma cópia gerenciada (com id); devolver o objeto
     * original deixaria o chamador com id nulo e com alterações que nunca seriam gravadas.
     */
    @SuppressWarnings("unchecked")
    private <TipoCronograma extends Cronograma> TipoCronograma anexar(
            TipoProjeto projeto, TipoCronograma cronograma, @Nullable Agrupamento pai) {
        Set<Cronograma> antes = Collections.newSetFromMap(new IdentityHashMap<>());
        antes.addAll(projeto.getCronogramas());
        projeto.adicionarCronograma(cronograma, pai);
        TipoProjeto salvo = repositorio.save(projeto);
        return salvo.getCronogramas().stream()
                .filter(c -> !antes.contains(c) && c.getClass() == cronograma.getClass())
                .map(c -> (TipoCronograma) c)
                .findFirst()
                .orElse(cronograma);
    }
}
