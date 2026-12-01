package org.yuani.kinring.testing

import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine

/**
 * Runs [block] to completion on the calling thread, using only the
 * standard library.
 *
 * It works for code that never truly suspends, which is the case for the
 * fake and JVM ciphers used in tests. It fails loudly otherwise.
 */
internal fun <T> runSuspend(block: suspend () -> T): T {
    var outcome: Result<T>? = null
    block.startCoroutine(Continuation(EmptyCoroutineContext) { outcome = it })
    return (outcome ?: error("The block suspended; this helper cannot wait for it.")).getOrThrow()
}
