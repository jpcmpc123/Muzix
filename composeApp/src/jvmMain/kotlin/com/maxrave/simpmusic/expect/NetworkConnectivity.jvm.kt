package com.maxrave.simpmusic.expect

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

actual fun isNetworkOnline(): Boolean = true

actual fun observeNetworkOnline(): Flow<Boolean> = flowOf(true)
