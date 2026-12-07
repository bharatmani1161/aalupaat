package org.aalupaat.core

/** Independent policy for deciding whether an operation may be retried. */
object Recovery {
    enum class Failure { TEMPORARY, PERMISSION, STORAGE, CORRUPT, CANCELLED, UNKNOWN }
    fun retry(failure: Failure, attempt: Int, idempotent: Boolean): Long? =
        if (failure == Failure.TEMPORARY && idempotent) Policy.retryDelayMs(attempt) else null
}
