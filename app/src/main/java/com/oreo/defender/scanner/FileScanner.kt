package com.oreo.defender.scanner

import android.content.ContentResolver
import android.net.Uri
import com.oreo.defender.security.Sha256

data class ScanFinding(
    val displayName: String,
    val sha256: String,
    val status: String,
    val detail: String
)

class FileScanner(private val resolver: ContentResolver) {
    // Empty until a reviewed, versioned signature feed is integrated.
    private val knownBadSha256 = emptySet<String>()

    fun scan(uri: Uri, displayName: String): ScanFinding {
        val stream = resolver.openInputStream(uri)
            ?: return ScanFinding(displayName, "", "ERROR", "Android could not open this file.")
        val digest = stream.use { Sha256.fromStream(it) }
        return if (digest in knownBadSha256) {
            ScanFinding(displayName, digest, "DETECTION", "Hash matches a locally configured signature.")
        } else {
            ScanFinding(displayName, digest, "NO MATCH",
                "No match in the currently empty local signature set. This does not prove the file is safe.")
        }
    }
}
