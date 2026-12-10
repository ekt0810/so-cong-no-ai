package com.example.doan24_thu7.ai

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Semaphore
import java.util.concurrent.atomic.AtomicInteger

data class AiLoad(val running: Int = 0, val waiting: Int = 0, val completed: Int = 0,
    val rejected: Int = 0, val failed: Int = 0, val cancelled: Int = 0)
class AiBusyException : IllegalStateException("Bộ xử lý AI đang bận. Chờ tác vụ hiện tại hoàn tất rồi thử lại.")

/** One native job + a bounded FIFO wait queue. Capacity is released only after native cleanup. */
class AiWorkGate(private val maxWaiting: Int = 2, private val queueTimeoutMs: Long = 15_000) {
    private val admitted = AtomicInteger()
    private val slot = Semaphore(1)
    private val monitor = Any()
    private val mutableLoad = MutableStateFlow(AiLoad())
    val load = mutableLoad.asStateFlow()
    private fun update(block: (AiLoad)->AiLoad) = synchronized(monitor) { mutableLoad.value=block(mutableLoad.value) }

    suspend fun <T> run(block: suspend () -> T): T {
        if (admitted.incrementAndGet() > maxWaiting+1) {
            admitted.decrementAndGet(); update { it.copy(rejected=it.rejected+1) }; throw AiBusyException()
        }
        var acquired=false
        var running=false
        update { it.copy(waiting=it.waiting+1) }
        try {
            try { withTimeout(queueTimeoutMs) { slot.acquire(); acquired=true } }
            catch(e:TimeoutCancellationException) { update { it.copy(rejected=it.rejected+1) }; throw AiBusyException() }
            update { it.copy(waiting=it.waiting-1,running=it.running+1) }
            running=true
            val result=block()
            currentCoroutineContext().ensureActive()
            update { it.copy(completed=it.completed+1) }
            return result
        } catch(e:CancellationException) { update { it.copy(cancelled=it.cancelled+1) }; throw e }
          catch(e:Exception) { if(e !is AiBusyException) update { it.copy(failed=it.failed+1) }; throw e }
        finally {
            if(running) update { it.copy(running=it.running-1) }
            else update { it.copy(waiting=it.waiting-1) }
            if(acquired) slot.release()
            admitted.decrementAndGet()
        }
    }
}

object OcrWork { val gate=AiWorkGate() }
