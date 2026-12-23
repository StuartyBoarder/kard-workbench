package io.github.stuartyboarder.kardworkbench.app.android

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import io.github.stuartyboarder.kardworkbench.android.api.AndroidReaderManager
import io.github.stuartyboarder.kardworkbench.android.api.androidReaderManager

class MainActivity : AppCompatActivity() {
    private val readerManager: AndroidReaderManager = androidReaderManager()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Keeps the system bar icons legible in both light and dark themes.
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        readerManager.onCreate(this)
        setContent {
            MainScreen(readerManager = readerManager)
        }
    }

    override fun onResume() {
        super.onResume()
        readerManager.onResume(this)
    }

    override fun onPause() {
        super.onPause()
        readerManager.onPause(this)
    }
}
