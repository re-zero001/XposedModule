@file:Suppress("unused", "UNCHECKED_CAST", "NOTHING_TO_INLINE")

package org.irena.xposedmodule.utils

import io.github.kyuubiran.ezxhelper.core.util.ClassUtil
import io.github.kyuubiran.ezxhelper.xposed.api.XposedApi
import org.irena.xposedmodule.logE
import org.irena.xposedmodule.utils.ReflectCache.getOrCacheFieldEntry
import org.irena.xposedmodule.utils.ReflectCache.getOrCacheMethodEntry
import org.irena.xposedmodule.utils.ReflectCache.invokeResolved
import java.lang.reflect.Constructor
import java.lang.reflect.Member
import java.lang.reflect.Method
import kotlin.collections.forEach
import kotlin.collections.joinToString
import kotlin.getOrElse
import kotlin.jvm.javaClass
import kotlin.let
import kotlin.onFailure
import kotlin.runCatching

// region Method

fun Any.call(methodName: String, vararg params: Any?): Any? {
    val clazz = this.javaClass
    val entry = getOrCacheMethodEntry(clazz, false, methodName, params)
    entry.failure?.let {
        logE("Reflect call resolve failed: $methodName", it)
        return null
    }
    return entry.invokeResolved(this, params, methodName)
}

inline fun <T> Any.callAs(methodName: String, vararg params: Any?): T? {
    val clazz = this.javaClass
    val entry = getOrCacheMethodEntry(clazz, false, methodName, params)
    entry.failure?.let {
        logE("Reflect call resolve failed: $methodName", it)
        return null
    }
    return entry.invokeResolved(this, params, methodName) as? T
}

fun Class<*>.callS(methodName: String, vararg params: Any?): Any? {
    val entry = getOrCacheMethodEntry(this, true, methodName, params)
    entry.failure?.let {
        logE("Reflect static call resolve failed: $methodName", it)
        return null
    }
    return entry.invokeResolved(null, params, methodName)
}

inline fun <T> Class<*>.callSAs(methodName: String, vararg params: Any?): T? {
    val entry = getOrCacheMethodEntry(this, true, methodName, params)
    entry.failure?.let {
        logE("Reflect static call resolve failed: $methodName", it)
        return null
    }
    return entry.invokeResolved(null, params, methodName) as? T
}

inline fun Member.callOrigin(receiver: Any?, vararg args: Any?) =
    XposedApi.invokeOrigin(this as Method, receiver, *args)

inline fun <T:Any> Constructor<T>.callOrigin(receiver: T, vararg args: Any?) =
    XposedApi.invokeOrigin(this, receiver, *args)

// endregion

// region Field

fun Any?.getObj(name: String): Any? {
    if (this == null) return null
    val clazz = this.javaClass
    val entry = getOrCacheFieldEntry(clazz, name, false)
    entry.failure?.let {
        logE("Reflect getObj resolve failed: $name", it)
        return null
    }
    val field = entry.field ?: return null
    return runCatching { field.get(this) }
        .getOrElse {
            logE("Reflect getObj failed: $name", it)
            null
        }
}

fun Any?.setObj(name: String, value: Any?) {
    if (this == null) return
    val clazz = this.javaClass
    val entry = getOrCacheFieldEntry(clazz, name, false)
    entry.failure?.let {
        logE("Reflect setObj resolve failed: $name", it)
        return
    }
    val field = entry.field ?: return
    runCatching { field.set(this, value) }
        .onFailure { logE("Reflect setObj failed: $name", it) }
}

inline fun <T> Any?.getObjAs(name: String): T? = getObj(name) as? T

fun Class<*>.getObjS(name: String): Any? {
    val entry = getOrCacheFieldEntry(this, name, true)
    entry.failure?.let {
        logE("Reflect getObjS resolve failed: $name", it)
        return null
    }
    val field = entry.field ?: return null
    return runCatching { field.get(null) }
        .getOrElse {
            logE("Reflect getObjS failed: $name", it)
            null
        }
}

fun Class<*>.setObjS(name: String, value: Any?) {
    val entry = getOrCacheFieldEntry(this, name, true)
    entry.failure?.let {
        logE("Reflect setObjS resolve failed: $name", it)
        return
    }
    val field = entry.field ?: return
    runCatching { field.set(null, value) }
        .onFailure { logE("Reflect setObjS failed: $name", it) }
}

inline fun <T> Class<*>.getObjSAs(name: String): T? = getObjS(name) as? T

// endregion

// region Constructor

inline fun Class<*>.newInst(vararg args: Any?) = ClassUtil.newInstanceBestMatch(this, *args)

inline fun Class<*>.newInstArray(args: Array<Any?>): Any =
    ClassUtil.newInstanceBestMatch(this, *args)

inline fun <T> Class<*>.newInstAs(vararg args: Any?): T? = newInst(*args) as? T

// endregion

inline fun ClassLoader.findClass(name: String): Class<*> = ClassUtil.loadClass(name,this)

inline fun ClassLoader.findClassN(name: String): Class<*>? = try {
    findClass(name)
} catch (_: ClassNotFoundException) {
    null
}

fun ClassLoader.findClassOfN(vararg names: String): Class<*>? {
    for (name in names) {
        findClassN(name)?.let { return it }
    }
    return null
}

inline fun ClassLoader.findClassOf(vararg names: String): Class<*> {
    for (name in names) {
        findClassN(name)?.let { return it }
    }
    error("none of class found: ${names.joinToString(",")}")
}

inline fun Method.deoptimize() {
    XposedApi.deoptimize(this)
}

fun Class<*>.deoptimize(name: String) {
    declaredMethods.forEach {
        if (it.name == name) it.deoptimize()
    }
}
