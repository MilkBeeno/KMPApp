package com.hlc.kmpapp.auth.domain

internal enum class ContactType { Email, Phone }

/**
 * 绑定或更换一种联系方式要走哪几步。
 *
 * @property identityOptions 可以用来核实本人的联系方式，第一个是默认的；为空表示不用核实，直接输入新的。
 * @property replacesExisting 账号原来就绑了这一种（更换），还是第一次绑（新增）。两者发验证码时的用途不同。
 */
internal data class ContactChangePlan(
    val target: ContactType,
    val identityOptions: List<Contact>,
    val replacesExisting: Boolean,
) {
    val needsIdentityCheck: Boolean get() = identityOptions.isNotEmpty()

    companion object {
        /**
         * @param phone 账号现在绑定的手机，没绑为 null；[email] 同理。
         */
        fun create(target: ContactType, phone: Contact.Phone?, email: Contact.Email?): ContactChangePlan {
            val sameKind: Contact? = if (target == ContactType.Phone) phone else email
            val otherKind: Contact? = if (target == ContactType.Phone) email else phone
            // 两种都绑了时默认用和要改的同一种来核实，可以换成另一种
            return ContactChangePlan(target, listOfNotNull(sameKind, otherKind), replacesExisting = sameKind != null)
        }
    }
}
