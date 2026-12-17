package com.example

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class CrashActivity : Activity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    val crashText =
      intent.getStringExtra(EXTRA_CRASH_TEXT)
        ?: "Không có thông tin chi tiết về lỗi."

    val dp = { value: Int ->
      TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics,
      ).toInt()
    }

    val root =
      LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(Color.parseColor("#0B1424"))
        setPadding(dp(20), dp(48), dp(20), dp(24))
      }

    val titleView =
      TextView(this).apply {
        text = "PriStore gặp sự cố bất ngờ"
        setTextColor(Color.WHITE)
        textSize = 20f
        setTypeface(typeface, Typeface.BOLD)
      }
    root.addView(titleView)

    val subtitleView =
      TextView(this).apply {
        text = "Hãy nhấn \"Sao chép chi tiết lỗi\" và gửi đoạn mã bên dưới để khắc phục chính xác."
        setTextColor(Color.parseColor("#AAB8D0"))
        textSize = 14f
        setPadding(0, dp(8), 0, dp(16))
      }
    root.addView(subtitleView)

    val scroll =
      ScrollView(this).apply {
        layoutParams = LinearLayout.LayoutParams(
          LinearLayout.LayoutParams.MATCH_PARENT,
          0,
          1f,
        )
        setBackgroundColor(Color.parseColor("#141E33"))
        setPadding(dp(12), dp(12), dp(12), dp(12))
      }

    val traceView =
      TextView(this).apply {
        text = crashText
        setTextColor(Color.parseColor("#E8F0FF"))
        textSize = 11.5f
        typeface = Typeface.MONOSPACE
        setTextIsSelectable(true)
      }
    scroll.addView(traceView)
    root.addView(scroll)

    val buttonRow =
      LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.END
        setPadding(0, dp(16), 0, 0)
      }

    val copyBtn =
      Button(this).apply {
        text = "Sao chép chi tiết lỗi"
        setOnClickListener {
          val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
          cm?.setPrimaryClip(ClipData.newPlainText("PriStore Crash", crashText))
          Toast.makeText(this@CrashActivity, "Đã sao chép thông tin lỗi", Toast.LENGTH_SHORT).show()
        }
      }
    buttonRow.addView(copyBtn)

    val restartBtn =
      Button(this).apply {
        text = "Mở lại PriStore"
        setOnClickListener {
          val launchIntent =
            Intent(this@CrashActivity, MainActivity::class.java).apply {
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
          startActivity(launchIntent)
          finish()
        }
      }
    buttonRow.addView(restartBtn)

    root.addView(buttonRow)
    setContentView(root)
  }

  companion object {
    const val EXTRA_CRASH_TEXT = "extra_crash_text"
  }
}
