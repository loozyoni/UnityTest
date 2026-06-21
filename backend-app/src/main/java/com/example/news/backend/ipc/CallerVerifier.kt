package com.example.news.backend.ipc

import android.content.pm.PackageManager
import android.util.Log

/**
 * Identifies the caller on the other side of a binder transaction for audit
 * logging and (optionally) hard-allowlist enforcement.
 *
 * The primary access gate is the `signature`-level
 * `com.example.news.permission.READ_ARTICLES` permission declared on the
 * exported [ArticleService]; only apps signed with the same certificate as
 * the backend APK can even reach this code path. This class is
 * defense-in-depth and observability.
 *
 * The `packagesForUid` lambda is the only seam to the [PackageManager], so
 * unit tests can substitute a deterministic resolver without mocking the
 * Android framework.
 */
class CallerVerifier(
    private val packagesForUid: (Int) -> Array<out String>?,
    private val allowlist: Set<String>,
) {

    constructor(pm: PackageManager, allowlist: Set<String> = emptySet()) : this(
        packagesForUid = { uid ->
            try {
                pm.getPackagesForUid(uid)
            } catch (e: SecurityException) {
                Log.w(TAG, "Could not resolve packages for uid=$uid", e)
                null
            }
        },
        allowlist = allowlist,
    )

    /** Stable, log-friendly description of the caller. Never throws. */
    fun describeCaller(callingUid: Int): String {
        val packages = packagesForUid(callingUid)
        return "uid=$callingUid pkgs=${packages?.toList() ?: "<unknown>"}"
    }

    /**
     * Returns true if the caller is acceptable.
     *
     * If [allowlist] is empty (the production default), every caller is
     * accepted - the signature permission is sufficient. If [allowlist] is
     * non-empty, the caller must publish at least one of the listed
     * package names.
     */
    fun isCallerAcceptable(callingUid: Int): Boolean {
        if (allowlist.isEmpty()) return true
        val packages = packagesForUid(callingUid) ?: return false
        return packages.any { it in allowlist }
    }

    companion object {
        private const val TAG = "CallerVerifier"
    }
}
