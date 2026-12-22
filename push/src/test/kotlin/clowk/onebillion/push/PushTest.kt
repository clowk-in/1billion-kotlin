package clowk.onebillion.push

import android.app.NotificationManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.google.firebase.messaging.RemoteMessage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import org.robolectric.Shadows.shadowOf

private val BILL = PushNotification("Conta de luz", "Vence amanhã", mapOf("bill_id" to "b_1"))

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24, 36])
class PushTest {
    private val app = RuntimeEnvironment.getApplication()

    @Before
    fun start() = OneBillionPush.start(app)

    @After
    fun stop() {
        OneBillionPush.onReceived = null
        OneBillionPush.onTapped = null
        OneBillionPush.foreground = true
    }

    /** What Google sends to the phone for a push of 1billion. */
    private fun fromGoogle(id: String) = Bundle().apply {
        putString("google.message_id", id)
        putString("gcm.n.e", "1")
        putString("gcm.n.title", BILL.title)
        putString("gcm.n.body", BILL.body)
        putString("gcm.n.tag", "bill")
        putString("from", "123")
        putString("bill_id", "b_1")
    }

    @Test
    fun `a push has only the data of the app`() {
        val extras = fromGoogle("m1")
        Extras.copyText(extras)

        assertEquals(BILL, Extras.push(extras))
        assertNull(Extras.push(Bundle().apply { putString("bill_id", "b_1") }))
        assertNull(Extras.push(null))
    }

    @Test
    fun `the tap that opened the app waits for its listener`() {
        val extras = fromGoogle("m2")
        Extras.copyText(extras)

        Robolectric.buildActivity(ComponentActivity::class.java, Intent().putExtras(extras)).create()

        val taps = mutableListOf<PushNotification>()
        OneBillionPush.onTapped = taps::add

        assertEquals(listOf(BILL), taps)
    }

    @Test
    fun `a tap with the app open comes one time, also after a rotation`() {
        val extras = fromGoogle("m3")
        Extras.copyText(extras)

        val taps = mutableListOf<PushNotification>()
        OneBillionPush.onTapped = taps::add

        val screen = Robolectric.buildActivity(ComponentActivity::class.java, Intent()).create().start().resume()

        assertEquals(emptyList<PushNotification>(), taps)

        screen.newIntent(Intent().putExtras(extras))
        screen.recreate()

        assertEquals(listOf(BILL), taps)
    }

    @Test
    fun `the list of recent apps does not repeat a tap`() {
        val extras = fromGoogle("m4")
        val intent = Intent().putExtras(extras).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)

        val taps = mutableListOf<PushNotification>()
        OneBillionPush.onTapped = taps::add
        Robolectric.buildActivity(ComponentActivity::class.java, intent).create()

        assertEquals(emptyList<PushNotification>(), taps)
    }

    @Test
    @Config(sdk = [36])
    fun `nobody asked, then a no is denied`() {
        shadowOf(app.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(false)

        assertEquals(Permission.PROMPT, OneBillionPush.permission())

        app.noBackupFilesDir.resolve("onebillion_push_asked").createNewFile()

        assertEquals(Permission.DENIED, OneBillionPush.permission())

        shadowOf(app.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(true)

        assertEquals(Permission.GRANTED, OneBillionPush.permission())
    }

    @Test
    fun `a push with the app open is given, and not shown when the app does not want it`() {
        val shown = shadowOf(app.getSystemService(NotificationManager::class.java))
        val service = Robolectric.buildService(PushService::class.java).create().get()
        val pushes = mutableListOf<PushNotification>()

        OneBillionPush.onReceived = pushes::add
        OneBillionPush.foreground = false
        service.onMessageReceived(RemoteMessage(fromGoogle("m5")))
        ShadowLooper.idleMainLooper()

        assertEquals(listOf(BILL), pushes)
        assertEquals(0, shown.size())
    }
}
