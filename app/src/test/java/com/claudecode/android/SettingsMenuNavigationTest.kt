package com.claudecode.android

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsMenuNavigationTest {
    @Test
    fun standardMenuRowKeepsTrailingLambdaBoundToOnClick() {
        val source = File("src/main/java/com/claudecode/android/UiCommon.kt")
            .readText()
            .replace("\r\n", "\n")
        val signatureStart = source.indexOf("internal fun KimiMenuRow(\n    icon: ImageVector")
        assertTrue("Vector KimiMenuRow signature is missing", signatureStart >= 0)
        val signatureEnd = source.indexOf("\n) {", signatureStart)
        assertTrue("Vector KimiMenuRow signature is incomplete", signatureEnd > signatureStart)
        val signature = source.substring(signatureStart, signatureEnd)

        assertTrue(signature.trimEnd().endsWith("onClick: () -> Unit = {},"))
        assertFalse(signature.contains("onLongClick"))
        assertTrue(source.contains("internal fun KimiMenuRowWithLongClick("))
    }
}
