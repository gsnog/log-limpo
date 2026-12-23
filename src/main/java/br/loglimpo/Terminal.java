package br.loglimpo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Versão para o terminal. Não depende do IntelliJ.
 * Uso: java -jar log-limpo-terminal.jar [--tudo] mvn spring-boot:run
 * Sem comando, lê a entrada padrão: programa | java -jar log-limpo-terminal.jar
 */
public final class Terminal {
    private static final Pattern ANSI = Pattern.compile("\u001B\\[[0-9;?]*[A-Za-z]");
    private static final int LARGURA_CLASSE = 28;
    private static final String FIM = "\u001B[0m";

    private final Analisador analisador = new Analisador();
    private final List<String> recolhidas = new ArrayList<>();
    private final PrintStream saida;
    private final boolean tudo;

    Terminal(PrintStream saida, boolean tudo) {
        this.saida = saida;
        this.tudo = tudo;
    }

    public static void main(String[] args) throws Exception {
        boolean tudo = args.length > 0 && args[0].equals("--tudo");
        List<String> comando = new ArrayList<>(Arrays.asList(args).subList(tudo ? 1 : 0, args.length));
        PrintStream saida = new PrintStream(System.out, true, codificacao("stdout.encoding"));
        Terminal terminal = new Terminal(saida, tudo);

        if (comando.isEmpty()) {
            if (System.console() != null && System.in.available() == 0 && args.length == 0) {
                saida.println("Uso: java -jar log-limpo-terminal.jar [--tudo] <comando>");
                saida.println("Ex.: java -jar log-limpo-terminal.jar mvn spring-boot:run");
            }
            terminal.ler(System.in);
            return;
        }
        // No Windows, mvn e gradlew são scripts .cmd/.bat e precisam do cmd
        if (System.getProperty("os.name").startsWith("Windows")) comando.addAll(0, List.of("cmd", "/c"));

        Process processo;
        try {
            processo = new ProcessBuilder(comando).redirectErrorStream(true)
                    .redirectInput(ProcessBuilder.Redirect.INHERIT).start();
        } catch (IOException e) {
            saida.println("Não consegui rodar o comando: " + e.getMessage());
            System.exit(127);
            return;
        }
        // No Ctrl+C o programa também recebe o sinal: espera ele encerrar, e só força se demorar
        Runtime.getRuntime().addShutdownHook(new Thread(() -> encerrar(processo)));
        terminal.ler(processo.getInputStream());
        System.exit(processo.waitFor());
    }

    private static void encerrar(Process processo) {
        try {
            if (processo.waitFor(10, TimeUnit.SECONDS)) return;
        } catch (InterruptedException ignorada) {
            // segue para encerrar à força
        }
        processo.descendants().forEach(ProcessHandle::destroy);
        processo.destroy();
    }

    private static Charset codificacao(String propriedade) {
        String nome = System.getProperty(propriedade, System.getProperty("native.encoding"));
        return nome == null ? Charset.defaultCharset() : Charset.forName(nome);
    }

    void ler(InputStream entrada) throws IOException {
        BufferedReader leitor = new BufferedReader(new InputStreamReader(entrada, codificacao("native.encoding")));
        while (true) {
            if (!recolhidas.isEmpty() && !chegaMais(leitor)) mostrarResumo();
            String linha = leitor.readLine();
            if (linha == null) break;
            linha(linha);
        }
        mostrarResumo();
    }

    private static boolean chegaMais(BufferedReader leitor) throws IOException {
        for (int i = 0; i < 10; i++) {
            if (leitor.ready()) return true;
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                return false;
            }
        }
        return false;
    }

    void linha(String bruta) {
        String linha = ANSI.matcher(bruta).replaceAll("");
        if (!tudo && Analisador.bibliotecaDoFrame(linha) != null) {
            recolhidas.add(linha);
            return;
        }
        mostrarResumo();
        LinhaAnalisada analisada = analisador.analisar(linha);
        saida.println(analisada == null ? linha : formatar(linha, analisada));
    }

    private void mostrarResumo() {
        if (recolhidas.isEmpty()) return;
        saida.println(cor(Trecho.Tipo.RUIDO) + "    " + Analisador.resumo(recolhidas).strip().replace("…", "...") + FIM);
        recolhidas.clear();
    }

    private String formatar(String linha, LinhaAnalisada a) {
        StringBuilder s = new StringBuilder();
        boolean resumida = !tudo && a.origem() != null && a.origem() != Origem.SQL;
        boolean passouDoLogger = false;
        int fim = 0;
        for (Trecho t : a.trechos()) {
            if (a.origem() != null && t.inicio() == a.posicaoEtiqueta()) etiqueta(s, a.origem());
            String texto = linha.substring(t.inicio(), t.fim());
            fim = t.fim();
            boolean logger = t.tipo() == Trecho.Tipo.LOGGER || t.tipo() == Trecho.Tipo.LOGGER_APP;
            if (resumida) {
                // Fica só: hora, nível, etiqueta, classe e mensagem
                if (t.tipo() == Trecho.Tipo.RUIDO) {
                    if (passouDoLogger) s.append(' ');
                    continue;
                }
                if (logger) {
                    texto = classeCurta(texto);
                    passouDoLogger = true;
                } else if (t.tipo().name().startsWith("NIVEL")) {
                    s.append(' ').append(cor(t.tipo())).append(String.format(" %-5s ", texto)).append(FIM).append(' ');
                    continue;
                }
            }
            s.append(cor(t.tipo())).append(texto).append(FIM);
        }
        return s.append(linha, fim, linha.length()).toString();
    }

    private static String classeCurta(String logger) {
        String nome = logger.contains("[") ? logger : logger.substring(logger.lastIndexOf('.') + 1);
        if (nome.length() > LARGURA_CLASSE) nome = nome.substring(0, LARGURA_CLASSE - 2) + "..";
        return String.format("%-" + LARGURA_CLASSE + "s", nome);
    }

    private static void etiqueta(StringBuilder s, Origem origem) {
        int fundo = switch (origem) {
            case APP -> 26;
            case SPRING, SEGURANCA -> 28;
            case HIBERNATE -> 94;
            case H2, BANCO, MIGRACAO -> 30;
            case SERVIDOR, MENSAGERIA -> 130;
            case SQL -> 97;
            case JAVA, OUTRA -> 240;
        };
        s.append("\u001B[1;38;5;231;48;5;").append(fundo).append('m')
                .append(String.format(" %-5s ", origem.etiqueta)).append(FIM).append(' ');
    }

    /** Usa as cores básicas do terminal, que acompanham o tema claro ou escuro. */
    private static String cor(Trecho.Tipo tipo) {
        return "\u001B[" + switch (tipo) {
            case RUIDO, HORA, LOGGER, NIVEL_DEBUG, TEXTO_DEBUG -> "90";
            case NIVEL_ERRO -> "1;38;5;231;48;5;160";
            case NIVEL_AVISO -> "1;38;5;16;48;5;220";
            case NIVEL_INFO -> "1;32";
            case TEXTO_ERRO -> "31";
            case TEXTO_AVISO -> "33";
            case LOGGER_APP, FRAME_APP -> "1;34";
            case SQL -> "35";
        } + "m";
    }
}
