package com.zaicode.app.data

import android.net.Uri
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.ZipInputStream

/**
 * Skill package management, split out of AppSettings.kt:
 * installed list (cached by directory signature), import, enable/disable, prompt rendering and file reads.
 */
private object SkillsScanCache {
    @Volatile var entry: Pair<String, Pair<List<SkillPack>, Set<String>>>? = null
}

    internal fun AppSettings.installedSkills(): List<SkillPack> {
        val enabledIds = enabledSkillIds()
        val cached = SkillsScanCache.entry
        if (cached != null && cached.first == skillsDirSignature() && cached.second.second == enabledIds) {
            return cached.second.first
        }
        val scanned = scanInstalledSkills(enabledIds)
        SkillsScanCache.entry = skillsDirSignature() to (scanned to enabledIds)
        return scanned
    }


    private fun AppSettings.skillsDirSignature(): String = runCatching {
        val dir = skillsRoot()
        dir.listFiles().orEmpty().filter { it.isDirectory }
            .joinToString("|") { "${it.name}:${it.lastModified()}" }
    }.getOrDefault("")

    private fun AppSettings.scanInstalledSkills(enabledIds: Set<String>): List<SkillPack> {
        return skillsRoot().listFiles()
            ?.filter { it.isDirectory }
            ?.mapNotNull { dir ->
                val id = dir.name
                val skillFile = findSkillFile(dir) ?: return@mapNotNull null
                val meta = parseSkillMeta(skillFile.readText())
                val name = File(dir, AppSettings.SKILL_NAME_FILE).takeIf { it.exists() }?.readText()?.trim().orEmpty()
                    .ifBlank { meta.first }
                    .ifBlank { id }
                val description = File(dir, AppSettings.SKILL_DESCRIPTION_FILE).takeIf { it.exists() }?.readText()?.trim().orEmpty()
                    .ifBlank { meta.second }
                val fileCount = dir.walkTopDown().count { it.isFile && it.name !in setOf(AppSettings.SKILL_NAME_FILE, AppSettings.SKILL_DESCRIPTION_FILE) }
                SkillPack(id, name, description, enabled = id in enabledIds, fileCount = fileCount)
            }
            ?.sortedBy { it.name.lowercase() }
            .orEmpty()
    }

    internal fun AppSettings.importSkillFile(uri: Uri): Result<SkillPack> = runCatching {
        val sourceName = displayName(uri).ifBlank { "Skill" }
        val bytes = appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("无法读取 Skills 文件")
        if (sourceName.endsWith(".zip", ignoreCase = true) || bytes.isZipBytes()) {
            installSkillZip(sourceName.removeSuffix(".zip").ifBlank { "Skill" }, bytes)
        } else {
            installSkillMarkdown(sourceName, String(bytes, Charsets.UTF_8))
        }
    }

    internal fun AppSettings.importSkillZip(uri: Uri): Result<SkillPack> = importSkillFile(uri)

    internal fun AppSettings.importSkillMarkdown(sourceName: String, skillText: String): Result<SkillPack> = runCatching {
        installSkillMarkdown(sourceName.ifBlank { "SKILL.md" }, skillText)
    }

    internal fun AppSettings.importSkillRepository(repositoryUrl: String): Result<SkillPack> = runCatching {
        val candidates = skillRepositoryCandidates(repositoryUrl.trim())
        require(candidates.isNotEmpty()) { "无法识别仓库链接，请输入 GitHub、Gitee、GitLab 仓库链接、zip 链接或 SKILL.md 原始链接" }
        var lastError: Throwable? = null
        for (candidate in candidates) {
            val result = runCatching {
                val bytes = downloadSkillBytes(candidate.url)
                if (candidate.isZip) {
                    installSkillZip(candidate.sourceName, bytes)
                } else {
                    installSkillMarkdown(candidate.sourceName, String(bytes, Charsets.UTF_8))
                }
            }
            result.onSuccess { return@runCatching it }
            result.onFailure { lastError = it }
        }
        throw lastError ?: IllegalArgumentException("导入仓库失败")
    }

    internal fun AppSettings.importSkillZipBytes(sourceName: String, bytes: ByteArray): Result<SkillPack> = runCatching {
        installSkillZip(sourceName.removeSuffix(".zip").ifBlank { "Skill" }, bytes)
    }

    private fun AppSettings.installSkillMarkdown(sourceName: String, skillText: String): SkillPack {
        val text = skillText.trim()
        require(text.isNotBlank()) { "SKILL.md 内容不能为空" }
        val id = AppSettings.newId()
        val tempDir = File(skillsRoot(), "$id.tmp").also { it.mkdirs() }
        runCatching {
            File(tempDir, "SKILL.md").writeText(text)
            val meta = parseSkillMeta(text)
            val name = meta.first.ifBlank { sourceName.removeSuffix(".md").ifBlank { "Skill" } }
            File(tempDir, AppSettings.SKILL_NAME_FILE).writeText(name)
            File(tempDir, AppSettings.SKILL_DESCRIPTION_FILE).writeText(meta.second)
            val finalDir = File(skillsRoot(), id)
            if (finalDir.exists()) finalDir.deleteRecursively()
            require(tempDir.renameTo(finalDir)) { "保存 Skill 失败" }
            setSkillEnabled(id, true)
            return SkillPack(id, name, meta.second, enabled = true, fileCount = 1)
        }.onFailure {
            tempDir.deleteRecursively()
            throw it
        }
        error("保存 Skill 失败")
    }

    private fun AppSettings.installSkillZip(sourceName: String, bytes: ByteArray): SkillPack {
        val id = AppSettings.newId()
        val tempDir = File(skillsRoot(), "$id.tmp").also { it.mkdirs() }
        var count = 0
        var totalBytes = 0
        var skillFileRelativePath = ""
        runCatching {
            ByteArrayInputStream(bytes).use { input ->
                ZipInputStream(input).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        val safePath = safeZipPath(entry.name)
                        if (!entry.isDirectory && safePath != null) {
                            val bytes = zip.readBytes()
                            totalBytes += bytes.size
                            require(totalBytes <= AppSettings.MAX_SKILL_TOTAL_BYTES) { "Skills 包总大小超过 ${AppSettings.MAX_SKILL_TOTAL_BYTES / 1024 / 1024}MB" }
                            val output = File(tempDir, safePath)
                            output.parentFile?.mkdirs()
                            output.writeBytes(bytes)
                            count++
                            if (safePath.substringAfterLast('/').equals("SKILL.md", ignoreCase = true)) {
                                skillFileRelativePath = safePath
                            }
                        }
                        zip.closeEntry()
                    }
                }
            }
            require(count > 0) { "Skills 压缩包为空" }
            require(skillFileRelativePath.isNotBlank()) { "Skills 压缩包必须包含 SKILL.md" }
        }.onFailure {
            tempDir.deleteRecursively()
            throw it
        }
        val meta = parseSkillMeta(File(tempDir, skillFileRelativePath).readText())
        val name = meta.first.ifBlank { sourceName }
        File(tempDir, AppSettings.SKILL_NAME_FILE).writeText(name)
        File(tempDir, AppSettings.SKILL_DESCRIPTION_FILE).writeText(meta.second)
        val finalDir = File(skillsRoot(), id)
        if (finalDir.exists()) finalDir.deleteRecursively()
        tempDir.renameTo(finalDir)
        setSkillEnabled(id, true)
        return SkillPack(id, name, meta.second, enabled = true, fileCount = count)
    }

    internal fun AppSettings.setSkillEnabled(id: String, enabled: Boolean) {
        val ids = enabledSkillIds().toMutableSet()
        if (enabled) ids += id else ids -= id
        plainPrefs.edit().putStringSet(AppSettings.KEY_ENABLED_SKILLS, ids).apply()
    }

    internal fun AppSettings.deleteSkill(id: String) {
        File(skillsRoot(), id).takeIf { it.parentFile == skillsRoot() }?.deleteRecursively()
        setSkillEnabled(id, false)
    }

    internal fun AppSettings.updateSkillMeta(id: String, name: String? = null, description: String? = null) {
        val dir = skillDir(id)
        name?.trim()?.takeIf { it.isNotBlank() }?.let { File(dir, AppSettings.SKILL_NAME_FILE).writeText(it) }
        description?.trim()?.takeIf { it.isNotBlank() }?.let { File(dir, AppSettings.SKILL_DESCRIPTION_FILE).writeText(it) }
    }

    internal fun AppSettings.activeSkillsPrompt(forcedSkillIds: Collection<String> = emptyList()): String {
        val forcedIds = forcedSkillIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val installed = installedSkills()
        val skills = (installed.filter { it.enabled } + installed.filter { it.id in forcedIds })
            .distinctBy { it.id }
        if (skills.isEmpty()) return "enabled_skills=[]"
        return buildString {
            appendLine("enabled_skills=[")
            skills.forEach { skill ->
                appendLine("""  {"id":"${skill.id}","name":"${escapeSkillJson(skill.name)}","description":"${escapeSkillJson(skill.description)}","file_count":${skill.fileCount}},""")
            }
            appendLine("]")
            if (forcedIds.isNotEmpty()) {
                appendLine("forced_skill_ids=[${forcedIds.joinToString(",") { "\"${escapeSkillJson(it)}\"" }}]")
                appendLine("The user explicitly selected forced_skill_ids for this request. You must inspect each forced Skill with list_skill_files/read_skill_file, starting from SKILL.md, and apply relevant instructions unless impossible. If a forced Skill cannot be applied, briefly explain why.")
            } else {
                appendLine("Use Skills as optional capability references only. First judge relevance from name/description. If a Skill seems useful, call list_skill_files/read_skill_file to inspect SKILL.md and required files. Do not load every Skill blindly. Some Skills may assume desktop/cloud tools unavailable on Android/Termux; adapt them to Zai Code's Android environment and current tool limits.")
            }
        }
    }
    internal fun AppSettings.listSkillFiles(id: String): Result<String> = runCatching {
        val root = skillDir(id)
        root.walkTopDown()
            .filter { it.isFile && it.name !in setOf(AppSettings.SKILL_NAME_FILE, AppSettings.SKILL_DESCRIPTION_FILE) }
            .map { it.relativeTo(root).invariantSeparatorsPath }
            .sorted()
            .joinToString("\n")
            .ifBlank { "EMPTY_SKILL" }
    }

    internal fun AppSettings.readSkillFile(id: String, path: String): Result<String> = runCatching {
        val root = skillDir(id)
        val target = File(root, path.trim().trimStart('/', '\\')).canonicalFile
        require(target.path.startsWith(root.canonicalPath)) { "Skill 文件路径越界" }
        require(target.isFile) { "Skill 文件不存在: $path" }
        require(target.length() <= AppSettings.MAX_SKILL_READ_BYTES) { "Skill 文件超过 ${AppSettings.MAX_SKILL_READ_BYTES / 1024}KB，请读取更小的文件" }
        target.readText()
    }
