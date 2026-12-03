package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.GameManager
import com.example.game.GameState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches DASH OR DIE`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("DASH OR DIE", appName)
    }

    @Test
    fun `main activity launches without crashing`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertTrue(!activity.isFinishing)
    }

    @Test
    fun `game manager initializes and responds to tap`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val gm = GameManager(context)
        gm.init(1080, 1920, 0xFF7B2FBE.toInt(), isRainbow = false)
        assertEquals(GameState.IDLE, gm.gameState)

        gm.onTap()
        assertEquals(GameState.PLAYING, gm.gameState)
        assertTrue(gm.ball.velocityY < 0f)

        gm.update()
        assertTrue(gm.frameCount > 0L)
    }
}
