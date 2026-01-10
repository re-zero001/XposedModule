package org.irena.xposedmodule

import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.IXposedHookZygoteInit
import de.robv.android.xposed.callbacks.XC_LoadPackage
import io.github.kyuubiran.ezxhelper.xposed.EzXposed
import org.irena.xposedmodule.bridge.LoadPackageParam

class MainHook : IXposedHookLoadPackage, IXposedHookZygoteInit {

    override fun initZygote(startupParam: IXposedHookZygoteInit.StartupParam) {
        EzXposed.initZygote(startupParam)
    }

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        EzXposed.initHandleLoadPackage(lpparam)
        val handler = when (lpparam.packageName) {
            in listOf(
                "com.target.app"
            ) -> TargetHandler()
            else -> return
        }
        handler.hook(LoadPackageParam(lpparam))
    }
}
