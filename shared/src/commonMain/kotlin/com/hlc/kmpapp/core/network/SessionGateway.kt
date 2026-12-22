package com.hlc.kmpapp.core.network

/**
 * 发请求那一刻的会话。[version] 在每次登录、退出时改变，用来认出旧会话的迟到响应。
 */
internal class SessionSnapshot(val token: String?, val serviceArea: String?, val version: Int) {
    // 避免 token 进日志
    override fun toString(): String = "SessionSnapshot(version=$version)"
}

/** 网络层对会话的全部了解：读当前会话、交回新 token、报告失效。 */
internal interface SessionGateway {
    fun snapshot(): SessionSnapshot
    suspend fun onTokenRenewed(token: String, version: Int)
    suspend fun onSessionInvalid(version: Int)
}
