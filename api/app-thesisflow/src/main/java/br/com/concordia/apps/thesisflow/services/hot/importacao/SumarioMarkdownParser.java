package br.com.concordia.apps.thesisflow.services.hot.importacao;

import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.NaturezaSecao;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.TipoSecaoPesquisa;
import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.BlocoTccImportado;
import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.EstruturaTccImportada;
import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.SecaoTccImportada;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SumarioMarkdownParser {

    private static final Pattern BLOCO = Pattern.compile("^##\\s+\\[([^\\]]+)]\\s*(.*)$");
    private static final Pattern SECAO = Pattern.compile("^###\\s+\\[([^\\]]+)]\\s*(.*)$");
    private static final Pattern TITULO = Pattern.compile("^#\\s+(.+)$");
    private static final Set<String> CHAVES_CABECALHO = Set.of("titulo", "autor", "orientador", "programa");
    private static final Set<String> CHAVES_SECAO =
            Set.of("tipo", "natureza", "meta", "unidade", "peso", "comite", "cluster", "dependede");

    private static final class BlocoEmMontagem {
        final String codigo;
        final String nome;
        final StringBuilder ementa = new StringBuilder();
        final List<SecaoEmMontagem> secoes = new ArrayList<>();

        BlocoEmMontagem(String codigo, String nome) {
            this.codigo = codigo;
            this.nome = nome;
        }
    }

    private static final class SecaoEmMontagem {
        final SecaoTccImportada base;
        final StringBuilder descricao = new StringBuilder();

        SecaoEmMontagem(SecaoTccImportada base) {
            this.base = base;
        }

        SecaoTccImportada montar() {
            String texto = descricao.toString().trim();
            return new SecaoTccImportada(
                    base.codigo(),
                    base.titulo(),
                    texto.isEmpty() ? null : texto,
                    base.tipo(),
                    base.natureza(),
                    base.meta(),
                    base.unidade(),
                    base.peso(),
                    base.comite(),
                    base.cluster(),
                    base.dependeDe());
        }
    }

    public EstruturaTccImportada ler(String conteudo) {
        if (conteudo == null || conteudo.isBlank()) {
            throw new IllegalArgumentException("O arquivo Markdown está vazio.");
        }
        String[] linhas = conteudo.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
        Map<String, String> cabecalho = new LinkedHashMap<>();
        int inicio = lerFrontmatter(linhas, cabecalho);

        List<BlocoEmMontagem> blocos = new ArrayList<>();
        BlocoEmMontagem blocoAtual = null;
        SecaoEmMontagem secaoAtual = null;
        for (int i = inicio; i < linhas.length; i++) {
            int numero = i + 1;
            String linha = linhas[i].strip();
            if (linha.isEmpty() || linha.startsWith("<!--")) {
                continue;
            }
            Matcher secao = SECAO.matcher(linha);
            Matcher bloco = BLOCO.matcher(linha);
            Matcher titulo = TITULO.matcher(linha);
            if (secao.matches()) {
                if (blocoAtual == null) {
                    throw erro(
                            numero,
                            "a seção [%s] aparece antes de qualquer bloco (## [COD] Nome)."
                                    .formatted(secao.group(1).trim()));
                }
                secaoAtual = new SecaoEmMontagem(lerSecao(numero, secao.group(1).trim(), secao.group(2)));
                blocoAtual.secoes.add(secaoAtual);
            } else if (bloco.matches()) {
                String nome = bloco.group(2).strip();
                if (nome.isEmpty()) {
                    throw erro(
                            numero,
                            "o bloco [%s] precisa de um nome."
                                    .formatted(bloco.group(1).trim()));
                }
                blocoAtual = new BlocoEmMontagem(bloco.group(1).trim(), nome);
                blocos.add(blocoAtual);
                secaoAtual = null;
            } else if (linha.startsWith("##")) {
                throw erro(
                        numero,
                        "títulos de bloco e de seção precisam de um código: '## [COD] Nome' ou '### [COD] Título | chave=valor'.");
            } else if (titulo.matches()) {
                cabecalho.putIfAbsent("titulo", titulo.group(1).strip());
            } else if (linha.startsWith(">") && blocoAtual != null && secaoAtual == null) {
                anexar(blocoAtual.ementa, linha.substring(1).strip());
            } else if (secaoAtual != null) {
                anexar(secaoAtual.descricao, linha);
            } else if (blocoAtual != null) {
                anexar(blocoAtual.ementa, linha);
            }
        }

        if (blocos.isEmpty()) {
            throw new IllegalArgumentException("O Markdown não tem nenhum bloco (## [COD] Nome).");
        }
        List<BlocoTccImportado> resultado = blocos.stream()
                .map(b -> new BlocoTccImportado(
                        b.codigo,
                        b.nome,
                        b.ementa.isEmpty() ? null : b.ementa.toString(),
                        b.secoes.stream().map(SecaoEmMontagem::montar).toList()))
                .toList();
        return new EstruturaTccImportada(
                cabecalho.get("titulo"),
                cabecalho.get("autor"),
                cabecalho.get("orientador"),
                cabecalho.get("programa"),
                resultado);
    }

    private static int lerFrontmatter(String[] linhas, Map<String, String> cabecalho) {
        int i = 0;
        while (i < linhas.length && linhas[i].isBlank()) {
            i++;
        }
        if (i >= linhas.length || !linhas[i].strip().equals("---")) {
            return i;
        }
        int abertura = i + 1;
        for (i = i + 1; i < linhas.length; i++) {
            String linha = linhas[i].strip();
            if (linha.equals("---")) {
                return i + 1;
            }
            if (linha.isEmpty() || linha.startsWith("#")) {
                continue;
            }
            int separador = linha.indexOf(':');
            if (separador <= 0) {
                throw erro(i + 1, "o cabeçalho espera 'chave: valor'.");
            }
            String chave = linha.substring(0, separador).strip().toLowerCase(Locale.ROOT);
            if (!CHAVES_CABECALHO.contains(chave)) {
                throw erro(
                        i + 1,
                        "chave '%s' desconhecida no cabeçalho; use %s."
                                .formatted(
                                        chave,
                                        String.join(
                                                ", ",
                                                CHAVES_CABECALHO.stream()
                                                        .sorted()
                                                        .toList())));
            }
            cabecalho.put(chave, semAspas(linha.substring(separador + 1).strip()));
        }
        throw erro(abertura, "o cabeçalho aberto com '---' não foi fechado.");
    }

    private static SecaoTccImportada lerSecao(int numero, String codigo, String resto) {
        String[] partes = resto.split("\\|", -1);
        String titulo = partes[0].strip();
        if (titulo.isEmpty()) {
            throw erro(numero, "a seção [%s] precisa de um título.".formatted(codigo));
        }
        Map<String, String> metadados = new LinkedHashMap<>();
        for (int p = 1; p < partes.length; p++) {
            String par = partes[p].strip();
            if (par.isEmpty()) {
                continue;
            }
            int igual = par.indexOf('=');
            if (igual <= 0) {
                throw erro(numero, "metadado '%s' de [%s] deve ser 'chave=valor'.".formatted(par, codigo));
            }
            String chave = par.substring(0, igual).strip().toLowerCase(Locale.ROOT);
            if (!CHAVES_SECAO.contains(chave)) {
                throw erro(
                        numero,
                        "metadado '%s' desconhecido em [%s]; use tipo, natureza, meta, unidade, peso, comite, cluster ou dependeDe."
                                .formatted(par.substring(0, igual).strip(), codigo));
            }
            metadados.put(chave, par.substring(igual + 1).strip());
        }
        if (!metadados.containsKey("meta")) {
            throw erro(numero, "a seção [%s] precisa de meta=<páginas ou unidades>.".formatted(codigo));
        }
        return new SecaoTccImportada(
                codigo,
                titulo,
                null,
                enumOuNulo(numero, codigo, "tipo", metadados.get("tipo"), TipoSecaoPesquisa.class),
                enumOuNulo(numero, codigo, "natureza", metadados.get("natureza"), NaturezaSecao.class),
                numero(numero, codigo, "meta", metadados.get("meta")),
                metadados.get("unidade"),
                metadados.containsKey("peso") ? numero(numero, codigo, "peso", metadados.get("peso")) : null,
                booleano(numero, codigo, "comite", metadados.get("comite")),
                booleano(numero, codigo, "cluster", metadados.get("cluster")),
                metadados.containsKey("dependede")
                        ? Arrays.stream(metadados.get("dependede").split(","))
                                .map(String::strip)
                                .filter(s -> !s.isEmpty())
                                .toList()
                        : List.of());
    }

    private static <TipoEnum extends Enum<TipoEnum>> TipoEnum enumOuNulo(
            int numero, String codigo, String chave, String valor, Class<TipoEnum> tipo) {
        if (valor == null || valor.isEmpty()) {
            return null;
        }
        try {
            return Enum.valueOf(tipo, valor.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw erro(
                    numero,
                    "%s=%s inválido em [%s]; use %s."
                            .formatted(chave, valor, codigo, Arrays.toString(tipo.getEnumConstants())));
        }
    }

    private static BigDecimal numero(int numero, String codigo, String chave, String valor) {
        try {
            return new BigDecimal(valor.replace(',', '.'));
        } catch (NumberFormatException e) {
            throw erro(numero, "%s=%s não é um número em [%s].".formatted(chave, valor, codigo));
        }
    }

    private static boolean booleano(int numero, String codigo, String chave, String valor) {
        if (valor == null || valor.isEmpty()) {
            return false;
        }
        return switch (valor.toLowerCase(Locale.ROOT)) {
            case "true", "sim", "s", "1" -> true;
            case "false", "nao", "não", "n", "0" -> false;
            default -> throw erro(numero, "%s=%s em [%s] deve ser true ou false.".formatted(chave, valor, codigo));
        };
    }

    private static void anexar(StringBuilder destino, String texto) {
        if (!destino.isEmpty()) {
            destino.append('\n');
        }
        destino.append(texto);
    }

    private static String semAspas(String valor) {
        if (valor.length() >= 2
                && ((valor.startsWith("\"") && valor.endsWith("\""))
                        || (valor.startsWith("'") && valor.endsWith("'")))) {
            return valor.substring(1, valor.length() - 1);
        }
        return valor;
    }

    private static IllegalArgumentException erro(int linha, String mensagem) {
        return new IllegalArgumentException("Markdown, linha %d: %s".formatted(linha, mensagem));
    }
}
