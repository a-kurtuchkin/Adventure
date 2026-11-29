package com.myapp.adventure.utils

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.myapp.adventure.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Opt-in probe: run after [LocaleControllerInstrumentedTest] with
 * `-e leaveLocale true`, then `force-stop`, then run this with
 * `-e localePersistenceProbe true`. Skipped in the normal suite.
 */
@RunWith(AndroidJUnit4::class)
@SdkSuppress(maxSdkVersion = 32)
class LocalePersistenceInstrumentedTest {

    @Test
    fun persistedLocaleSurvivesProcessRestart() {
        val args = InstrumentationRegistry.getArguments()
        assumeTrue(args.getString("localePersistenceProbe") == "true")

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertEquals("ru", LocaleController.currentOverrideTag())
            scenario.onActivity {
                assertEquals("ru", it.resources.configuration.locales[0].language)
                LocaleController.setSystem()
            }
        }
    }
}
