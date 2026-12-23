package com.hlc.kmpapp

import com.hlc.kmpapp.core.storage.platformStores

/** 页面加载时创建一次。 */
public fun createAppContainer(): AppContainer = AppContainer(platformStores())
