/**
 *     Goodtime Productivity
 *     Copyright (C) 2025 Adrian Cotfas
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.apps.adrcotfas.goodtime.backup

import androidx.room.RoomDatabase
import androidx.room.execSQL
import androidx.room.immediateTransaction
import androidx.room.useReaderConnection
import androidx.room.useWriterConnection
import androidx.sqlite.execSQL
import co.touchlab.kermit.Logger
import com.apps.adrcotfas.goodtime.bl.TimeProvider
import com.apps.adrcotfas.goodtime.bl.TimeUtils.formatForBackupFileName
import com.apps.adrcotfas.goodtime.bl.TimeUtils.formatToIso8601
import com.apps.adrcotfas.goodtime.data.local.DATABASE_VERSION
import com.apps.adrcotfas.goodtime.data.local.LocalDataRepository
import com.apps.adrcotfas.goodtime.data.local.ProductivityDatabase
import com.apps.adrcotfas.goodtime.data.local.getDatabaseDriver
import com.apps.adrcotfas.goodtime.data.local.getRoomDatabase
import com.apps.adrcotfas.goodtime.data.model.Label
import kotlin.uuid.Uuid
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.buffer
import okio.use

class BackupFileManager(
    private val fileSystem: FileSystem,
    private val dbPath: String,
    private val filesDirPath: String,
    private val database: ProductivityDatabase,
    private val timeProvider: TimeProvider,
    private val backupPrompter: BackupPrompter,
    private val localDataRepository: LocalDataRepository,
    private val logger: Logger,
    private val stagingBuilder: (String) -> RoomDatabase.Builder<ProductivityDatabase>,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private fun importPath() = "$filesDirPath/import-${Uuid.random()}".toPath()

    init {
        val dir = filesDirPath.toPath()
        if (!fileSystem.exists(dir)) {
            fileSystem.createDirectory(dir)
        }
    }

    suspend fun backup(onComplete: (BackupPromptResult) -> Unit) {
        try {
            val tmpFilePath = "$filesDirPath/${generateDbBackupFileName()}"
            createBackup(tmpFilePath)
            backupPrompter.promptUserForBackup(BackupType.DB, tmpFilePath.toPath()) {
                onComplete(it)
            }
        } catch (e: Exception) {
            logger.e(e) { "Backup failed" }
            onComplete(BackupPromptResult.FAILED)
        }
    }

    suspend fun exportCsv(onComplete: (BackupPromptResult) -> Unit) {
        try {
            val tmpFilePath = "$filesDirPath/${generateBackupFileName()}.csv"
            createCsvExport(tmpFilePath)
            backupPrompter.promptUserForBackup(BackupType.CSV, tmpFilePath.toPath()) {
                onComplete(it)
            }
        } catch (e: Exception) {
            logger.e(e) { "Backup failed" }
            onComplete(BackupPromptResult.FAILED)
        }
    }

    suspend fun exportJson(onComplete: (BackupPromptResult) -> Unit) {
        try {
            val tmpFilePath = "$filesDirPath/${generateBackupFileName()}.json"
            createJsonExport(tmpFilePath)
            backupPrompter.promptUserForBackup(BackupType.JSON, tmpFilePath.toPath()) {
                onComplete(it)
            }
        } catch (e: Exception) {
            logger.e(e) { "Backup failed" }
            onComplete(BackupPromptResult.FAILED)
        }
    }

    suspend fun restore(onComplete: (BackupPromptResult) -> Unit) {
        try {
            val imported = importPath()
            backupPrompter.promptUserForRestore(imported.toString()) { importResult ->
                val result = try {
                    if (importResult == BackupPromptResult.SUCCESS) {
                        restoreBackup(imported)
                    }
                    importResult
                } catch (e: Exception) {
                    logger.e(e) { "Restore backup failed" }
                    BackupPromptResult.FAILED
                } finally {
                    withContext(defaultDispatcher) { deleteImport(imported) }
                }
                onComplete(result)
            }
        } catch (e: Exception) {
            logger.e(e) { "Restore backup failed" }
            onComplete(BackupPromptResult.FAILED)
        }
    }

    /**
     * Restore from a file that's already been copied to a specific location.
     * Used for cloud backup restore where file selection happens outside the normal UI flow.
     */
    suspend fun restoreFromFile(filePath: String): BackupPromptResult = withContext(defaultDispatcher) {
        val imported = importPath()
        try {
            fileSystem.copy(filePath.toPath(), imported)
            restoreBackup(imported)
            BackupPromptResult.SUCCESS
        } catch (e: Exception) {
            logger.e(e) { "Failed to restore backup" }
            BackupPromptResult.FAILED
        } finally {
            deleteImport(imported)
        }
    }

    private fun deleteImport(imported: Path) {
        for (suffix in listOf("", "-wal", "-shm", "-journal", ".lck")) {
            fileSystem.delete(("$imported$suffix").toPath())
        }
    }

    suspend fun checkpointDatabase() {
        database.sessionsDao().checkpoint()
    }

    fun generateBackupFileName(prefix: String = BackupConstants.DB_BACKUP_PREFIX): String = "${prefix}${timeProvider.now().formatForBackupFileName()}"

    fun generateDbBackupFileName(prefix: String = BackupConstants.DB_BACKUP_PREFIX): String = generateBackupFileName(prefix) + BackupConstants.DB_BACKUP_EXTENSION

    private suspend fun createBackup(tmpFilePath: String) {
        withContext(defaultDispatcher) {
            checkpointDatabase()
            fileSystem.copy(dbPath.toPath(), tmpFilePath.toPath())
        }
    }

    private suspend fun createCsvExport(tmpFilePath: String) {
        withContext(defaultDispatcher) {
            fileSystem.sink(tmpFilePath.toPath()).buffer().use { sink ->
                sink.writeUtf8("end,duration,interruptions,label,notes,is_break,is_archived\n")
                localDataRepository.selectAllSessions().first().forEach { session ->
                    val labelName =
                        if (session.label == Label.DEFAULT_LABEL_NAME) "" else session.label
                    sink.writeUtf8(
                        "${session.timestamp.formatToIso8601()}," +
                            "${session.duration}," +
                            "${session.interruptions}," +
                            "$labelName," +
                            "${session.notes}," +
                            "${!session.isWork}," +
                            "${session.isArchived}\n",
                    )
                }
            }
        }
    }

    @Serializable
    private data class SessionExportDto(
        val end: String,
        val duration: Long,
        val interruptions: Long,
        val label: String,
        val notes: String,
        val is_break: Boolean,
        val archived: Boolean,
    )

    private suspend fun createJsonExport(tmpFilePath: String) {
        withContext(defaultDispatcher) {
            val sessions =
                localDataRepository.selectAllSessions().first().map { session ->
                    val labelName =
                        if (session.label == Label.DEFAULT_LABEL_NAME) "" else session.label
                    SessionExportDto(
                        end = session.timestamp.formatToIso8601(),
                        duration = session.duration,
                        interruptions = session.interruptions,
                        label = labelName,
                        notes = session.notes,
                        is_break = !session.isWork,
                        archived = session.isArchived,
                    )
                }
            fileSystem.sink(tmpFilePath.toPath()).buffer().use { sink ->
                sink.writeUtf8(Json.encodeToString(sessions))
            }
        }
    }

    private suspend fun restoreBackup(imported: Path) = withContext(defaultDispatcher) {
        val path = imported.toString()
        val driver = getDatabaseDriver()
        driver.open(path).use { source ->
            source.prepare("PRAGMA user_version").use {
                require(it.step() && it.getLong(0) in 1L..DATABASE_VERSION.toLong()) { "Unsupported backup version" }
            }
            source.prepare("PRAGMA integrity_check").use {
                require(it.step() && it.getText(0) == "ok") { "Damaged backup" }
            }
            // Room validates the actual tables when the identity record is absent.
            source.execSQL("DROP TABLE IF EXISTS room_master_table")
        }
        val staged = getRoomDatabase(stagingBuilder(path).setJournalMode(RoomDatabase.JournalMode.TRUNCATE), driver)
        try {
            staged.useReaderConnection { connection ->
                connection.usePrepared("PRAGMA foreign_key_check") { require(!it.step()) { "Invalid backup references" } }
                connection.usePrepared("SELECT 1 FROM localLabel WHERE name = ? AND isArchived = 0") {
                    it.bindText(1, Label.DEFAULT_LABEL_NAME)
                    require(it.step()) { "Missing default study label" }
                }
            }
        } finally {
            staged.close()
        }

        database.useWriterConnection { connection ->
            connection.usePrepared("ATTACH DATABASE ? AS imported") {
                it.bindText(1, path)
                it.step()
            }
            try {
                connection.immediateTransaction {
                    val tables = listOf("localTimerProfile", "localLabel", "localSession")
                    for (table in tables.asReversed()) execSQL("DELETE FROM main.$table")
                    for (table in tables) {
                        // Older schemas may have the same columns in a different order.
                        val columns = usePrepared("PRAGMA main.table_info($table)") { info ->
                            buildList { while (info.step()) add(info.getText(1)) }.joinToString(",")
                        }
                        execSQL("INSERT INTO main.$table ($columns) SELECT $columns FROM imported.$table")
                    }
                }
            } finally {
                connection.execSQL("DETACH DATABASE imported")
            }
        }
        database.invalidationTracker.refreshAsync()
        logger.i { "Study backup restored" }
    }
}
