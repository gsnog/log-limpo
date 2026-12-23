package br.loglimpo;

import com.intellij.execution.filters.Filter;
import com.intellij.openapi.project.DumbAware;

import java.util.ArrayList;
import java.util.List;

/** Aplica cores e etiquetas em cada linha que o console imprime. */
final class FiltroDeLog implements Filter, DumbAware {
    private final Analisador analisador = new Analisador();

    @Override
    public Result applyFilter(String linha, int tamanhoTotal) {
        if (!Ligado.sim()) return null;
        LinhaAnalisada analisada = analisador.analisar(linha);
        if (analisada == null) return null;

        int inicio = tamanhoTotal - linha.length();
        List<ResultItem> itens = new ArrayList<>();
        for (Trecho t : analisada.trechos()) {
            itens.add(new ResultItem(inicio + t.inicio(), inicio + t.fim(), null, Cores.de(t.tipo())));
        }
        if (analisada.origem() != null) {
            itens.add(new Etiqueta(inicio + analisada.posicaoEtiqueta(), analisada.origem()));
        }
        Result resultado = new Result(itens);
        // Deixa os outros filtros trabalharem (links para as classes na pilha de erro, URLs...)
        resultado.setNextAction(NextAction.CONTINUE_FILTERING);
        return resultado;
    }
}
