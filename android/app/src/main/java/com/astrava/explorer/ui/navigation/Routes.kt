package com.astrava.explorer.ui.navigation

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val AUTH = "auth"
    const val PERMISSIONS = "permissions"
    const val HOME = "home"
    const val AR_EXPLORER = "ar_explorer"
    const val SPACE_3D = "space_3d"
    const val SOLAR_SYSTEM = "solar_system"
    const val AI_ASSISTANT = "ai_assistant"
    const val DISCOVER = "discover"
    const val FAVORITES = "favorites"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"
    const val OBJECT_DETAILS = "object_details/{objectId}"

    fun objectDetails(objectId: String): String = "object_details/$objectId"
    fun aiWithContext(objectId: String): String = "ai_assistant?context=$objectId"
    const val AI_WITH_QUERY = "ai_assistant?context={context}"
}
