package com.claudecode.android.interaction.action

import com.claudecode.android.interaction.model.*
import com.claudecode.android.interaction.policy.DeviceActionPolicy
import com.claudecode.android.interaction.policy.DevicePolicyDecision
import com.claudecode.android.interaction.policy.TextInputPolicy

internal object TextActionVerifier {
    fun verify(selection: ManualActionSelection, before: ScreenSnapshot, after: ScreenSnapshot, fullAccess: Boolean = false): DeviceActionStatus {
        if (after.activePackage != selection.expectedPackage) return DeviceActionStatus.PACKAGE_CHANGED
        if (before.display != after.display) return DeviceActionStatus.STALE
        val expected = before.nodes.singleOrNull { it.handle == selection.elementHandle } ?: return DeviceActionStatus.STALE
        val text = selection.inputText?.takeIf { TextInputPolicy.isValidText(it, fullAccess) } ?: return DeviceActionStatus.BLOCKED
        val candidates = after.nodes.filter {
            it.windowId == expected.windowId && it.packageName == selection.expectedPackage &&
                it.className == expected.className &&
                if (expected.resourceId != null) it.resourceId == expected.resourceId else it.bounds == expected.bounds
        }
        if (candidates.isEmpty()) return DeviceActionStatus.STALE
        val actual = candidates.singleOrNull() ?: return DeviceActionStatus.AMBIGUOUS
        if (DeviceActionPolicy.evaluate(selection.expectedPackage, actual, ManualDeviceAction.SET_TEXT, fullAccess = fullAccess) !is DevicePolicyDecision.Allowed)
            return DeviceActionStatus.BLOCKED
        return if (actual.textFingerprint == TextInputPolicy.fingerprint(text)) DeviceActionStatus.SUCCEEDED
            else DeviceActionStatus.TEXT_MISMATCH
    }
}
