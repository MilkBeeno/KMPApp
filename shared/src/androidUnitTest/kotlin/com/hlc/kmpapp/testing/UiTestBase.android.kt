package com.hlc.kmpapp.testing

import android.content.ComponentName
import android.content.ContentProvider
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.test.core.app.ApplicationProvider
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Android 的界面测试用 Robolectric 在 JVM 上跑，不需要模拟器。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [ROBOLECTRIC_SDK])
actual abstract class UiTestBase {
    @Before
    fun prepareAndroidEnvironment() {
        // runComposeUiTest 要启动 ComponentActivity；库模块的清单里没有声明它，这里向 Robolectric 登记。
        val context = ApplicationProvider.getApplicationContext<Context>()
        shadowOf(context.packageManager).addActivityIfNotPresent(
            ComponentName(context.packageName, ComponentActivity::class.java.name),
        )
        // Compose 资源库靠一个 ContentProvider 拿到 Context 再读字符串；真机上由系统启动它，
        // Robolectric 的单元测试里不会，这里手动启动。类是库内部的，只能按名字取。
        @Suppress("UNCHECKED_CAST")
        val provider = Class.forName(RESOURCES_CONTEXT_PROVIDER) as Class<ContentProvider>
        Robolectric.setupContentProvider(provider)
    }
}

private const val ROBOLECTRIC_SDK = 35
private const val RESOURCES_CONTEXT_PROVIDER = "org.jetbrains.compose.resources.AndroidContextProvider"
