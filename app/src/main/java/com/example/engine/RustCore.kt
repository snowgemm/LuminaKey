package com.example.engine

/**
 * JNI declarations are kept in a public object so the exported JNI symbol names stay stable.
 * Never call these methods until RustCore has loaded and version-checked the native library.
 */
object RustNativeBridge {
    external fun nativeAbiVersion(): Int
    external fun nativeNormalizeEuropeanKey(value: String): String?
}

/**
 * Optional native processing for long dictionary keys during the one-time lexicon-index build.
 *
 * Missing libraries, ABI mismatches and JNI failures return null so the caller can use its
 * existing Kotlin implementation. Short strings stay in Kotlin to avoid JNI overhead.
 */
internal object RustCore {
    internal const val API_VERSION = 1
    internal const val MIN_NATIVE_INPUT_LENGTH = 32

    private val nativeApiVersion: Int? by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        try {
            System.loadLibrary("luminakey_rust")
            RustNativeBridge.nativeAbiVersion()
        } catch (_: LinkageError) {
            null
        } catch (_: SecurityException) {
            null
        } catch (_: RuntimeException) {
            null
        }
    }

    internal fun isCompatibleApi(version: Int?): Boolean = version == API_VERSION

    internal fun isNativeAvailable(): Boolean = isCompatibleApi(nativeApiVersion)

    internal fun normalizeEuropeanKey(input: String): String? {
        if (input.length < MIN_NATIVE_INPUT_LENGTH || !isWellFormedUtf16(input)) return null
        if (!isNativeAvailable()) return null

        return try {
            RustNativeBridge.nativeNormalizeEuropeanKey(input)
        } catch (_: LinkageError) {
            null
        } catch (_: RuntimeException) {
            null
        }
    }

    /** Java strings can contain lone surrogates; keep those on the UTF-16 Kotlin path. */
    internal fun isWellFormedUtf16(value: String): Boolean {
        var index = 0
        while (index < value.length) {
            val character = value[index]
            when {
                Character.isHighSurrogate(character) -> {
                    if (index + 1 >= value.length || !Character.isLowSurrogate(value[index + 1])) {
                        return false
                    }
                    index += 2
                }
                Character.isLowSurrogate(character) -> return false
                else -> index++
            }
        }
        return true
    }
}
