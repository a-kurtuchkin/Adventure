package com.myapp.adventure.utils

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.myapp.adventure.MainActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@SdkSuppress(maxSdkVersion = 32)
class LocaleControllerInstrumentedTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @After
    fun resetLocale() {
        if (InstrumentationRegistry.getArguments().getString("leaveLocale") != "true") {
            instrumentation.runOnMainSync {
                LocaleController.setSystem()
            }
            await { LocaleController.isSystem() }
        }
    }

    @Test
    fun appCompatLocaleOverrideRoundTrips() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity {
                LocaleController.setLanguage("ru")
            }
        }
        assertTrue(await { LocaleController.currentOverrideTag() == "ru" })
        assertEquals("ru", LocaleController.currentOverrideTag())

        instrumentation.runOnMainSync {
            LocaleController.setSystem()
        }
        assertTrue(await { LocaleController.isSystem() })
    }

    private fun await(condition: () -> Boolean): Boolean {
        repeat(40) {
            if (condition()) return true
            Thread.sleep(50)
        }
        return condition()
    }
}
