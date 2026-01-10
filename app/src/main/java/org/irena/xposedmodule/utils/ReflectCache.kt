package org.irena.xposedmodule.utils

import io.github.kyuubiran.ezxhelper.core.util.ClassUtil
import org.irena.xposedmodule.logE
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.ArrayDeque
import java.util.concurrent.ConcurrentHashMap

object ReflectCache {
    private val methodCache = ConcurrentHashMap<MethodKey, MethodCacheEntry>()
    private val fieldCache = ConcurrentHashMap<FieldKey, FieldCacheEntry>()

    private class NullArgumentMarker private constructor()
    private val NULL_ARGUMENT_CLASS: Class<*> = NullArgumentMarker::class.java

    data class MethodKey(
        val owner: Class<*>,
        val name: String,
        val isStatic: Boolean,
        val paramTypes: List<Class<*>>
    )

    data class MethodCacheEntry(
        val method: Method?,
        val isStatic: Boolean,
        val failure: Throwable?
    )

    data class FieldKey(
        val owner: Class<*>,
        val name: String,
        val isStatic: Boolean
    )

    data class FieldCacheEntry(
        val field: Field?,
        val failure: Throwable?
    )

    private fun Class<*>.normalizeForComparison(): Class<*> =
        if (this === NULL_ARGUMENT_CLASS) this else ClassUtil.toPrimitiveType(this)

    private fun Array<out Any?>.runtimeParamTypes(): List<Class<*>> =
        this.map { it?.javaClass ?: NULL_ARGUMENT_CLASS }

    private fun Method.toKey(owner: Class<*>, isStatic: Boolean): MethodKey =
        MethodKey(owner, this.name, isStatic, this.parameterTypes.toList())

    private fun buildMethodEntry(
        clazz: Class<*>,
        isStatic: Boolean,
        methodName: String,
        runtimeTypes: List<Class<*>>
    ): MethodCacheEntry {
        return runCatching {
            val method = resolveMethod(clazz, isStatic, methodName, runtimeTypes).apply { isAccessible = true }
            MethodCacheEntry(method, isStatic, null)
        }.getOrElse {
            MethodCacheEntry(null, isStatic, it)
        }
    }

    fun getOrCacheMethodEntry(
        clazz: Class<*>,
        isStatic: Boolean,
        methodName: String,
        params: Array<out Any?>
    ): MethodCacheEntry {
        val runtimeTypes = params.runtimeParamTypes()
        val runtimeKey = MethodKey(clazz, methodName, isStatic, runtimeTypes)
        val entry = methodCache.computeIfAbsent(runtimeKey) {
            buildMethodEntry(clazz, isStatic, methodName, runtimeTypes)
        }
        val signatureKey = entry.method?.toKey(clazz, isStatic)
        if (signatureKey != null && signatureKey != runtimeKey) {
            methodCache.putIfAbsent(signatureKey, entry)
        }
        return entry
    }

    fun MethodCacheEntry.invokeResolved(
        receiver: Any?,
        params: Array<out Any?>,
        methodName: String
    ): Any? {
        val targetMethod = method ?: return null
        return try {
            if (isStatic) {
                targetMethod.invoke(null, *params)
            } else {
                val boundReceiver = receiver ?: return null
                targetMethod.invoke(boundReceiver, *params)
            }
        } catch (t: Throwable) {
            logE("Reflect invoke failed: $methodName", t)
            null
        }
    }

    private fun resolveMethod(
        clazz: Class<*>,
        isStatic: Boolean,
        methodName: String,
        runtimeParamTypes: List<Class<*>>
    ): Method {
        if (runtimeParamTypes.none { it === NULL_ARGUMENT_CLASS }) {
            val runtimeArray = runtimeParamTypes.toTypedArray()
            val normalizedArray = runtimeParamTypes.map { it.normalizeForComparison() }.toTypedArray()
            var current: Class<*>? = clazz
            while (current != null) {
                try {
                    val method = current.getDeclaredMethod(methodName, *runtimeArray)
                    if (Modifier.isStatic(method.modifiers) == isStatic) {
                        return method
                    }
                } catch (_: NoSuchMethodException) {
                    if (!runtimeArray.contentEquals(normalizedArray)) {
                        try {
                            val method = current.getDeclaredMethod(methodName, *normalizedArray)
                            if (Modifier.isStatic(method.modifiers) == isStatic) {
                                return method
                            }
                        } catch (_: NoSuchMethodException) {
                        }
                    }
                }
                current = current.superclass
            }
        }
        val queue = ArrayDeque<Pair<Class<*>, Int>>()
        val visited = mutableSetOf<Class<*>>()
        queue.add(clazz to 0)

        var bestMethod: Method? = null
        var bestScore = Int.MIN_VALUE

        while (queue.isNotEmpty()) {
            val (current, depth) = queue.removeFirst()
            if (!visited.add(current)) continue

            for (method in current.declaredMethods) {
                if (method.name != methodName) continue
                if (Modifier.isStatic(method.modifiers) != isStatic) continue
                val matchScore = scoreMethod(method, runtimeParamTypes)
                if (matchScore < 0) continue
                val combinedScore = (matchScore shl 8) - depth
                if (combinedScore > bestScore) {
                    bestScore = combinedScore
                    bestMethod = method
                }
            }

            current.superclass?.let { queue.add(it to depth + 1) }
        }

        return bestMethod ?: throw NoSuchMethodException(
            "Unable to resolve method ${clazz.name}#$methodName${
                runtimeParamTypes.joinToString(prefix = "(", postfix = ")") { type ->
                    if (type === NULL_ARGUMENT_CLASS) "null" else type.name
                }
            }"
        )
    }

    private fun scoreMethod(method: Method, runtimeParamTypes: List<Class<*>>): Int {
        val parameterTypes = method.parameterTypes
        if (parameterTypes.size != runtimeParamTypes.size) return -1
        var score = 0
        for (i in parameterTypes.indices) {
            val expected = parameterTypes[i]
            val actual = runtimeParamTypes[i]
            if (actual === NULL_ARGUMENT_CLASS) {
                if (expected.isPrimitive) return -1
                score += 1
                continue
            }
            val expectedNormalized = expected.normalizeForComparison()
            val actualNormalized = actual.normalizeForComparison()
            score += when {
                expectedNormalized == actualNormalized -> 4
                expectedNormalized.isAssignableFrom(actualNormalized) -> 2
                else -> return -1
            }
        }
        if (Modifier.isPublic(method.modifiers)) {
            score += 1
        }
        return score
    }

    private fun buildFieldEntry(
        clazz: Class<*>,
        name: String,
        isStatic: Boolean
    ): FieldCacheEntry {
        return runCatching {
            val field = resolveField(clazz, name, isStatic).apply { isAccessible = true }
            FieldCacheEntry(field, null)
        }.getOrElse {
            FieldCacheEntry(null, it)
        }
    }

    fun getOrCacheFieldEntry(
        clazz: Class<*>,
        name: String,
        isStatic: Boolean
    ): FieldCacheEntry {
        val key = FieldKey(clazz, name, isStatic)
        return fieldCache.computeIfAbsent(key) {
            buildFieldEntry(clazz, name, isStatic)
        }
    }

    private fun resolveField(clazz: Class<*>, name: String, isStatic: Boolean): Field {
        val queue = ArrayDeque<Class<*>>()
        val visited = mutableSetOf<Class<*>>()
        queue.add(clazz)

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (!visited.add(current)) continue
            try {
                val field = current.getDeclaredField(name)
                if (Modifier.isStatic(field.modifiers) == isStatic) {
                    return field
                }
            } catch (_: NoSuchFieldException) {
                // Continue searching through hierarchy.
            }
            current.superclass?.let { queue.add(it) }
            current.interfaces.forEach { queue.add(it) }
        }

        throw NoSuchFieldException("${clazz.name}#$name")
    }

}
