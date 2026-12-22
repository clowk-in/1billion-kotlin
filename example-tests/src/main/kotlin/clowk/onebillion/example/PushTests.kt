package clowk.onebillion.example

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assert.assertNotNull
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import java.util.regex.Pattern

/**
 * The whole way in an emulator. scripts/emulator.sh runs it, and sends a push each 4 seconds with adb. The
 * argument `app` is another app with the same texts (the example of 1billion-tauri).
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class PushTests {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val phone = UiDevice.getInstance(instrumentation)
    private val app = InstrumentationRegistry.getArguments().getString("app") ?: "clowk.onebillion.example"

    /** Android asks one more time after a no, so the next test can say yes. */
    @Test
    fun test0ANoIsAnAnswer() {
        launch()
        find(Pattern.compile("Register", Pattern.CASE_INSENSITIVE)).click()

        // Before Android 13 there is no question.
        val no = phone.wait(Until.findObject(By.res(Pattern.compile(".*:id/permission_deny_button"))), 10_000) ?: return

        no.click()
        find("denied")
    }

    /** With no real Firebase project, Google gives no token: the app shows the error, and does not stop. */
    @Test
    fun test1RegisterAsksAndAnswers() {
        val real = InstrumentationRegistry.getArguments().getString("firebase") == "real"

        launch()
        find(Pattern.compile("Register", Pattern.CASE_INSENSITIVE)).click()

        phone.wait(Until.findObject(By.res(Pattern.compile(".*:id/permission_allow_button"))), 10_000)?.click()

        find(if (real) "device " else "error ")
    }

    @Test
    fun test2APushWithTheAppOpen() {
        launch()
        find("received Conta de luz Vence")

        tapThePush()
        find("tapped Conta de luz Vence")
    }

    @Test
    fun test3ATapWithTheAppInTheBackground() {
        launch()
        find("received")
        phone.pressHome()
        tapThePush()
        find("tapped Conta de luz Vence")
    }

    @Test
    fun test4ATapThatOpensTheApp() {
        phone.pressHome()
        phone.waitForIdle()
        phone.executeShellCommand("am kill $app")
        check(phone.executeShellCommand("pidof $app").isBlank()) { "the app is still open" }

        tapThePush()
        find("tapped Conta de luz Vence")
    }

    private fun launch() {
        val context = instrumentation.context
        val intent = context.packageManager.getLaunchIntentForPackage(app)!!

        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        assertNotNull(phone.wait(Until.findObject(By.pkg(app).depth(0)), 20_000))
    }

    private fun tapThePush() {
        phone.openNotification()

        val push = phone.wait(Until.findObject(By.text("Conta de luz")), 20_000)

        assertNotNull("no push in the list of notifications", push)
        push.click()
    }

    private fun find(text: String) = find(Pattern.compile(".*" + Pattern.quote(text) + ".*", Pattern.DOTALL))

    private fun find(text: Pattern): UiObject2 {
        val found = phone.wait(Until.findObject(By.pkg(app).text(text)), 20_000)

        if (found == null) {
            val screen = phone.findObjects(By.pkg(app)).mapNotNull { it.text }

            throw AssertionError("no \"$text\" in $screen")
        }

        println("SCREEN: ${found.text}")

        return found
    }
}
