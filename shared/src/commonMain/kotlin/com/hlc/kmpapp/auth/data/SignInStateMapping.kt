package com.hlc.kmpapp.auth.data

import com.hlc.kmpapp.contract.SignInState

/** 已登录却缺少 id 的兼容响应不能覆盖本地资料。 */
internal fun SignInState.toProfile(): UserProfile? = if (id == null) null else UserProfile(
    id = id,
    nickname = nickname.orEmpty(), avatar = avatar.orEmpty(), mobile = mobile.orEmpty(),
    dialCode = nation.orEmpty(), email = email.orEmpty(), serviceArea = userServiceArea.orEmpty(),
)
