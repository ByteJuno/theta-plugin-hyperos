package io.github.bytejuno.theta.plugin.hyperos

import io.github.bytejuno.theta.plugin.hyperos.HyperOsHook.Feature
import org.junit.Assert.*
import org.junit.Test

class SuiteTest {
    @Test fun dispatchOnlyDeclaredScopes() {
        for (target in listOf("system", "android", "system_server")) assertEquals(Feature.POWER, Feature.forTarget(target))
        assertEquals(Feature.SEARCH, Feature.forTarget("com.miui.voiceassist"))
        assertNull(Feature.forTarget("com.android.systemui"))
        assertNull(Feature.forTarget("com.miui.voiceassist.fake"))
    }

    @Test fun independentSwitchesAndReadback() {
        assertNotEquals(Feature.SEARCH.readCommand(), Feature.POWER.readCommand())
        for (feature in Feature.values()) {
            for (on in listOf(true, false)) {
                val value = if (on) 1 else 0
                assertEquals(feature.readCommand().replace(" get ", " put ") + " $value && " +
                    feature.readCommand(), feature.updateCommand(on))
            }
        }
    }

    @Test fun requireExactReadback() {
        assertTrue(switchValue("1\n"))
        assertFalse(switchValue("null"))
        assertFalse(switchValue("0"))
        for (raw in listOf("error", "", "1\n0", "true")) assertTrue(runCatching { switchValue(raw) }.isFailure)
    }

    @Test fun settingsMetadataSwitchesDynamicallyByLocale() {
        val prev = java.util.Locale.getDefault()
        val page = HyperOsSettings(ctx = null)
        try {
            java.util.Locale.setDefault(java.util.Locale.SIMPLIFIED_CHINESE)
            assertEquals("HyperOS 深度集成套件", page.title)
            assertEquals("电源键唤醒 Theta、长按导航条使用 Google 一圈即搜", page.summary)

            java.util.Locale.setDefault(java.util.Locale.ENGLISH)
            assertEquals("HyperOS Deep Integration Suite", page.title)
            assertEquals("Power-button wake for Theta and Google Circle to Search on nav long-press", page.summary)
        } finally {
            java.util.Locale.setDefault(prev)
        }
    }
}
