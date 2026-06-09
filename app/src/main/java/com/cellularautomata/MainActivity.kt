package com.cellularautomata

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.SeekBar
import androidx.appcompat.app.AppCompatActivity
import com.cellularautomata.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    // -----------------------------------------------------------------------
    // Simulation loop
    // -----------------------------------------------------------------------
    private val handler   = Handler(Looper.getMainLooper())
    private var running   = false

    /** Interval range: 1000 ms (slow) → 50 ms (fast). SeekBar 0..100. */
    private var intervalMs: Long = 150L

    private val stepRunnable: Runnable = object : Runnable {
        override fun run() {
            binding.cellView.step()
            updateStats()
            if (running) handler.postDelayed(this, intervalMs)
        }
    }

    // -----------------------------------------------------------------------
    // Lifecycle
    // -----------------------------------------------------------------------
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupControls()
        updateStats()
    }

    override fun onPause() {
        super.onPause()
        stopSimulation()
    }

    // -----------------------------------------------------------------------
    // UI wiring
    // -----------------------------------------------------------------------
    private fun setupControls() {
        // Play / Pause
        binding.btnPlayPause.setOnClickListener {
            if (running) stopSimulation() else startSimulation()
        }

        // Single step
        binding.btnStep.setOnClickListener {
            stopSimulation()
            binding.cellView.step()
            updateStats()
        }

        // Reset — random fill
        binding.btnRandom.setOnClickListener {
            stopSimulation()
            binding.cellView.randomise()
            updateStats()
        }

        // Clear
        binding.btnClear.setOnClickListener {
            stopSimulation()
            binding.cellView.clear()
            updateStats()
        }

        // Speed slider: progress 0 = slow (1000 ms), 100 = fast (50 ms)
        binding.seekSpeed.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                intervalMs = (1000L - progress * 9.5f).toLong().coerceAtLeast(50L)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })
        binding.seekSpeed.progress = 90   // default: fairly fast
    }

    private fun startSimulation() {
        if (running) return
        running = true
        binding.btnPlayPause.text = getString(R.string.pause)
        handler.post(stepRunnable)
    }

    private fun stopSimulation() {
        if (!running) return
        running = false
        binding.btnPlayPause.text = getString(R.string.play)
        handler.removeCallbacks(stepRunnable)
    }

    private fun updateStats() {
        binding.tvGeneration.text = getString(R.string.generation_fmt, binding.cellView.generation)
    }
}
