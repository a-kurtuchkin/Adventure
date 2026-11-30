package com.myapp.adventure.localization

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.myapp.adventure.utils.FakeSafProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class XliffSafImportTest {

    @Test
    fun readsXliffAndReturnsNullForMissingContent() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val provider = Robolectric.buildContentProvider(FakeSafProvider::class.java)
            .create(FakeSafProvider.AUTHORITY)
            .get()
        val uri = provider.createFile("import.xliff")
        context.contentResolver.openOutputStream(uri, "wt")?.use {
            it.write("<xliff/>".toByteArray())
        }

        assertEquals("<xliff/>", XliffSafImport.read(context, uri))
        assertNull(XliffSafImport.read(context, provider.treeUri))
    }
}
