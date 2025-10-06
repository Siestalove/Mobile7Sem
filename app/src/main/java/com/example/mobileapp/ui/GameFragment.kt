package com.example.mobileapp.ui

import android.app.AlertDialog
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.MediaPlayer
import android.os.Bundle
import android.os.CountDownTimer
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog as AppAlertDialog
import androidx.appcompat.view.ContextThemeWrapper
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.mobileapp.R
import com.example.mobileapp.data.AppDatabase
import com.example.mobileapp.data.ScoreEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.random.Random

private const val PREFS = "game_settings"
private const val KEY_SPEED = "speed"
private const val KEY_MAX_COCKROACHES = "max_cockroaches"
private const val KEY_BONUS_INTERVAL = "bonus_interval"
private const val KEY_ROUND_DURATION = "round_duration"

class GameFragment : Fragment(), SensorEventListener {
    private var containerLayout: FrameLayout? = null
    private var scoreText: TextView? = null
    private var timerText: TextView? = null
    private var missText: TextView? = null

    private var score: Int = 0
    private var misses: Int = 0
    private var running: Boolean = false

    private var spawnIntervalMs: Long = 900
    private var maxInsects: Int = 8
    private var roundDurationSec: Int = 60
    private var bonusIntervalSec: Int = 15
    private var lastSpawnCell: Pair<Int, Int>? = null
    private val velocities: MutableMap<View, Pair<Float, Float>> = mutableMapOf()

    private var gameTimer: CountDownTimer? = null
    private var spawnRunnable: Runnable? = null
    
    private var bonusView: ImageView? = null
    private var bonusTimer: CountDownTimer? = null
    private var tiltModeActive: Boolean = false
    private var tiltModeEndTime: Long = 0
    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var gravityX: Float = 0f
    private var gravityY: Float = 0f
    private var mediaPlayer: MediaPlayer? = null
    private var lastSensorUpdate: Long = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_game, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        containerLayout = view.findViewById(R.id.gameContainer)
        scoreText = view.findViewById(R.id.textScore)
        timerText = view.findViewById(R.id.textTimer)
        missText = view.findViewById(R.id.textMiss)

        view.findViewById<View>(R.id.btnStart).setOnClickListener { startGame() }
        view.findViewById<View>(R.id.btnStop).setOnClickListener { stopGame() }

        sensorManager = requireContext().getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        
        // Check if accelerometer is available
        if (accelerometer == null) {
            android.util.Log.w("GameFragment", "Accelerometer sensor not available")
        }

        containerLayout?.setOnTouchListener { _, event ->
            if (!running) return@setOnTouchListener false
            if (event.action == MotionEvent.ACTION_DOWN) {

                val hit = containerLayout?.let { layout ->
                    (0 until layout.childCount).any { idx ->
                        val v = layout.getChildAt(idx)
                        if (v.tag == "insect") {
                            val x = event.x
                            val y = event.y
                            x >= v.x && x <= v.x + v.width && y >= v.y && y <= v.y + v.height
                        } else false
                    }
                } ?: false
                if (!hit) {
                    applyMissPenalty()
                }
            }
            false
        }
        updateUi()
    }



    private fun loadSettings() {
        val prefs = requireContext().getSharedPreferences(PREFS, 0)
        val speed = prefs.getInt(KEY_SPEED, 50) // 0..100
        maxInsects = prefs.getInt(KEY_MAX_COCKROACHES, 10).coerceAtLeast(1)
        val round = prefs.getInt(KEY_ROUND_DURATION, 180)
        roundDurationSec = max(15, round)
        bonusIntervalSec = prefs.getInt(KEY_BONUS_INTERVAL, 15).coerceAtLeast(5)

        android.util.Log.d("GameFragment", "Settings loaded - Bonus interval: $bonusIntervalSec seconds")
        spawnIntervalMs = (1000L - speed * 9L).coerceAtLeast(80L)
    }

    private fun startGame() {
        if (running) return

        val prefs = requireContext().getSharedPreferences(PREFS, 0)
        if (!prefs.getBoolean("registered", false)) {
            AlertDialog.Builder(requireContext())
                .setTitle("Требуется регистрация")
                .setMessage("Пожалуйста, зарегистрируйтесь на вкладке 'Регистрация' перед началом игры.")
                .setPositiveButton("OK", null)
                .show()
            return
        }
        loadSettings()
        running = true
        score = 0
        misses = 0
        tiltModeActive = false
        clearInsects()
        removeBonus()
        updateUi()

        gameTimer?.cancel()
        gameTimer = object : CountDownTimer(roundDurationSec * 1000L, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val sec = (millisUntilFinished / 1000L).toInt()
                timerText?.text = formatTime(sec)
                if (tiltModeActive && System.currentTimeMillis() > tiltModeEndTime) {
                    deactivateTiltMode()
                }
            }
            override fun onFinish() {
                running = false
                updateUi()
            }
        }.start()

        containerLayout?.post { scheduleSpawnLoop() }
        android.util.Log.d("GameFragment", "Game started, about to start bonus timer")
        startBonusTimer()
    }

    private fun stopGame() {
        running = false
        gameTimer?.cancel()
        gameTimer = null
        bonusTimer?.cancel()
        bonusTimer = null
        view?.removeCallbacks(spawnRunnable)
        deactivateTiltMode()
        removeBonus()

        saveScoreToDb()
        updateUi()
    }

    private fun scheduleSpawnLoop() {
        val r = Runnable {
            if (!running) return@Runnable
            maybeSpawnInsect()
            moveInsects()
            scheduleSpawnLoop()
        }
        spawnRunnable = r
        view?.postDelayed(r, spawnIntervalMs)
    }

    private fun maybeSpawnInsect() {
        val layout = containerLayout ?: return
        val current = (0 until layout.childCount).count { layout.getChildAt(it).tag == "insect" }
        if (current >= maxInsects) return

        val insect = ImageView(requireContext())
        // Randomly select one of three insect images
        val insectDrawables = listOf(
            R.drawable.ic_insect,
            R.drawable.ic_stasik,
            R.drawable.ic_cherv
        )
        val randomInsect = insectDrawables.random()
        val insectName = when (randomInsect) {
            R.drawable.ic_insect -> "ic_insect"
            R.drawable.ic_stasik -> "ic_stasik"
            R.drawable.ic_cherv -> "ic_cherv"
            else -> "unknown"
        }
        android.util.Log.d("GameFragment", "Spawning insect: $insectName")
        insect.setImageResource(randomInsect)
        insect.tag = "insect"
        val size = resources.displayMetrics.density * 48
        val lp = FrameLayout.LayoutParams(size.toInt(), size.toInt())

        val maxX = max(0, layout.width - lp.width)
        val maxY = max(0, layout.height - lp.height)

        val cols = 6
        val rows = 10
        var cell: Pair<Int, Int>
        var attempts = 0
        do {
            cell = Pair(Random.nextInt(cols), Random.nextInt(rows))
            attempts++
        } while (cell == lastSpawnCell && attempts < 5)
        lastSpawnCell = cell
        val cellW = if (cols > 0) maxX / cols else maxX
        val cellH = if (rows > 0) maxY / rows else maxY
        val startX = (cell.first * cellW).coerceIn(0, maxX)
        val startY = (cell.second * cellH).coerceIn(0, maxY)
        lp.leftMargin = startX
        lp.topMargin = startY
        layout.addView(insect, lp)
        insect.x = lp.leftMargin.toFloat()
        insect.y = lp.topMargin.toFloat()

        val density = resources.displayMetrics.density
        val base = (density * 8f).coerceAtLeast(4f)
        val vx = (Random.nextFloat() * 2f - 1f) * base * 2f
        val vy = (Random.nextFloat() * 2f - 1f) * base * 2f
        velocities[insect] = Pair(vx, vy)

        insect.setOnClickListener {
            if (!running) return@setOnClickListener
            layout.removeView(insect)
            velocities.remove(insect)
            score += 10
            saveScore()
            updateUi()
        }
    }

    private fun moveInsects() {
        val layout = containerLayout ?: return
        val w = layout.width
        val h = layout.height
        if (w == 0 || h == 0) return
        for (i in 0 until layout.childCount) {
            val v = layout.getChildAt(i)
            if (v.tag == "insect") {
                val vel = velocities[v] ?: run {
                    val density = resources.displayMetrics.density
                    val base = (density * 8f).coerceAtLeast(4f)
                    val nv = Pair((Random.nextFloat() * 2f - 1f) * base * 2f, (Random.nextFloat() * 2f - 1f) * base * 2f)
                    velocities[v] = nv
                    nv
                }
                
                var vx = vel.first
                var vy = vel.second
                
                if (tiltModeActive) {
                    // Apply tilt effect - insects roll towards the tilted direction
                    vx += gravityX * 3f
                    vy += gravityY * 3f
                }
                
                var nx = v.x + vx
                var ny = v.y + vy
                
                val minX = 0f
                val minY = 0f
                val maxX = (w - v.width).toFloat()
                val maxY = (h - v.height).toFloat()
                if (nx < minX) { nx = minX; vx = -vx }
                if (ny < minY) { ny = minY; vy = -vy }
                if (nx > maxX) { nx = maxX; vx = -vx }
                if (ny > maxY) { ny = maxY; vy = -vy }
                velocities[v] = Pair(vx, vy)
                v.animate().x(nx).y(ny).setDuration(spawnIntervalMs).start()
            }
        }
    }

    private fun applyMissPenalty() {
        misses += 1
        score = max(0, score - 2)
        updateUi()
    }

    private fun clearInsects() {
        val layout = containerLayout ?: return
        val toRemove = mutableListOf<View>()
        for (i in 0 until layout.childCount) {
            val v = layout.getChildAt(i)
            if (v.tag == "insect") toRemove.add(v)
        }
        toRemove.forEach { layout.removeView(it) }
        velocities.clear()
    }

    private fun updateUi() {
        scoreText?.text = getString(R.string.game_score_format, score)
        missText?.text = getString(R.string.game_miss_format, misses)
        val isRunning = running
        view?.findViewById<View>(R.id.btnStart)?.isVisible = !isRunning
        view?.findViewById<View>(R.id.btnStop)?.isVisible = isRunning
    }

    private fun saveScore() {
        val prefs = requireContext().getSharedPreferences(PREFS, 0)
        val name = prefs.getString("user_name", "Игрок") ?: "Игрок"

        val key = "best_" + name
        val best = prefs.getInt(key, 0)
        if (score > best) {
            prefs.edit().putInt(key, score).apply()
        }
    }

    private fun saveScoreToDb() {
        val ctx = context ?: return
        val prefs = ctx.getSharedPreferences(PREFS, 0)
        val name = prefs.getString("user_name", null) ?: return

        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                val db = AppDatabase.get(ctx)
                val userDao = db.userDao()
                val scoreDao = db.scoreDao()
                val existing = kotlin.runCatching { userDao.findByName(name) }.getOrNull()
                val userId = existing?.id ?: kotlin.run {
                    val insertedId = kotlin.runCatching { userDao.insert(com.example.mobileapp.data.UserEntity(name = name)) }.getOrNull() ?: 0L
                    if (insertedId == -1L) {
                        userDao.findByName(name)?.id ?: return@withContext
                    } else insertedId
                }
                if (userId != 0L) {
                    scoreDao.insert(ScoreEntity(userId = userId, score = score, timestamp = System.currentTimeMillis()))
                }
            }
        }
    }

    private fun startBonusTimer() {
        bonusTimer?.cancel()
        val intervalMs = bonusIntervalSec * 1000L
        android.util.Log.d("GameFragment", "Starting bonus timer with interval: $bonusIntervalSec seconds")
        bonusTimer = object : CountDownTimer(intervalMs, 1000L) {
            override fun onTick(millisUntilFinished: Long) {}
            override fun onFinish() {
                android.util.Log.d("GameFragment", "Bonus timer finished, running=$running")
                if (running) {
                    spawnBonus()
                    // Restart timer for next bonus
                    startBonusTimer()
                }
            }
        }.start()
    }

    private fun spawnBonus() {
        if (bonusView != null) {
            android.util.Log.d("GameFragment", "Bonus already exists, skipping spawn")
            return
        }
        val layout = containerLayout ?: run {
            android.util.Log.w("GameFragment", "Cannot spawn bonus: containerLayout is null")
            return
        }
        
        android.util.Log.d("GameFragment", "Spawning bonus at random position")
        val bonus = ImageView(requireContext())
        bonus.setImageResource(R.drawable.ic_bonus)
        bonus.tag = "bonus"
        val size = (resources.displayMetrics.density * 64).toInt() // Увеличен размер с 56 до 64
        val lp = FrameLayout.LayoutParams(size, size)
        
        // Добавляем отступы от краёв, чтобы бонус не появлялся за пределами
        val padding = size / 2
        val maxX = max(padding, layout.width - size - padding)
        val maxY = max(padding, layout.height - size - padding)
        
        // Генерируем позицию с учётом отступов
        val x = if (maxX > padding) Random.nextInt(padding, maxX) else padding
        val y = if (maxY > padding) Random.nextInt(padding, maxY) else padding
        
        lp.leftMargin = x
        lp.topMargin = y
        layout.addView(bonus, lp)
        bonus.x = x.toFloat()
        bonus.y = y.toFloat()
        
        android.util.Log.d("GameFragment", "Layout size: ${layout.width}x${layout.height}, Bonus size: $size")
        
        // Поднять бонус на передний план (поверх всех насекомых)
        bonus.bringToFront()
        bonus.elevation = 10f
        
        // Добавить пульсирующую анимацию для заметности
        bonus.scaleX = 0f
        bonus.scaleY = 0f
        bonus.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(300)
            .withEndAction {
                // Пульсация после появления
                bonus.animate()
                    .scaleX(1.2f)
                    .scaleY(1.2f)
                    .setDuration(500)
                    .withEndAction {
                        bonus.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(500)
                            .start()
                    }
                    .start()
            }
            .start()
        
        android.util.Log.d("GameFragment", "Bonus created at position ($x, $y), size=$size")
        
        bonus.setOnClickListener {
            android.util.Log.d("GameFragment", "Bonus clicked")
            activateTiltMode()
            removeBonus()
            // Restart timer after collecting bonus
            startBonusTimer()
        }
        
        bonusView = bonus
        
        // Auto-remove bonus after 5 seconds if not collected
        bonus.postDelayed({
            if (bonusView == bonus) {
                android.util.Log.d("GameFragment", "Bonus auto-removed after timeout")
                removeBonus()
            }
        }, 5000L)
    }

    private fun removeBonus() {
        bonusView?.let { containerLayout?.removeView(it) }
        bonusView = null
    }

    private fun activateTiltMode() {
        if (accelerometer == null) {
            android.util.Log.w("GameFragment", "Cannot activate tilt mode: accelerometer not available")
            return
        }
        tiltModeActive = true
        tiltModeEndTime = System.currentTimeMillis() + 10000L
        sensorManager?.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        playBugScream()
        // Change background color to indicate tilt mode is active
        containerLayout?.setBackgroundColor(0xFFFFE4B5.toInt()) // Light orange background
    }

    private fun deactivateTiltMode() {
        if (!tiltModeActive) return
        tiltModeActive = false
        sensorManager?.unregisterListener(this)
        stopBugScream()
        // Restore normal background color
        containerLayout?.setBackgroundColor(0xFFEEEEEE.toInt()) // Light gray background
    }

    private fun playBugScream() {
        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer.create(requireContext(), R.raw.bug_scream)
            mediaPlayer?.isLooping = true
            mediaPlayer?.setVolume(0.7f, 0.7f)
            mediaPlayer?.start()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopBugScream() {
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER && tiltModeActive) {
            val currentTime = System.currentTimeMillis()
            // Throttle sensor updates to avoid too frequent updates
            if (currentTime - lastSensorUpdate > 50) {
                // Apply low-pass filter to smooth sensor data
                val alpha = 0.8f
                gravityX = alpha * gravityX + (1 - alpha) * event.values[0]
                gravityY = alpha * gravityY + (1 - alpha) * event.values[1]
                lastSensorUpdate = currentTime
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onDestroyView() {
        super.onDestroyView()
        stopGame()
        deactivateTiltMode()
        containerLayout = null
        scoreText = null
        timerText = null
        missText = null
        sensorManager = null
        accelerometer = null
    }

    private fun formatTime(secTotal: Int): String {
        val m = secTotal / 60
        val s = secTotal % 60
        return String.format("%02d:%02d", m, s)
    }
}


