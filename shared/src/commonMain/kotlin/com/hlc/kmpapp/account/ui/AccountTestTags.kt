package com.hlc.kmpapp.account.ui

/** 账号信息页的 testTag，界面与界面测试共用。 */
internal object AccountTestTags {
    const val NICKNAME: String = "account.info.nicknameRow"
    const val PHONE: String = "account.info.phoneRow"
    const val EMAIL: String = "account.info.emailRow"
    const val PASSWORD: String = "account.info.passwordRow"
    const val DELETE: String = "account.info.deleteRow"
    const val SIGN_OUT: String = "account.info.signOutButton"
    const val DELETION_CLOSE: String = "account.deletionDone.closeButton"
    const val DELETION_DETAIL: String = "account.deletionDone.detailText"

    const val PASSWORD_CURRENT: String = "account.changePassword.currentField"
    const val PASSWORD_NEW: String = "account.changePassword.newField"
    const val PASSWORD_CONFIRM: String = "account.changePassword.confirmField"
    const val PASSWORD_SAVE: String = "account.changePassword.saveButton"
    const val PASSWORD_FORGOT: String = "account.changePassword.forgotButton"

    const val IDENTITY_CONTACT: String = "account.verifyIdentity.contactText"
    const val IDENTITY_NEXT: String = "account.verifyIdentity.nextButton"
    const val IDENTITY_SWITCH: String = "account.verifyIdentity.switchButton"

    const val CODE_TARGET: String = "account.contactCode.targetText"
    const val CODE_FIELD: String = "account.contactCode.codeField"
    const val CODE_RESEND: String = "account.contactCode.resendButton"

    const val INPUT_EMAIL: String = "account.contactInput.emailField"
    const val INPUT_PHONE: String = "account.contactInput.phoneField"
    const val INPUT_DIAL_CODE: String = "account.contactInput.dialCodeButton"
    const val INPUT_NEXT: String = "account.contactInput.nextButton"
}
