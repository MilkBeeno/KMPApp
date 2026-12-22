package com.hlc.kmpapp.account.ui

import com.hlc.kmpapp.auth.data.UserProfile
import com.hlc.kmpapp.auth.data.VerifyPurpose
import com.hlc.kmpapp.auth.domain.Contact
import com.hlc.kmpapp.auth.domain.ContactChangePlan
import com.hlc.kmpapp.auth.domain.ContactType

/** 验证码页这一次要验的是什么。 */
internal class CodeStep(val contact: Contact, val purpose: VerifyPurpose) {
    /** 是在核实本人，还是在验证新的联系方式。 */
    val isIdentityCheck: Boolean get() = purpose == VerifyPurpose.VerifyIdentity
}

/**
 * 正在进行的一次绑定或更换。只放内存：页面之间靠它传递，进程被回收后从账号信息页重新开始。
 */
internal class ContactChangeFlow {
    var plan: ContactChangePlan? = null
        private set

    /** 下一个验证码页要用的内容，进入验证码页之前设好。 */
    var codeStep: CodeStep? = null

    fun start(target: ContactType, user: UserProfile): ContactChangePlan {
        val phone = user.mobile.takeIf { it.isNotBlank() }?.let { Contact.Phone(boundDialCode(user).orEmpty(), it) }
        val email = user.email.takeIf { it.isNotBlank() }?.let { Contact.Email(it) }
        return ContactChangePlan.create(target, phone, email).also {
            plan = it
            codeStep = null
        }
    }

    /** 新联系方式的验证码用途：原来就有的是更换，没有的是新增。 */
    fun newContactPurpose(): VerifyPurpose =
        if (plan?.replacesExisting == true) VerifyPurpose.ChangeContact else VerifyPurpose.BindContact

    fun finish() {
        plan = null
        codeStep = null
    }

    companion object {
        /** 账号已绑手机的区号，不带加号；没绑手机时为 null。 */
        fun boundDialCode(user: UserProfile): String? =
            user.takeIf { it.mobile.isNotBlank() }?.dialCode?.removePrefix("+")
    }
}
