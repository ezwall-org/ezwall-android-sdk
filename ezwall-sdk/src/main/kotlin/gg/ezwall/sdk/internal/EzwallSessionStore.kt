package gg.ezwall.sdk.internal

import gg.ezwall.sdk.EzwallListener
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

internal object EzwallSessionStore {
    private val listeners = ConcurrentHashMap<String, EzwallListener>()

    fun register(listener: EzwallListener?): String? {
        if (listener == null) return null
        val token = UUID.randomUUID().toString()
        listeners[token] = listener
        return token
    }

    fun get(token: String?): EzwallListener? = if (token == null) null else listeners[token]

    fun remove(token: String?): EzwallListener? = if (token == null) null else listeners.remove(token)
}
