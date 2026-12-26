package com.example.core

import android.net.Uri

sealed interface DeepLinkTarget {
    data class Card(val uuid: String) : DeepLinkTarget
    data class Invite(val uuid: String) : DeepLinkTarget
    data class Route(val route: String) : DeepLinkTarget
}

object DeepLinkParser {
    private const val ALLOWED_HOST = "neuronetworks.app"
    private val ALLOWED_ROUTES = setOf("dashboard", "vault", "alerts", "ai_studio", "my_cards", "card_view", "pricing", "settings")

    fun parse(uri: Uri?): DeepLinkTarget? {
        if (uri == null) return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        val host = uri.host?.lowercase() ?: return null
        if (host != ALLOWED_HOST && host != "www.$ALLOWED_HOST") return null

        val segments = uri.pathSegments
        if (segments.size >= 2) {
            val id = segments[1].trim()
            if (isValidUUID(id)) {
                return when (segments[0].lowercase()) {
                    "card" -> DeepLinkTarget.Card(id)
                    "invite" -> DeepLinkTarget.Invite(id)
                    else -> null
                }
            }
        }
        return null
    }

    fun parseRouteExtra(route: String?): DeepLinkTarget.Route? {
        val clean = route?.trim()?.lowercase() ?: return null
        return if (clean in ALLOWED_ROUTES) DeepLinkTarget.Route(clean) else null
    }
}
