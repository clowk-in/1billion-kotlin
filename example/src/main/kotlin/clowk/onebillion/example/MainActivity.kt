package clowk.onebillion.example

import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import clowk.onebillion.push.OneBillionPush
import clowk.onebillion.push.PushException
import kotlinx.coroutines.launch

/** The smallest app with push: a button, the device, the last push and the last tap. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val button = Button(this).apply { text = "Register" }
        val status = TextView(this).apply { text = "ready" }
        val received = TextView(this)
        val tapped = TextView(this)

        val screen = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
        }

        listOf(button, status, received, tapped).forEach(screen::addView)
        setContentView(screen)

        OneBillionPush.onReceived = { push -> received.text = "received ${push.title} ${push.body} ${push.data}" }
        OneBillionPush.onTapped = { push -> tapped.text = "tapped ${push.title} ${push.body} ${push.data}" }

        button.setOnClickListener {
            lifecycleScope.launch {
                status.text = try {
                    // Here an app sends the device to its backend.
                    OneBillionPush.register()?.let { "device ${it.token}" } ?: "denied"
                } catch (error: PushException) {
                    "error ${error.message}"
                }
            }
        }
    }
}
