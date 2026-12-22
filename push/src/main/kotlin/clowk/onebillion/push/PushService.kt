package clowk.onebillion.push

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

private const val ICON = "com.google.firebase.messaging.default_notification_icon"

/** With the app closed, Google shows the push. With the app open, Google gives it here. */
internal class PushService : FirebaseMessagingService() {
    private val main = Handler(Looper.getMainLooper())

    override fun handleIntent(intent: Intent) {
        intent.extras?.let { extras ->
            Extras.copyText(extras)
            intent.putExtras(extras)
        }

        super.handleIntent(intent)
    }

    @Deprecated("Google has a new way with an installation id. Our server sends to the token.")
    override fun onNewToken(token: String) {
        main.post { OneBillionPush.devices.put(Device(token)) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val notification = message.notification ?: return
        val push = PushNotification(notification.title.orEmpty(), notification.body.orEmpty(), Extras.data(message.data))

        main.post {
            OneBillionPush.received.put(push)

            if (OneBillionPush.foreground) show(push, message)
        }
    }

    /** `register` asked for the permission. With no permission, Android shows nothing. */
    @SuppressLint("MissingPermission")
    private fun show(push: PushNotification, message: RemoteMessage) {
        val id = message.messageId ?: return
        val open = packageManager.getLaunchIntentForPackage(packageName) ?: return

        open.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        open.putExtra(Extras.MESSAGE_ID, id)
        open.putExtra(Extras.TITLE, push.title)
        open.putExtra(Extras.BODY, push.body)
        push.data.forEach { (key, value) -> open.putExtra(key, value) }

        val tap = PendingIntent.getActivity(this, id.hashCode(), open, PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE)

        val notification = NotificationCompat.Builder(this, OneBillionPush.CHANNEL)
            .setSmallIcon(icon())
            .setContentTitle(push.title)
            .setContentText(push.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(push.body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setNumber(message.notification?.notificationCount ?: 0)
            .setAutoCancel(true)
            .setContentIntent(tap)
            .build()

        // The tag and the 0 are what Google uses too, so a push replaces the one before it in both cases.
        NotificationManagerCompat.from(this).notify(message.notification?.tag ?: id, 0, notification)
    }

    private fun icon(): Int {
        val info = packageManager.getApplicationInfo(packageName, PackageManager.GET_META_DATA)
        val chosen = info.metaData?.getInt(ICON) ?: 0

        return if (chosen != 0) chosen else info.icon.takeIf { it != 0 } ?: android.R.drawable.ic_dialog_info
    }
}
