package br.loglimpo;

import com.intellij.execution.ConsoleFolding;
import com.intellij.openapi.project.Project;

import java.util.List;

/** Recolhe, na pilha de erro, as linhas que são de bibliotecas. Clicar no resumo mostra tudo de novo. */
public final class DobraDeBibliotecas extends ConsoleFolding {
    @Override
    public boolean shouldFoldLine(Project project, String linha) {
        return Ligado.sim() && Analisador.bibliotecaDoFrame(linha) != null;
    }

    @Override
    public String getPlaceholderText(Project project, List<String> linhas) {
        return Analisador.resumo(linhas);
    }
}
