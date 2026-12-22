package clowk.onebillion.push

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.Activity
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.startup.Initializer
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.lang.ref.WeakReference
import kotlin.coroutines.resume

/**
 * Push for an Android app: the permission, the token of the device, and the pushes.
 *
 * It starts by itself with the app. It never talks to 1billion: your app gives the [Device] to your backend,
 * which has the API key. The listeners run on the main thread; set them there too.
 */
public object OneBillionPush {
    /** The device, each time that Google gives a token. A token can change: send it to your backend again. */
    public var onDevice: ((Device) -> Unit)?
        get() = devices.listener
        set(value) { devices.listener = value }

    /** A push that arrived with the app open. */
    public var onReceived: ((PushNotification) -> Unit)?
        get() = received.listener
        set(value) { received.listener = value }

    /** A tap on a push, also the one that opened the app. */
    public var onTapped: ((PushNotification) -> Unit)?
        get() = tapped.listener
        set(value) { tapped.listener = value }

    /** If Android shows a push that arrives with the app open. */
    public var foreground: Boolean = true

    internal const val CHANNEL = "onebillion_push"

    internal val devices = Mailbox<Device>()
    internal val received = Mailbox<PushNotification>()
    internal val tapped = Mailbox<PushNotification>()

    private lateinit var app: Application
    private var activity = WeakReference<Activity>(null)

    /** A file, and not a preference: a backup would take the answer to a new phone, where nobody asked. */
    private val asked get() = File(app.noBackupFilesDir, "onebillion_push_asked")

    public fun permission(): Permission = when {
        NotificationManagerCompat.from(app).areNotificationsEnabled() -> Permission.GRANTED
        needsQuestion() && !asked.exists() -> Permission.PROMPT
        else -> Permission.DENIED
    }

    /**
     * Asks the person. Before Android 13 there is no question, and a push is allowed from the start. Android
     * asks two times at most: after that, it gives the same answer.
     */
    public suspend fun requestPermission(): Permission = withContext(Dispatchers.Main) {
        if (needsQuestion()) ask()

        permission()
    }

    /**
     * Asks for the permission when it is not there, and gives the device. It is `null` when the person said no,
     * which is an answer and not an error.
     *
     * Call it at each start of the app too, when the permission is `GRANTED`: it asks nothing then, and the token
     * can be another one.
     */
    public suspend fun register(): Device? = withContext(Dispatchers.Main) {
        if (requestPermission() != Permission.GRANTED) return@withContext null

        val device = Device(google { FirebaseMessaging.getInstance().token.await() })
        devices.put(device)

        device
    }

    /** The sign-out: this device stops to receive. Remove its token in your backend too. */
    public suspend fun unregister() {
        google { FirebaseMessaging.getInstance().deleteToken().await() }
    }

    internal fun start(application: Application) {
        app = application

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = app.getString(R.string.onebillion_push_channel)
            val channel = NotificationChannel(CHANNEL, name, NotificationManager.IMPORTANCE_HIGH)

            app.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }

        app.registerActivityLifecycleCallbacks(Activities)
    }

    private fun needsQuestion() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(app, POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    private suspend fun ask() {
        val screen = activity.get() as? ComponentActivity
            ?: throw PushException("there is no open activity that can ask for the permission")

        suspendCancellableCoroutine { continuation ->
            val question = screen.activityResultRegistry.register("onebillion_push", ActivityResultContracts.RequestPermission()) {
                asked.createNewFile()
                continuation.resume(Unit)
            }

            continuation.invokeOnCancellation { question.unregister() }
            question.launch(POST_NOTIFICATIONS)
        }
    }

    private suspend fun <T> google(call: suspend () -> T): T = try {
        call()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        throw PushException(error.message ?: error.toString(), error)
    }

    private fun opened(intent: Intent?) {
        Extras.push(intent?.extras)?.let(tapped::put)
    }

    private object Activities : Application.ActivityLifecycleCallbacks {
        override fun onActivityCreated(activity: Activity, state: Bundle?) {
            OneBillionPush.activity = WeakReference(activity)

            if (activity is ComponentActivity) activity.addOnNewIntentListener(::opened)

            val again = activity.intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0

            // A rotation, or the list of recent apps, gives the same intent one more time.
            if (state == null && !again) opened(activity.intent)
        }

        override fun onActivityResumed(activity: Activity) {
            OneBillionPush.activity = WeakReference(activity)
        }

        override fun onActivityStarted(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivityStopped(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }
}

/** Runs before the first activity, so that the tap that opened the app is not lost. */
internal class PushInitializer : Initializer<Unit> {
    override fun create(context: Context) = OneBillionPush.start(context.applicationContext as Application)

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}
