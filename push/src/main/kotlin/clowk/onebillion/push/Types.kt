package clowk.onebillion.push

import android.os.Bundle

/** What the person decided about notifications. */
public enum class Permission {
    GRANTED,
    DENIED,

    /** Nobody asked yet. */
    PROMPT,
}

/** The device, as your backend registers it: `POST /push/devices` takes these fields and a `user_id`. */
public data class Device(
    val token: String,
    val platform: String = "android",

    /** Always false: only Apple has another server for a development build. */
    val sandbox: Boolean = false,
)

/** A push, as `POST /push` got it. */
public data class PushNotification(
    val title: String,
    val body: String,
    val data: Map<String, String>,
)

/** There is no token. The message says why: no network, no Google Play services or no Firebase in the app. */
public class PushException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Keeps the events until somebody listens: a tap can open the app before its first screen is ready. */
internal class Mailbox<Event> {
    private val kept = mutableListOf<Event>()

    var listener: ((Event) -> Unit)? = null
        set(value) {
            field = value

            if (value == null) return

            val events = kept.toList()
            kept.clear()

            events.forEach(value)
        }

    fun put(event: Event) {
        val listener = listener

        if (listener == null) {
            kept += event

            return
        }

        listener(event)
    }
}

/**
 * Google does not put the title and the body in the tap of a push that it showed by itself. So [PushService]
 * copies them to these keys first, and Google gives them back.
 */
internal object Extras {
    const val TITLE = "onebillion.title"
    const val BODY = "onebillion.body"
    const val MESSAGE_ID = "google.message_id"

    private val google = setOf("from", "message_type", "collapse_key")
    private val prefixes = listOf("google.", "gcm.", "onebillion.")

    fun copyText(extras: Bundle) {
        extras.getString("gcm.n.title")?.let { extras.putString(TITLE, it) }
        extras.getString("gcm.n.body")?.let { extras.putString(BODY, it) }
    }

    /** `null` when these are not the extras of a push. */
    fun push(extras: Bundle?): PushNotification? {
        if (extras?.getString(MESSAGE_ID) == null) return null

        return PushNotification(
            title = extras.getString(TITLE).orEmpty(),
            body = extras.getString(BODY).orEmpty(),
            data = data(extras.keySet().associateWith { @Suppress("DEPRECATION") (extras.get(it) as? String) }),
        )
    }

    fun data(all: Map<String, String?>): Map<String, String> = buildMap {
        for ((key, value) in all) {
            if (value != null && key !in google && prefixes.none(key::startsWith)) put(key, value)
        }
    }
}
