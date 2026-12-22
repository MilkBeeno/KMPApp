package com.hlc.kmpapp

import android.content.Context
import com.hlc.kmpapp.core.storage.platformStores

private var instance: AppContainer? = null

/** 进程内唯一的一份，Activity 重建时复用。只在主线程调用。 */
public fun appContainer(context: Context): AppContainer =
    instance ?: AppContainer(platformStores(context)).also { instance = it }
