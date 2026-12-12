package com.crushdroid.util

enum class DiffLineKind {
    CONTEXT,
    ADDED,
    REMOVED,
}

data class DiffLine(
    val kind: DiffLineKind,
    val oldLineNumber: Int?,
    val newLineNumber: Int?,
    val text: String,
)

/**
 * Computes a clean line-by-line unified diff between [oldText] and [newText].
 * Falls back gracefully for very large files so UI stays responsive on mobile.
 */
object DiffUtil {
    private const val MAX_DP_CELLS = 400_000

    fun compute(oldText: String, newText: String): List<DiffLine> {
        val oldLines = if (oldText.isEmpty()) emptyList() else oldText.split('\n')
        val newLines = if (newText.isEmpty()) emptyList() else newText.split('\n')

        if (oldLines.isEmpty() && newLines.isEmpty()) return emptyList()
        if (oldLines.isEmpty()) {
            return newLines.mapIndexed { idx, line ->
                DiffLine(DiffLineKind.ADDED, null, idx + 1, line)
            }
        }
        if (newLines.isEmpty()) {
            return oldLines.mapIndexed { idx, line ->
                DiffLine(DiffLineKind.REMOVED, idx + 1, null, line)
            }
        }

        // Trim common prefix and suffix to shrink DP table dramatically
        var prefix = 0
        val minLen = minOf(oldLines.size, newLines.size)
        while (prefix < minLen && oldLines[prefix] == newLines[prefix]) {
            prefix++
        }

        var suffix = 0
        while (
            suffix < (minLen - prefix) &&
            oldLines[oldLines.size - 1 - suffix] == newLines[newLines.size - 1 - suffix]
        ) {
            suffix++
        }

        val result = ArrayList<DiffLine>(oldLines.size + newLines.size)
        for (i in 0 until prefix) {
            result.add(DiffLine(DiffLineKind.CONTEXT, i + 1, i + 1, oldLines[i]))
        }

        val midOld = oldLines.subList(prefix, oldLines.size - suffix)
        val midNew = newLines.subList(prefix, newLines.size - suffix)

        if (midOld.size.toLong() * midNew.size.toLong() > MAX_DP_CELLS) {
            // Simple linear fallback for huge files
            midOld.forEachIndexed { idx, line ->
                result.add(DiffLine(DiffLineKind.REMOVED, prefix + idx + 1, null, line))
            }
            midNew.forEachIndexed { idx, line ->
                result.add(DiffLine(DiffLineKind.ADDED, null, prefix + idx + 1, line))
            }
        } else {
            val n = midOld.size
            val m = midNew.size
            val dp = Array(n + 1) { IntArray(m + 1) }
            for (i in n - 1 downTo 0) {
                for (j in m - 1 downTo 0) {
                    dp[i][j] = if (midOld[i] == midNew[j]) {
                        dp[i + 1][j + 1] + 1
                    } else {
                        maxOf(dp[i + 1][j], dp[i][j + 1])
                    }
                }
            }
            var i = 0
            var j = 0
            while (i < n && j < m) {
                if (midOld[i] == midNew[j]) {
                    result.add(DiffLine(DiffLineKind.CONTEXT, prefix + i + 1, prefix + j + 1, midOld[i]))
                    i++
                    j++
                } else if (dp[i + 1][j] >= dp[i][j + 1]) {
                    result.add(DiffLine(DiffLineKind.REMOVED, prefix + i + 1, null, midOld[i]))
                    i++
                } else {
                    result.add(DiffLine(DiffLineKind.ADDED, null, prefix + j + 1, midNew[j]))
                    j++
                }
            }
            while (i < n) {
                result.add(DiffLine(DiffLineKind.REMOVED, prefix + i + 1, null, midOld[i]))
                i++
            }
            while (j < m) {
                result.add(DiffLine(DiffLineKind.ADDED, null, prefix + j + 1, midNew[j]))
                j++
            }
        }

        val oldSuffixStart = oldLines.size - suffix
        val newSuffixStart = newLines.size - suffix
        for (k in 0 until suffix) {
            result.add(
                DiffLine(
                    DiffLineKind.CONTEXT,
                    oldSuffixStart + k + 1,
                    newSuffixStart + k + 1,
                    oldLines[oldSuffixStart + k],
                ),
            )
        }
        return result
    }
}
