package com.myapp.adventure.utils

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UnicodeFontCoverageInstrumentedTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private val bundledFonts = listOf(
        "BadScript-Regular.ttf",
        "Caveat-Regular.ttf",
        "EuroScript.ttf",
        "MarckScript-Regular.ttf",
        "RubikDirt-Regular.ttf",
        "SourceSans3-Regular.ttf",
    )

    private val samples = listOf(
        "Latin" to "A",
        "Cyrillic" to "Ж",
        "Punctuation" to "—",
        "Currency" to "₽",
        "Arabic" to "م",
        "Hebrew" to "ש",
        "Emoji" to "😀",
        "CJK" to "漢",
    )

    @Test
    fun bundledFontsHavePlatformFallbackForRepresentativeUnicode() {
        val systemPaint = Paint().apply { typeface = Typeface.DEFAULT }

        for (fontName in bundledFonts) {
            val fontPaint = Paint().apply {
                typeface = Typeface.createFromAsset(context.assets, "fonts/$fontName")
            }
            for ((label, sample) in samples) {
                assertTrue(
                    "$fontName cannot render $label and system fallback has no glyph",
                    fontPaint.hasGlyph(sample) || systemPaint.hasGlyph(sample),
                )
            }
        }
    }

    @Test
    fun unknownFontFallsBackToSystemTypeface() {
        assertSame(
            Typeface.DEFAULT,
            FontManager.getTypeface(context, "missing-font.ttf"),
        )
    }
}
