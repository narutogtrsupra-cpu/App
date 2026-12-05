package com.auria.music.data.repository

import com.auria.music.data.local.db.SearchHistoryDao
import com.auria.music.data.local.db.SearchHistoryEntity
import com.auria.music.domain.repository.SearchHistoryRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

@Singleton
class SearchHistoryRepositoryImpl @Inject constructor(
    private val dao: SearchHistoryDao,
) : SearchHistoryRepository {

    override fun observeRecent(limit: Int): Flow<List<String>> =
        dao.observeRecent(limit)
            .map { rows -> rows.map { it.query } }
            .catch { emit(emptyList()) }

    override suspend fun matching(prefix: String, limit: Int): List<String> {
        val cleaned = prefix.trim()
        if (cleaned.isEmpty()) return emptyList()
        return safely(emptyList()) {
            dao.findByPrefix(escapeLike(cleaned), limit).map { it.query }
        }
    }

    override suspend fun add(query: String) {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return
        safely(Unit) { dao.upsert(SearchHistoryEntity(cleaned, System.currentTimeMillis())) }
    }

    override suspend fun remove(query: String) = safely(Unit) { dao.delete(query) }

    override suspend fun clear() = safely(Unit) { dao.clear() }

    /** Escapes LIKE wildcards so a query such as "100%" is matched literally. */
    private fun escapeLike(text: String): String =
        text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")

    private suspend fun <T> safely(fallback: T, block: suspend () -> T): T =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            fallback
        }
}
