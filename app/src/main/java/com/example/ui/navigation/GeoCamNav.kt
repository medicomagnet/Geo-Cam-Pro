package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object CameraRoute

@Serializable
data class PreviewRoute(val photoId: Long)

@Serializable
object HistoryRoute

@Serializable
data class DetailRoute(val photoId: Long)

@Serializable
object SettingsRoute
