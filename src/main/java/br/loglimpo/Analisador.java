package br.loglimpo;

import br.loglimpo.Trecho.Tipo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Entende uma linha de log. Não depende do IntelliJ, por isso dá para testar sozinho.
 * Guarda estado (pacote da aplicação, SQL em andamento): use uma instância por console.
 */
public final class Analisador {
    private static final int TAMANHO_MAXIMO = 20_000;
    private static final String NIVEIS = "TRACE|DEBUG|INFO|WARNING|WARN|ERROR|FATAL|SEVERE|CONFIG|FINEST|FINER|FINE";
    private static final String DATA_HORA =
            "(?:\\d{4}-\\d{2}-\\d{2}[T ])?(?<hora>\\d{2}:\\d{2}:\\d{2})(?:[.,]\\d+)?(?:Z|[+-]\\d{2}:?\\d{2})?";

    /** Spring Boot: data INFO pid --- [app] [thread] logger : mensagem */
    private static final Pattern SPRING = Pattern.compile(
            "^" + DATA_HORA + "\\s+(?<nivel>" + NIVEIS + ")\\s+\\d*\\s*---\\s+(?:\\[[^\\]]*\\]\\s*)+(?<logger>\\S+)\\s*:(?: |$)");
    /** Logback padrão: hora [thread] INFO logger - mensagem */
    private static final Pattern LOGBACK = Pattern.compile(
            "^" + DATA_HORA + "\\s+\\[[^\\]]*\\]\\s+(?<nivel>" + NIVEIS + ")\\s+(?<logger>[\\w.$\\[\\]/-]+)\\s+--?(?: |$)");
    /** Quarkus, Log4j e parecidos: data INFO [logger] (thread) mensagem */
    private static final Pattern LOGGER_ENTRE_COLCHETES = Pattern.compile(
            "^" + DATA_HORA + "\\s+(?<nivel>" + NIVEIS + ")\\s+\\[(?<logger>[\\w.$]+)\\]\\s+(?:\\([^)]*\\)\\s+)?");
    /** Só o nível no começo: [INFO] ..., ERROR: ..., 10:00:00 WARN ... */
    private static final Pattern SO_NIVEL = Pattern.compile(
            "^(?:" + DATA_HORA + "\\s+)?(?:\\[[^\\]]*\\]\\s+)?\\[?(?<nivel>" + NIVEIS + ")(?:\\]|:|\\s)\\s*");

    private static final Pattern FRAME = Pattern.compile("^\\s+at (?:[^\\s(]*/)?(?<metodo>[\\w.$<>]+)\\(.*");
    private static final Pattern RESTO_DA_PILHA = Pattern.compile("^\\s+\\.\\.\\. \\d+ (?:more|common frames omitted).*");
    private static final Pattern EXCECAO = Pattern.compile(
            "^\\s*(?:Caused by: |Suppressed: |Exception in thread .*|(?:[\\w$]+\\.)+[\\w$]*(?:Exception|Error)(?::|\\s*$)).*");
    private static final Pattern INICIO_DO_APP = Pattern.compile("^Starting \\S+ .*using Java .*");

    private String[] pacoteDoApp;
    private boolean dentroDeSql;

    /** Devolve null quando não há nada a destacar. */
    public synchronized LinhaAnalisada analisar(String linhaBruta) {
        String linha = semQuebra(linhaBruta);
        if (linha.isBlank() || linha.length() > TAMANHO_MAXIMO) return null;

        if (linha.startsWith("Hibernate:")) {
            dentroDeSql = true;
            List<Trecho> trechos = new ArrayList<>();
            por(trechos, 0, 10, Tipo.RUIDO);
            por(trechos, 10, linha.length(), Tipo.SQL);
            return new LinhaAnalisada(trechos, Origem.SQL, 0);
        }

        Matcher frame = FRAME.matcher(linha);
        if (frame.matches()) {
            dentroDeSql = false;
            Tipo tipo = origemDoFrame(frame).ehBiblioteca() ? Tipo.RUIDO : Tipo.FRAME_APP;
            return simples(linha, tipo);
        }
        if (RESTO_DA_PILHA.matcher(linha).matches()) return simples(linha, Tipo.RUIDO);
        if (EXCECAO.matcher(linha).matches()) {
            dentroDeSql = false;
            return simples(linha, Tipo.TEXTO_ERRO);
        }
        // SQL formatado: as linhas seguintes vêm recuadas
        if (dentroDeSql && Character.isWhitespace(linha.charAt(0))) return simples(linha, Tipo.SQL);
        dentroDeSql = false;

        for (Pattern formato : List.of(SPRING, LOGBACK, LOGGER_ENTRE_COLCHETES)) {
            Matcher m = formato.matcher(linha);
            if (m.find()) return comLogger(linha, m);
        }
        Matcher m = SO_NIVEL.matcher(linha);
        if (m.find()) {
            List<Trecho> trechos = new ArrayList<>();
            Nivel nivel = cabecalho(trechos, m, m.end());
            mensagem(trechos, nivel, m.end(), linha.length());
            return new LinhaAnalisada(trechos, null, 0);
        }
        return null;
    }

    /** Biblioteca dona da linha da pilha de erro, ou null se não for pilha ou se puder ser código do app. */
    public static Origem bibliotecaDoFrame(String linhaBruta) {
        Matcher m = FRAME.matcher(semQuebra(linhaBruta));
        return m.matches() ? Origem.daBiblioteca(classeDoMetodo(m.group("metodo"))) : null;
    }

    /** Texto que substitui as linhas recolhidas de uma pilha de erro. */
    static String resumo(List<String> linhas) {
        Set<String> nomes = new LinkedHashSet<>();
        for (String linha : linhas) {
            Origem origem = bibliotecaDoFrame(linha);
            if (origem != null) nomes.add(origem.etiqueta);
        }
        String quantidade = linhas.size() == 1 ? "1 linha" : linhas.size() + " linhas";
        return "  … " + quantidade + " de biblioteca (" + String.join(", ", nomes) + ")";
    }

    private LinhaAnalisada comLogger(String linha, Matcher m) {
        String logger = m.group("logger");
        if (INICIO_DO_APP.matcher(linha.substring(m.end())).matches()) aprenderPacote(logger);
        Origem origem = origemDe(logger);

        List<Trecho> trechos = new ArrayList<>();
        Nivel nivel = cabecalho(trechos, m, m.start("logger"));
        por(trechos, m.start("logger"), m.end("logger"), origem == Origem.APP ? Tipo.LOGGER_APP : Tipo.LOGGER);
        por(trechos, m.end("logger"), m.end(), Tipo.RUIDO);
        mensagem(trechos, nivel, m.end(), linha.length());
        return new LinhaAnalisada(trechos, origem, m.start("logger"));
    }

    /** Hora e nível em destaque; todo o resto até {@code fim} vira ruído. */
    private static Nivel cabecalho(List<Trecho> trechos, Matcher m, int fim) {
        int posicao = 0;
        if (m.group("hora") != null) {
            por(trechos, 0, m.start("hora"), Tipo.RUIDO);
            por(trechos, m.start("hora"), m.end("hora"), Tipo.HORA);
            posicao = m.end("hora");
        }
        Nivel nivel = Nivel.de(m.group("nivel"));
        por(trechos, posicao, m.start("nivel"), Tipo.RUIDO);
        por(trechos, m.start("nivel"), m.end("nivel"), switch (nivel) {
            case ERRO -> Tipo.NIVEL_ERRO;
            case AVISO -> Tipo.NIVEL_AVISO;
            case INFO -> Tipo.NIVEL_INFO;
            case DEBUG -> Tipo.NIVEL_DEBUG;
        });
        por(trechos, m.end("nivel"), fim, Tipo.RUIDO);
        return nivel;
    }

    private static void mensagem(List<Trecho> trechos, Nivel nivel, int inicio, int fim) {
        switch (nivel) {
            case ERRO -> por(trechos, inicio, fim, Tipo.TEXTO_ERRO);
            case AVISO -> por(trechos, inicio, fim, Tipo.TEXTO_AVISO);
            case DEBUG -> por(trechos, inicio, fim, Tipo.TEXTO_DEBUG);
            case INFO -> { } // cor normal do console
        }
    }

    private void aprenderPacote(String logger) {
        String[] partes = logger.split("\\.");
        // Três níveis bastam para reconhecer o projeto e ainda pegar os subpacotes dele
        pacoteDoApp = Arrays.copyOf(partes, Math.min(partes.length - 1, 3));
    }

    private Origem origemDe(String classe) {
        if (ehDoApp(classe)) return Origem.APP;
        Origem biblioteca = Origem.daBiblioteca(classe);
        if (biblioteca != null) return biblioteca;
        // Sem saber o pacote do projeto, o que não é biblioteca conhecida provavelmente é dele
        return pacoteDoApp == null || pacoteDoApp.length == 0 ? Origem.APP : Origem.OUTRA;
    }

    private Origem origemDoFrame(Matcher frame) {
        return origemDe(classeDoMetodo(frame.group("metodo")));
    }

    private boolean ehDoApp(String classe) {
        if (pacoteDoApp == null || pacoteDoApp.length == 0) return false;
        String[] partes = classe.split("\\.");
        if (partes.length <= pacoteDoApp.length) return false;
        for (int i = 0; i < pacoteDoApp.length; i++) {
            String a = partes[i], b = pacoteDoApp[i];
            boolean inicial = (a.length() == 1 || b.length() == 1) && a.charAt(0) == b.charAt(0);
            if (!a.equals(b) && !inicial) return false;
        }
        return true;
    }

    private static String classeDoMetodo(String metodo) {
        int ponto = metodo.lastIndexOf('.');
        return ponto < 0 ? metodo : metodo.substring(0, ponto);
    }

    private static LinhaAnalisada simples(String linha, Tipo tipo) {
        List<Trecho> trechos = new ArrayList<>();
        por(trechos, 0, linha.length(), tipo);
        return new LinhaAnalisada(trechos, null, 0);
    }

    private static void por(List<Trecho> trechos, int inicio, int fim, Tipo tipo) {
        if (fim > inicio) trechos.add(new Trecho(inicio, fim, tipo));
    }

    private static String semQuebra(String linha) {
        int fim = linha.length();
        while (fim > 0 && (linha.charAt(fim - 1) == '\n' || linha.charAt(fim - 1) == '\r')) fim--;
        return linha.substring(0, fim);
    }
}
