package com.myapp.adventure.localization

import android.app.Activity
import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProcessTextHelperTest {

    @Test
    fun intentCarriesEditableText() {
        val intent = ProcessTextHelper.buildIntent("Hello")

        assertEquals(Intent.ACTION_PROCESS_TEXT, intent.action)
        assertEquals("text/plain", intent.type)
        assertEquals("Hello", intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT))
        assertEquals(false, intent.getBooleanExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true))
    }

    @Test
    fun resultExtractionHandlesCancelAndBlank() {
        assertNull(ProcessTextHelper.extractResult(Activity.RESULT_CANCELED, null))
        assertNull(
            ProcessTextHelper.extractResult(
                Activity.RESULT_OK,
                Intent().putExtra(Intent.EXTRA_PROCESS_TEXT, " "),
            ),
        )
        assertEquals(
            "Bonjour",
            ProcessTextHelper.extractResult(
                Activity.RESULT_OK,
                Intent().putExtra(Intent.EXTRA_PROCESS_TEXT, "Bonjour"),
            ),
        )
    }
}
