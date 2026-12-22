package com.hlc.kmpapp.testing

/**
 * 界面测试的基类。界面测试写在 commonTest，三端都跑；各端需要的准备放在各自的 actual 里：
 * Android 用 Robolectric 在 JVM 上跑，iOS 与 Web 不需要额外准备。
 */
expect abstract class UiTestBase()
