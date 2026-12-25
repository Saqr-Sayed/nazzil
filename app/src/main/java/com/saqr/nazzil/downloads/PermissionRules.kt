package com.saqr.nazzil.downloads

import android.Manifest

/** Runtime permissions needed before a download can be enqueued, by platform level. */
object PermissionRules {
    fun requiredPermissions(sdkInt: Int): List<String> = buildList {
        if (sdkInt >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        // Only API 26-28 need a runtime permission to write the public Downloads folder.
        if (sdkInt in 26..28) add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    }

    /** On API 26-28 a missing storage grant blocks the download; notification denial never does. */
    fun storageDenied(sdkInt: Int, grants: Map<String, Boolean>): Boolean =
        sdkInt in 26..28 && grants[Manifest.permission.WRITE_EXTERNAL_STORAGE] != true
}
