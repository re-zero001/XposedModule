package org.irena.xposedmodule

import org.irena.xposedmodule.bridge.LoadPackageParam
import org.irena.xposedmodule.utils.findClass
import org.irena.xposedmodule.utils.findClassN

abstract class IHook {
    lateinit var classLoader: ClassLoader
    lateinit var loadPackageParam: LoadPackageParam
        private set

    open fun hook(param: LoadPackageParam, loader: ClassLoader = param.classLoader) {
        loadPackageParam = param
        classLoader = loader
        try {
            onHook()
        } catch (t: Throwable) {
            logE("hook failed: ${this.javaClass.simpleName}", t)
        }
    }

    fun subHook(hook: IHook) {
        hook.hook(loadPackageParam, classLoader)
    }

    protected fun findClass(name: String): Class<*> = classLoader.findClass(name)

    protected fun findClassOrNull(name: String): Class<*>? = classLoader.findClassN(name)

    protected abstract fun onHook()
}
