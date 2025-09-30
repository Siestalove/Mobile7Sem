package com.example.mobileapp.ui

import android.app.AlertDialog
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
import com.example.mobileapp.R
import com.example.mobileapp.data.AppDatabase
import com.example.mobileapp.data.ScoreEntity
import kotlin.math.max
import kotlin.random.Random

private const val PREFS = "game_settings"
private const val KEY_SPEED = "speed"
private const val KEY_MAX_COCKROACHES = "max_cockroaches"
private const val KEY_BONUS_INTERVAL = "bonus_interval"
private const val KEY_ROUND_DURATION = "round_duration"

class GameFragment : Fragment() {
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
    private var lastSpawnCell: Pair<Int, Int>? = null
    private val velocities: MutableMap<View, Pair<Float, Float>> = mutableMapOf()

    private var gameTimer: CountDownTimer? = null
    private var spawnRunnable: Runnable? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        setHasOptionsMenu(true)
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

        // Penalize taps on empty area
        containerLayout?.setOnTouchListener { _, event ->
            if (!running) return@setOnTouchListener false
            if (event.action == MotionEvent.ACTION_DOWN) {
                // Check if tap hit any insect; if not, penalty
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

    override fun onCreateOptionsMenu(menu: android.view.Menu, inflater: android.view.MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        inflater.inflate(R.menu.game_menu, menu)
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_register -> {
                // Simple hint: switch to Registration tab
                AppAlertDialog.Builder(requireContext())
                    .setTitle("Регистрация")
                    .setMessage("Перейдите на вкладку 'Регистрация' для создания нового пользователя.")
                    .setPositiveButton("OK", null)
                    .show()
                true
            }
            R.id.action_choose_user -> {
                chooseUserDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun chooseUserDialog() {
        val ctx = context ?: return
        Thread {
            val users = AppDatabase.get(ctx).userDao().getAll()
            val names = users.map { it.name }
            view?.post {
                if (!isAdded) return@post
                if (names.isEmpty()) {
                    AppAlertDialog.Builder(requireContext())
                        .setTitle("Пользователи")
                        .setMessage("Пока нет сохранённых пользователей. Зарегистрируйтесь сначала.")
                        .setPositiveButton("OK", null)
                        .show()
                } else {
                    val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, names)
                    AppAlertDialog.Builder(requireContext())
                        .setTitle("Выберите пользователя")
                        .setAdapter(adapter) { dialog, which ->
                            val name = names[which]
                            requireContext().getSharedPreferences(PREFS, 0).edit()
                                .putString("user_name", name)
                                .putBoolean("registered", true)
                                .apply()
                            dialog.dismiss()
                        }
                        .setNegativeButton("Отмена", null)
                        .show()
                }
            }
        }.start()
    }

    private fun loadSettings() {
        val prefs = requireContext().getSharedPreferences(PREFS, 0)
        val speed = prefs.getInt(KEY_SPEED, 50) // 0..100
        maxInsects = prefs.getInt(KEY_MAX_COCKROACHES, 10).coerceAtLeast(1)
        val round = prefs.getInt(KEY_ROUND_DURATION, 180)
        roundDurationSec = max(15, round)
        // Map speed (0..100) to spawn/move interval (smaller = faster updates)
        spawnIntervalMs = (1000L - speed * 9L).coerceAtLeast(80L)
    }

    private fun startGame() {
        if (running) return
        // Require registration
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
        clearInsects()
        updateUi()

        gameTimer?.cancel()
        gameTimer = object : CountDownTimer(roundDurationSec * 1000L, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val sec = (millisUntilFinished / 1000L).toInt()
                timerText?.text = formatTime(sec)
            }
            override fun onFinish() {
                running = false
                updateUi()
            }
        }.start()

        containerLayout?.post { scheduleSpawnLoop() }
    }

    private fun stopGame() {
        running = false
        gameTimer?.cancel()
        gameTimer = null
        view?.removeCallbacks(spawnRunnable)
        // Save score to DB on round end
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
        insect.setImageResource(R.drawable.ic_insect)
        insect.tag = "insect"
        val size = resources.displayMetrics.density * 48
        val lp = FrameLayout.LayoutParams(size.toInt(), size.toInt())

        val maxX = max(0, layout.width - lp.width)
        val maxY = max(0, layout.height - lp.height)
        // Choose a random grid cell, avoiding repeating the previous one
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

        // Assign random initial velocity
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
                var nx = v.x + vel.first
                var ny = v.y + vel.second
                var vx = vel.first
                var vy = vel.second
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
        // Keep best score per user in SharedPreferences as leaderboard seed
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
        // Offload to background
        Thread {
            val db = AppDatabase.get(ctx)
            val userDao = db.userDao()
            val scoreDao = db.scoreDao()
            val existing = kotlin.runCatching { userDao.findByName(name) }.getOrNull()
            val userId = existing?.id ?: kotlin.run {
                val insertedId = kotlin.runCatching { userDao.insert(com.example.mobileapp.data.UserEntity(name = name)) }.getOrNull() ?: 0L
                if (insertedId == -1L) {
                    userDao.findByName(name)?.id ?: return@Thread
                } else insertedId
            }
            if (userId != 0L) {
                scoreDao.insert(ScoreEntity(userId = userId, score = score, timestamp = System.currentTimeMillis()))
            }
        }.start()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        stopGame()
        containerLayout = null
        scoreText = null
        timerText = null
        missText = null
    }

    private fun formatTime(secTotal: Int): String {
        val m = secTotal / 60
        val s = secTotal % 60
        return String.format("%02d:%02d", m, s)
    }
}


