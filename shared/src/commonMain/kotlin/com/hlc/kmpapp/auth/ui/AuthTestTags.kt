package com.hlc.kmpapp.auth.ui

/** 登录相关页面的 testTag，界面与界面测试共用。 */
internal object AuthTestTags {
    const val WELCOME_GET_STARTED: String = "auth.welcome.getStartedButton"
    const val WELCOME_DESIGN_SYSTEM: String = "auth.welcome.designSystemButton"
    const val WELCOME_SIGN_IN: String = "auth.welcome.signInButton"

    const val EMAIL_LOGIN_EMAIL: String = "auth.emailLogin.emailField"
    const val EMAIL_LOGIN_PASSWORD: String = "auth.emailLogin.passwordField"
    const val EMAIL_LOGIN_SIGN_UP: String = "auth.emailLogin.signUpButton"

    const val REGISTER_ENTRY_EMAIL: String = "auth.registerEntry.emailButton"
    const val REGISTER_ENTRY_SIGN_IN: String = "auth.registerEntry.signInButton"
    const val REGISTER_ENTRY_AGREEMENT: String = "auth.registerEntry.agreementText"

    const val EMAIL_REGISTER_EMAIL: String = "auth.emailRegister.emailField"
    const val EMAIL_REGISTER_CODE: String = "auth.emailRegister.codeField"
    const val EMAIL_REGISTER_SEND: String = "auth.emailRegister.sendButton"
    const val EMAIL_REGISTER_SUBMIT: String = "auth.emailRegister.submitButton"

    const val SET_PASSWORD_FIELD: String = "auth.setPassword.passwordField"
    const val SET_PASSWORD_RULE_LENGTH: String = "auth.setPassword.lengthRule"
    const val SET_PASSWORD_RULE_CHARACTERS: String = "auth.setPassword.charactersRule"
    const val SET_PASSWORD_SUBMIT: String = "auth.setPassword.submitButton"

    const val PROFILE_AVATAR: String = "auth.profileSetup.avatarButton"
    const val PROFILE_USERNAME: String = "auth.profileSetup.usernameField"
    const val PROFILE_REFRESH: String = "auth.profileSetup.refreshButton"
    const val PROFILE_CONTINUE: String = "auth.profileSetup.continueButton"
    const val PROFILE_SKIP: String = "auth.profileSetup.skipButton"
    const val CROP_DONE: String = "auth.avatarCrop.doneButton"

    const val EMAIL_LOGIN_PHONE: String = "auth.emailLogin.phoneButton"
    const val EMAIL_LOGIN_FORGOT: String = "auth.emailLogin.forgotButton"

    const val PHONE_LOGIN_DIAL_CODE: String = "auth.phoneLogin.dialCodeButton"
    const val PHONE_LOGIN_PHONE: String = "auth.phoneLogin.phoneField"
    const val PHONE_LOGIN_PASSWORD: String = "auth.phoneLogin.passwordField"
    const val PHONE_LOGIN_SUBMIT: String = "auth.phoneLogin.submitButton"
    const val PHONE_LOGIN_FORGOT: String = "auth.phoneLogin.forgotButton"

    const val AREA_SEARCH: String = "auth.areaPicker.searchField"
    const val AREA_LIST: String = "auth.areaPicker.list"
    private const val AREA_ROW_PREFIX = "auth.areaPicker.row"
    private const val AREA_GROUP_PREFIX = "auth.areaPicker.group"
    private const val AREA_INDEX_PREFIX = "auth.areaPicker.index"

    /** 同一个区号可能有好几行，所以按两位国家代码区分。 */
    fun areaRow(countryCode: String): String = "$AREA_ROW_PREFIX$countryCode"
    fun areaGroup(initial: Char): String = "$AREA_GROUP_PREFIX$initial"
    fun areaIndex(initial: Char): String = "$AREA_INDEX_PREFIX$initial"

    const val RESET_EMAIL: String = "auth.resetPassword.emailField"
    const val RESET_DIAL_CODE: String = "auth.resetPassword.dialCodeButton"
    const val RESET_PHONE: String = "auth.resetPassword.phoneField"
    const val RESET_CODE: String = "auth.resetPassword.codeField"
    const val RESET_SEND: String = "auth.resetPassword.sendButton"
    const val RESET_SUBMIT: String = "auth.resetPassword.submitButton"
    const val RESET_SWITCH: String = "auth.resetPassword.switchButton"

    const val EMAIL_LOGIN_GOOGLE: String = "auth.emailLogin.googleButton"
    const val REGISTER_ENTRY_GOOGLE: String = "auth.registerEntry.googleButton"

    const val EMAIL_LOGIN_SUBMIT: String = "auth.emailLogin.submitButton"
}
