package br.loglimpo;

import com.intellij.execution.filters.ConsoleFilterProvider;
import com.intellij.execution.filters.Filter;
import com.intellij.openapi.project.Project;

public final class ProvedorDeFiltro implements ConsoleFilterProvider {
    @Override
    public Filter[] getDefaultFilters(Project project) {
        return new Filter[]{new FiltroDeLog()};
    }
}
