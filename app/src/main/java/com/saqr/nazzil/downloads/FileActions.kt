package com.saqr.nazzil.downloads

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.saqr.nazzil.BuildConfig
import com.saqr.nazzil.data.DownloadTask
import java.io.File

object FileActions {
    fun isInside(file: File, root: File): Boolean {
        val rootPath = root.canonicalPath.trimEnd(File.separatorChar) + File.separator
        return file.canonicalPath.startsWith(rootPath)
    }

    /** Only single (non-playlist) files directly under public Downloads may be deleted from the app. */
    fun canDelete(task: DownloadTask, downloadsRoot: File): Boolean {
        val path = task.outputPath ?: return false
        return !task.isPlaylist && isInside(File(path), downloadsRoot)
    }

    fun mimeType(path: String): String {
        val ext = path.substringAfterLast('.', "").lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
    }

    fun viewIntent(context: Context, task: DownloadTask): Intent? {
        val path = task.outputPath ?: return null
        val uri = contentUri(context, path) ?: return null
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, mimeType(path))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    fun shareIntent(context: Context, task: DownloadTask): Intent? {
        val path = task.outputPath ?: return null
        val uri = contentUri(context, path) ?: return null
        return Intent(Intent.ACTION_SEND)
            .setType(mimeType(path))
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    private fun contentUri(context: Context, path: String): Uri? {
        if (!File(path).isFile) return null
        return runCatching {
            FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.files", File(path))
        }.getOrNull()
    }
}
