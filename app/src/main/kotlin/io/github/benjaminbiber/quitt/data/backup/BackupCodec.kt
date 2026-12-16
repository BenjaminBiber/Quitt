package io.github.benjaminbiber.quitt.data.backup

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Übersetzt zwischen Datei und [BackupFile]. Was [decode] als gültig liefert, lässt sich vollständig einspielen. */
internal object BackupCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun encode(file: BackupFile): ByteArray = json.encodeToString(file).encodeToByteArray()

    fun decode(bytes: ByteArray): BackupReading {
        val file = try {
            // Strenges UTF-8: Sonst kämen beschädigte Namen still mit Ersatzzeichen an.
            val text = bytes.decodeToString(throwOnInvalidSequence = true).removePrefix("\uFEFF")
            // Erst der Kopf: Der Rest einer neueren Version muss hier nicht lesbar sein.
            val header = json.decodeFromString<Header>(text)
            when {
                header.format != BackupFile.FORMAT -> return rejected(BackupProblem.NOT_A_BACKUP)
                header.version == null || header.version < 1 -> return rejected(BackupProblem.DAMAGED)
                header.version > BackupFile.VERSION -> return rejected(BackupProblem.NEWER_VERSION)
            }
            json.decodeFromString<BackupFile>(text)
        } catch (_: SerializationException) {
            return rejected(BackupProblem.DAMAGED)
        } catch (_: CharacterCodingException) {
            return rejected(BackupProblem.DAMAGED)
        }
        return if (BackupValidator.isValid(file)) BackupReading.Valid(file) else rejected(BackupProblem.DAMAGED)
    }

    private fun rejected(problem: BackupProblem) = BackupReading.Rejected(problem)

    @Serializable
    private data class Header(val format: String? = null, val version: Int? = null)
}
