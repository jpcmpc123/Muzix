package com.maxrave.simpmusic.expect

import kotlinx.coroutines.flow.Flow

/**
 * Returns `true` when the device currently has a validated internet connection.
 */
expect fun isNetworkOnline(): Boolean

/**
 * Emits whether the device currently has a validated internet connection whenever network
 * state changes. Starts with the current connectivity status.
 */
expect fun observeNetworkOnline(): Flow<Boolean>
