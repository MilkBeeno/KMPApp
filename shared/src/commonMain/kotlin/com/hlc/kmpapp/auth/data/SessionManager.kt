package com.hlc.kmpapp.auth.data

import com.hlc.kmpapp.core.network.SessionGateway
import com.hlc.kmpapp.core.network.SessionSnapshot
import io.ktor.util.date.getTimeMillis
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** 唯一能改会话的地方。改动先落盘，再更新 [session]，最后发出 [changes]。 */
internal class SessionManager(
    private val store: SessionStore,
    private val now: () -> Long = ::getTimeMillis,
) : SessionGateway {
    private val mutex = Mutex()
    private val current = MutableStateFlow(Versioned(store.load(), version = 0))
    private val sessionFlow = MutableStateFlow(current.value.session)
    private val changeChannel = Channel<SessionChange>(Channel.UNLIMITED)

    /** 只放内存：重启后第一次收到新 token 就换用。 */
    private var lastRenewalAt: Long? = null

    /** 当前会话；null 表示未登录。 */
    val session: StateFlow<Session?> = sessionFlow.asStateFlow()

    /** 会话建立或结束的原因，每次只发一条，只能有一个收集方（应用根部的导航）。 */
    val changes: Flow<SessionChange> = changeChannel.receiveAsFlow()

    override fun snapshot(): SessionSnapshot = current.value.let {
        SessionSnapshot(it.session?.token, it.session?.user?.serviceArea, it.version)
    }

    suspend fun establish(session: Session, reason: SessionChange) = mutex.withLock {
        store.save(session)
        lastRenewalAt = null
        replace(session)
        changeChannel.trySend(reason)
    }

    /** 结束会话并发出 [reason]，返回刚结束的会话。已经未登录时也会发出，因为去向由原因决定。 */
    suspend fun end(reason: SessionChange): Session? = mutex.withLock {
        current.value.session.also { endLocked(reason) }
    }

    /** 用登录状态接口的结果更新本地会话。[version] 与当前不符说明是旧会话的迟到响应，忽略。 */
    suspend fun refresh(version: Int, token: String?, user: UserProfile) = mutex.withLock {
        update(version) { Session(token ?: it.token, user) }
    }

    override suspend fun onTokenRenewed(token: String, version: Int) = mutex.withLock {
        val time = now()
        val sinceLast = lastRenewalAt?.let { time - it }
        // 差值为负说明系统时间被调回，按可以续期处理
        if (sinceLast != null && sinceLast in 0 until RENEWAL_INTERVAL_MS) return@withLock
        update(version) { session ->
            if (session.token == token) return@update session
            lastRenewalAt = time
            session.copy(token = token)
        }
    }

    override suspend fun onSessionInvalid(version: Int) = mutex.withLock {
        val latest = current.value
        if (latest.session != null && latest.version == version) endLocked(SessionChange.Expired)
    }

    private fun endLocked(reason: SessionChange) {
        store.clear()
        lastRenewalAt = null
        replace(null)
        changeChannel.trySend(reason)
    }

    /** 会话换人：版本加一。 */
    private fun replace(session: Session?) {
        current.value = Versioned(session, current.value.version + 1)
        sessionFlow.value = session
    }

    /** 同一会话内更新 token 或资料：版本不变，进行中的请求仍算这个会话的。 */
    private fun update(version: Int, transform: (Session) -> Session) {
        val latest = current.value
        val session = latest.session ?: return
        if (latest.version != version) return
        val updated = transform(session)
        if (updated == session) return
        store.save(updated)
        current.value = Versioned(updated, version)
        sessionFlow.value = updated
    }

    private class Versioned(val session: Session?, val version: Int)

    private companion object {
        const val RENEWAL_INTERVAL_MS = 2 * 60 * 60 * 1_000L
    }
}
