package com.example

import com.example.engine.RustCore
import com.example.engine.RustNativeBridge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class RustNativeBridgeInstrumentedTest {

    @Test
    fun packagedNativeLibraryLoadsAndReportsSupportedApi() {
        assertTrue("Rust JNI library must be packaged for this ABI", RustCore.isNativeAvailable())
        assertEquals(RustCore.API_VERSION, RustNativeBridge.nativeAbiVersion())
    }

    @Test
    fun nativeNormalizationPreservesTheKotlinContract() {
        val input = "français mañana pingüino corazón; straße für große œuf æther"
        assertEquals(
            "francais manana pinguino corazon; strasse fur grosse oeuf aether",
            RustCore.normalizeEuropeanKey(input)
        )
    }
}
