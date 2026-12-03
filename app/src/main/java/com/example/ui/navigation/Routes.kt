package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
    @Serializable
    data object Auth : AppRoute

    @Serializable
    data object Dashboard : AppRoute

    @Serializable
    data object Bookings : AppRoute

    @Serializable
    data object Operations : AppRoute

    @Serializable
    data object Finance : AppRoute

    @Serializable
    data object More : AppRoute

    @Serializable
    data class ResidenceDetail(val accommodationId: String) : AppRoute

    @Serializable
    data class ClientProfile(val clientId: String) : AppRoute

    @Serializable
    data object GuestPortal : AppRoute
}
