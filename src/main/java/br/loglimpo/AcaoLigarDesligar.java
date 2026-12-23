package br.loglimpo;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.ToggleAction;
import com.intellij.openapi.project.DumbAware;

public final class AcaoLigarDesligar extends ToggleAction implements DumbAware {
    @Override
    public boolean isSelected(AnActionEvent e) {
        return Ligado.sim();
    }

    @Override
    public void setSelected(AnActionEvent e, boolean ligado) {
        Ligado.mudar(ligado);
    }

    @Override
    public ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }
}
