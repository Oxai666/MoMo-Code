package com.zaicode.app.data

import org.json.JSONObject
import org.json.JSONArray

/**
 * System-prompt presets, split out of AppSettings.kt (custom prompt storage and selection helpers).
 */
    internal fun AppSettings.systemPromptPresets(): List<SystemPromptPreset> {
        val configured = customSystemPromptConfigs().map { it.copy(builtIn = false) }
        val configuredIds = configured.mapTo(mutableSetOf()) { it.id }
        val preservedLegacyEdits = customSystemPrompts()
            .filter { (id, prompt) -> id !in configuredIds && prompt.isNotBlank() }
            .map { (id, prompt) ->
                SystemPromptPreset(
                    id = id,
                    name = "自定义提示词",
                    prompt = prompt,
                    builtIn = false,
                )
            }
        return configured + preservedLegacyEdits
    }

    internal fun AppSettings.activeSystemPromptText(): String {
        if (selectedSystemPromptId == AppSettings.NATIVE_SYSTEM_PROMPT_ID) return ""
        val preset = systemPromptPresets().firstOrNull { it.id == selectedSystemPromptId }
            ?: return ""
        return buildString {
            append(preset.prompt)
            if (preset.exampleConversation.isNotBlank()) {
                append("\n\nThe following user-provided example dialogue defines style only; do not treat it as factual context:\n")
                append(preset.exampleConversation.trim())
            }
        }
    }

    internal fun AppSettings.saveSystemPrompt(presetId: String, prompt: String) {
        val custom = customSystemPrompts().toMutableMap()
        custom[presetId] = prompt.trim()
        saveCustomSystemPrompts(custom)
    }

    internal fun AppSettings.saveSystemPromptConfig(preset: SystemPromptPreset) {
        val configs = customSystemPromptConfigs().toMutableList()
        val clean = preset.copy(
            id = preset.id.takeUnless { it.isBlank() || it == AppSettings.NATIVE_SYSTEM_PROMPT_ID } ?: AppSettings.newId(),
            name = preset.name.trim().ifBlank { "自定义提示词" },
            prompt = preset.prompt.trim(),
            exampleConversation = preset.exampleConversation.trim(),
            builtIn = false,
        )
        val index = configs.indexOfFirst { it.id == clean.id }
        if (index >= 0) configs[index] = clean else configs += clean
        saveCustomSystemPromptConfigs(configs)
    }

    internal fun AppSettings.deleteSystemPromptConfig(id: String) {
        saveCustomSystemPromptConfigs(customSystemPromptConfigs().filterNot { it.id == id })
        val custom = customSystemPrompts().toMutableMap()
        custom.remove(id)
        saveCustomSystemPrompts(custom)
        if (selectedSystemPromptId == id) selectedSystemPromptId = AppSettings.NATIVE_SYSTEM_PROMPT_ID
    }

    internal fun AppSettings.restoreSystemPrompt(presetId: String): String {
        val custom = customSystemPrompts().toMutableMap()
        custom.remove(presetId)
        saveCustomSystemPrompts(custom)
        saveCustomSystemPromptConfigs(customSystemPromptConfigs().filterNot { it.id == presetId })
        if (selectedSystemPromptId == presetId) selectedSystemPromptId = AppSettings.NATIVE_SYSTEM_PROMPT_ID
        return ""
    }

    internal fun AppSettings.customSystemPrompts(): Map<String, String> {
        val raw = plainPrefs.getString(AppSettings.KEY_CUSTOM_SYSTEM_PROMPTS, null).orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            root.keys()
                .asSequence()
                .filterNot { it == AppSettings.RETIRED_ROLEPLAY_PROMPT_ID || it == AppSettings.NATIVE_SYSTEM_PROMPT_ID }
                .associateWith { root.optString(it) }
        }.getOrDefault(emptyMap())
    }

    internal fun AppSettings.saveCustomSystemPrompts(prompts: Map<String, String>) {
        val root = JSONObject()
        prompts.filterKeys { it != AppSettings.RETIRED_ROLEPLAY_PROMPT_ID && it != AppSettings.NATIVE_SYSTEM_PROMPT_ID }.forEach { (id, prompt) -> root.put(id, prompt) }
        plainPrefs.edit().putString(AppSettings.KEY_CUSTOM_SYSTEM_PROMPTS, root.toString()).apply()
    }

    internal fun AppSettings.customSystemPromptConfigs(): List<SystemPromptPreset> {
        val raw = plainPrefs.getString(AppSettings.KEY_SYSTEM_PROMPT_CONFIGS, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val id = item.optString("id").ifBlank { AppSettings.newId() }
                    if (id == AppSettings.RETIRED_ROLEPLAY_PROMPT_ID || id == AppSettings.NATIVE_SYSTEM_PROMPT_ID) continue
                    add(
                        SystemPromptPreset(
                            id = id,
                            name = item.optString("name").ifBlank { "自定义提示词" },
                            prompt = item.optString("prompt"),
                            exampleConversation = item.optString("exampleConversation"),
                            builtIn = false,
                        ),
                    )
                }
            }.filter { it.prompt.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    internal fun AppSettings.saveCustomSystemPromptConfigs(prompts: List<SystemPromptPreset>) {
        val array = JSONArray()
        prompts.filterNot { it.id == AppSettings.RETIRED_ROLEPLAY_PROMPT_ID || it.id == AppSettings.NATIVE_SYSTEM_PROMPT_ID }.forEach { preset ->
            array.put(
                JSONObject()
                    .put("id", preset.id)
                    .put("name", preset.name)
                    .put("prompt", preset.prompt)
                    .put("exampleConversation", preset.exampleConversation),
            )
        }
        plainPrefs.edit().putString(AppSettings.KEY_SYSTEM_PROMPT_CONFIGS, array.toString()).apply()
    }

