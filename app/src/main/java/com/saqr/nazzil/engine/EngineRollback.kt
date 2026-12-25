package com.saqr.nazzil.engine

import java.io.File

/** Restores the yt-dlp binary after a failed update without ever wiping the only working copy. */
object EngineRollback {
    fun restore(
        backup: File,
        binary: File,
        backedUp: Boolean,
        hadBinary: Boolean,
        reinit: (File) -> Unit,
    ): Boolean {
        val dir = binary.parentFile ?: return false
        // shortcut: the backup is only trusted when the copy completed in this update; without it we cannot restore a pre-existing binary.
        if (hadBinary && !(backedUp && backup.isFile)) return false
        return try {
            if (dir.exists()) dir.deleteRecursively()
            dir.mkdirs()
            if (backedUp && backup.isFile) {
                backup.copyTo(binary, overwrite = true)
                binary.setExecutable(true, false)
            } else if (!hadBinary) {
                reinit(dir)
            }
            true
        } catch (e: Exception) {
            false
        }
    }
}
