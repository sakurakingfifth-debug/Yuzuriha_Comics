package com.yuzuriha.inori.comics.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class PendingStorageMigrationJournal(
    val destinationType: String,
    val destinationLocation: String,
    val destinationName: String = "",
    val folderNames: List<String> = emptyList(),
) {
    companion object {
        const val TYPE_LOCAL = "local"
        const val TYPE_SAF = "androidSaf"
    }
}

/**
 * Mirrors Flutter's `pendingDownloadStorageMigration` journal: written before
 * any file is copied, cleared once the new location has been persisted (or
 * after a failed copy was fully rolled back). On startup an uncommitted
 * journal removes the partially copied top-level entries from its destination.
 */
object StorageMigrationJournal {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(destination: DownloadStorage, folderNames: Collection<String>): String {
        val journal = when (destination) {
            is SafDownloadStorage -> PendingStorageMigrationJournal(
                destinationType = PendingStorageMigrationJournal.TYPE_SAF,
                destinationLocation = destination.treeUri.toString(),
                destinationName = destination.description,
                folderNames = folderNames.toList(),
            )

            is LocalDownloadStorage -> PendingStorageMigrationJournal(
                destinationType = PendingStorageMigrationJournal.TYPE_LOCAL,
                destinationLocation = runCatching { destination.rootDir.canonicalPath }
                    .getOrDefault(destination.rootDir.absolutePath),
                destinationName = destination.description,
                folderNames = folderNames.toList(),
            )

            else -> PendingStorageMigrationJournal(
                destinationType = PendingStorageMigrationJournal.TYPE_LOCAL,
                destinationLocation = destination.locationId.removePrefix("local:"),
                destinationName = destination.description,
                folderNames = folderNames.toList(),
            )
        }
        return json.encodeToString(journal)
    }

    fun decode(raw: String): PendingStorageMigrationJournal? {
        if (raw.isBlank()) return null
        return runCatching { json.decodeFromString<PendingStorageMigrationJournal>(raw) }.getOrNull()
    }

    fun isCommitted(
        journal: PendingStorageMigrationJournal,
        current: DownloadStorage,
    ): Boolean = when (journal.destinationType) {
        PendingStorageMigrationJournal.TYPE_SAF ->
            current is SafDownloadStorage &&
                current.treeUri.toString() == journal.destinationLocation

        PendingStorageMigrationJournal.TYPE_LOCAL ->
            current is LocalDownloadStorage &&
                runCatching { current.rootDir.canonicalPath }.getOrDefault(current.rootDir.absolutePath) ==
                journal.destinationLocation

        else -> false
    }
}
