package org.irena.xposedmodule.bridge;

import io.github.libxposed.api.XposedModuleInterface;

public class LoadModuleParam {
    public final String processName;
    public LoadModuleParam(XposedModuleInterface.ModuleLoadedParam p){
        processName = p.getProcessName();
    }
}
