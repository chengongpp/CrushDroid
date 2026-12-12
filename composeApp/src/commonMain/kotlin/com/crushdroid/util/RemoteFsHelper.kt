package com.crushdroid.util

data class RemoteDirListing(
    val currentPath: String,
    val directories: List<String>,
)

/**
 * Pure-POSIX shell helpers for browsing directories and creating folders on a remote
 * Crush 1.0.0 server via POST /v1/workspaces/{id}/agent/sessions/{sid}/shell.
 *
 * Crush runs all shell commands inside mvdan.cc/sh/v3 across Linux, macOS, and Windows,
 * so pure shell globbing + built-ins work identically on every host OS without relying
 * on GNU/BSD `ls` flag differences or `cmd.exe`.
 */
object RemoteFsHelper {
    // Non-existent sentinel session ID: Crush's shell.PersistOutput silently skips
    // writing to the messages table when the session_id FK does not exist.
    const val EPHEMERAL_SHELL_SESSION_ID = "00000000-0000-0000-0000-000000000000"

    private const val PWD_PREFIX = "__CRUSH_PWD__"
    private const val DIR_PREFIX = "__CRUSH_DIR__"

    /** POSIX single-quote escaping: completely prevents variable/command expansion. */
    fun shQuote(value: String): String = "'${value.replace("'", "'\\''")}'"

    /** Normalize Windows drive paths to forward slashes as recommended by Crush shell. */
    fun normalizeForShell(path: String): String = path.trim().replace('\\', '/')

    fun buildListDirsCommand(targetPath: String?): String {
        val clean = targetPath?.let(::normalizeForShell).orEmpty()
        val cdPart = when {
            clean.isEmpty() || clean == "~" -> "cd \"\$HOME\" 2>/dev/null || true"
            clean.startsWith("~/") -> "cd \"\$HOME\"/${shQuote(clean.removePrefix("~/"))}"
            else -> "cd ${shQuote(clean)}"
        }
        return "$cdPart && printf '${PWD_PREFIX}%s\\n' \"\$(pwd)\" && for d in */ .*/; do " +
            "case \"\$d\" in './'|'../'|'*/'|'.*/') continue ;; esac; " +
            "[ -d \"\$d\" ] && printf '${DIR_PREFIX}%s\\n' \"\${d%/}\"; " +
            "done; true"
    }

    fun buildMkdirCommand(parentPath: String, folderName: String): String {
        val parent = normalizeForShell(parentPath)
        val name = folderName.trim().replace('\\', '/').trim('/')
        val cdPart = when {
            parent.isEmpty() || parent == "~" -> "cd \"\$HOME\" 2>/dev/null || true"
            parent.startsWith("~/") -> "cd \"\$HOME\"/${shQuote(parent.removePrefix("~/"))}"
            else -> "cd ${shQuote(parent)}"
        }
        val quotedName = shQuote(name)
        return "$cdPart && mkdir -p -- $quotedName && cd $quotedName && printf '${PWD_PREFIX}%s\\n' \"\$(pwd)\""
    }

    fun parseListingOutput(rawOutput: String, fallbackPath: String): RemoteDirListing {
        val clean = ToolResultParser.stripAnsi(rawOutput).replace("\r\n", "\n")
        var resolvedPath = fallbackPath
        val dirs = LinkedHashSet<String>()

        clean.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            when {
                line.startsWith(PWD_PREFIX) -> {
                    val p = line.removePrefix(PWD_PREFIX).trim()
                    if (p.isNotEmpty()) resolvedPath = p
                }
                line.startsWith(DIR_PREFIX) -> {
                    val name = line.removePrefix(DIR_PREFIX).trim().trimEnd('/', '\\')
                    if (name.isNotEmpty() && name != "." && name != "..") {
                        dirs.add(name)
                    }
                }
            }
        }

        val sorted = dirs.sortedWith(compareBy<String>({ it.startsWith(".") }, { it.lowercase() }))
        return RemoteDirListing(currentPath = resolvedPath, directories = sorted)
    }

    fun parseCreatedPath(rawOutput: String): String? {
        val clean = ToolResultParser.stripAnsi(rawOutput).replace("\r\n", "\n")
        return clean.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.startsWith(PWD_PREFIX) }
            ?.removePrefix(PWD_PREFIX)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }

    fun joinPath(parent: String, child: String): String {
        val cleanChild = child.trim().trimStart('/', '\\')
        if (parent.isBlank()) return cleanChild
        val useBackslash = parent.contains('\\') && !parent.contains('/')
        val sep = if (useBackslash) '\\' else '/'
        val trimmedParent = parent.trimEnd('/', '\\')
        return if (trimmedParent.isEmpty()) "/$cleanChild" else "$trimmedParent$sep$cleanChild"
    }

    fun isRootPath(path: String): Boolean {
        val p = path.trim()
        if (p == "/" || p == "\\") return true
        // Windows drive root like C:\ or C:/ or C:
        return p.length in 2..3 && p[0].isLetter() && p[1] == ':' && (p.length == 2 || p[2] == '/' || p[2] == '\\')
    }

    fun parentPath(path: String): String {
        val p = path.trim()
        if (p.isEmpty() || isRootPath(p)) return p
        val useBackslash = p.contains('\\') && !p.contains('/')
        val sep = if (useBackslash) '\\' else '/'
        val stripped = p.trimEnd('/', '\\')
        val idx = stripped.lastIndexOf(sep)
        return when {
            idx < 0 -> p
            idx == 0 -> "$sep"
            idx == 2 && stripped[1] == ':' -> stripped.substring(0, 3)
            else -> stripped.substring(0, idx)
        }
    }

    fun validateFolderName(name: String): String? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed == "." || trimmed == "..") return null
        val segments = trimmed.replace('\\', '/').split('/').filter { it.isNotEmpty() }
        if (segments.isEmpty()) return null
        if (segments.any { it == "." || it == ".." }) return null
        return segments.joinToString("/")
    }
}
