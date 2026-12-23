package com.hlc.kmpapp.auth.data

import com.hlc.kmpapp.auth.domain.Contact
import com.hlc.kmpapp.core.network.ApiResult

/** 已登录后的账号管理：改密码、绑定或更换联系方式。 */
internal class AccountRepository(
    private val api: AccountApi,
    private val sessions: SessionManager,
    private val notifySignOut: suspend (token: String) -> Unit,
) {
    /** 成功后本机退出登录，用新密码重新登录；和退出一样，再用原来的 token 通知服务端一次。 */
    suspend fun changePassword(current: String, new: String): ApiResult<Unit> {
        val result = api.changePassword(current, new)
        if (result is ApiResult.Success) sessions.end(SessionChange.PasswordChanged)?.let { notifySignOut(it.token) }
        return result
    }

    /** 注销网页通知申请已提交：本机退出登录。账号在宽限期内还在，所以不通知服务端退出。 */
    suspend fun deletionSubmitted() {
        sessions.end(SessionChange.AccountDeleted)
    }

    /** 绑定成功后本地会话里对应的一项换成新的，账号信息页随之更新。 */
    suspend fun bindContact(contact: Contact, ticket: String): ApiResult<Unit> {
        val origin = sessions.snapshot()
        val result = api.bindContact(contact, ticket)
        val user = sessions.session.value?.user
        if (result is ApiResult.Success && user != null) {
            val updated = when (contact) {
                is Contact.Email -> user.copy(email = contact.address)
                is Contact.Phone -> user.copy(mobile = contact.number, dialCode = contact.dialCode)
            }
            sessions.refresh(origin.version, token = null, updated)
        }
        return result
    }
}
