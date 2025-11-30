package com.threshwallet.app.presentation.navigation

import kotlinx.serialization.Serializable

sealed class NavRoutes {
    @Serializable
    data object AuthDecision : NavRoutes()

    @Serializable
    data object PinSetup : NavRoutes()

    @Serializable
    data object PinUnlock : NavRoutes()

    @Serializable
    data object Setup : NavRoutes()

    @Serializable
    data object Wallet : NavRoutes()

    @Serializable
    data object Signing : NavRoutes()

    @Serializable
    data object Send : NavRoutes()

    @Serializable
    data object UserList : NavRoutes()
}
