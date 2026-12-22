package com.hlc.kmpapp

internal expect fun platformName(): String

/**
 * 没登录时是否只能停在欢迎页。登录、注册、找回密码都做完后按端打开；
 * 关闭时冷启动直接进首页，从首页的账号入口去登录。
 */
internal expect fun platformRequiresSignIn(): Boolean
