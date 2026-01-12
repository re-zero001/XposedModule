package org.irena.xposedmodule

import io.github.kyuubiran.ezxhelper.xposed.EzXposed
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageLoadedParam
import org.irena.xposedmodule.bridge.LoadPackageParam

class MainHook(base: XposedInterface, param: ModuleLoadedParam) : XposedModule(base, param) {

    private var process: String? = null

    init {
        EzXposed.initXposedModule(base)
        EzXposed.initModuleResources()
        process = param.processName
    }

    override fun onPackageLoaded(param: PackageLoadedParam) {
        EzXposed.initOnPackageLoaded(param)
        val handler = when (param.packageName) {
            in listOf(
                "com.target.app"
            ) -> TargetHandler()
            else -> return
        }
        handler.hook(LoadPackageParam(param))
    }
}
