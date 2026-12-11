package com.smaliscope.x

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import java.util.zip.ZipInputStream

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private lateinit var prefs: android.content.SharedPreferences
    private var selectedColor = 0xFF080D18.toInt()
    private val themes = listOf(
        "Cyber Blue" to 0xFF080D18.toInt(), "Violet" to 0xFF160D27.toInt(),
        "Matrix" to 0xFF071A12.toInt(), "Crimson" to 0xFF1D0A10.toInt(),
        "Graphite" to 0xFF171B22.toInt(), "Midnight" to 0xFF090F25.toInt()
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("appearance", MODE_PRIVATE)
        selectedColor = prefs.getInt("color", themes[0].second)
        buildScreen()
        prefs.getString("wallpaper", null)?.let { applyWallpaper(Uri.parse(it)) }
    }

    private fun buildScreen() {
        val frame = FrameLayout(this)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(24))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(selectedColor, Color.rgb(10, 20, 39)))
        }
        val scroll = ScrollView(this).apply { addView(root) }
        frame.addView(scroll)
        setContentView(frame)

        text("SMALI SCOPE  X", 26, Color.WHITE, true).also { root.addView(it) }
        text("ANDROID PACKAGE INTELLIGENCE", 11, 0xFF00E5FF.toInt(), true).also { root.addView(it, lp(bottom = 18)) }
        val summary = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        summary.addView(statCard("APK / DEX", "Analyzer"), LinearLayout.LayoutParams(0, dp(82), 1f))
        summary.addView(space(10), LinearLayout.LayoutParams(dp(10), 1))
        summary.addView(statCard("SMART SCAN", "Local mode"), LinearLayout.LayoutParams(0, dp(82), 1f))
        root.addView(summary, lp(bottom = 18))

        section("01  •  PACKAGE ANALYSIS")
        actionButton("SELECT APK FILE", 0xFF00CFE8.toInt()) { pickApk() }.also { root.addView(it, lp(bottom = 10)) }
        status = text("No package selected. Choose an APK to inspect its archive and DEX headers.", 13, 0xFFB8C7D9.toInt())
        status.setPadding(dp(14), dp(14), dp(14), dp(14))
        status.background = panel()
        root.addView(status, lp(bottom = 18))

        section("02  •  APPEARANCE STUDIO")
        text("Choose a persistent interface background", 13, 0xFFB8C7D9.toInt()).also { root.addView(it, lp(bottom = 10)) }
        themes.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEach { (name, color) ->
                val b = actionButton("●  $name", color) {
                    selectedColor = color
                    prefs.edit().putInt("color", color).apply()
                    root.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(color, Color.rgb(10,20,39)))
                    Toast.makeText(this, "$name applied", Toast.LENGTH_SHORT).show()
                }
                row.addView(b, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(8) })
            }
            root.addView(row, lp(bottom = 8))
        }
        actionButton("CHOOSE PHOTO BACKGROUND", 0xFF263A58.toInt()) { pickWallpaper() }.also { root.addView(it, lp(bottom = 8, top = 4)) }
        actionButton("RESET BACKGROUND", 0xFF26303D.toInt()) {
            prefs.edit().remove("wallpaper").putInt("color", themes[0].second).apply()
            selectedColor = themes[0].second
            root.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(selectedColor, Color.rgb(10,20,39)))
            Toast.makeText(this, "Default appearance restored", Toast.LENGTH_SHORT).show()
        }.also { root.addView(it, lp(bottom = 18)) }

        section("03  •  ANALYSIS MODULES")
        listOf("DEX archive and header inspection", "DEX strings keyword indicators", "Multi-DEX discovery", "APK entry inventory", "Export-ready scan summary").forEach {
            val line = text("✓  $it", 13, 0xFFD4E2F2.toInt())
            line.setPadding(dp(12), dp(10), dp(12), dp(10)); root.addView(line)
        }
        text("SmaliScope X  •  Build 1.0", 11, 0xFF71849D.toInt()).also { it.gravity = Gravity.CENTER; root.addView(it, lp(top = 22)) }
    }

    private fun pickApk() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "application/vnd.android.package-archive" }
        startActivityForResult(i, 10)
    }
    private fun pickWallpaper() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "image/*" }
        startActivityForResult(i, 11)
    }
    @Deprecated("Using the platform document picker for compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        if (requestCode == 10) inspectApk(uri)
        if (requestCode == 11) {
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                prefs.edit().putString("wallpaper", uri.toString()).apply()
                applyWallpaper(uri)
            } catch (_: Exception) { Toast.makeText(this, "Could not apply this image", Toast.LENGTH_LONG).show() }
        }
    }

    private fun inspectApk(uri: Uri) {
        status.text = "Inspecting package…"
        Thread {
            val report = try {
                var entries = 0; val dex = mutableListOf<String>(); val findings = linkedSetOf<String>()
                val needles = listOf("subscription", "purchase", "billing", "premium", "trial", "inapp", "license", "checkout")
                contentResolver.openInputStream(uri)?.use { input ->
                    ZipInputStream(input).use { zip ->
                        var entry = zip.nextEntry
                        while (entry != null) {
                            entries++
                            if (!entry.isDirectory && entry.name.matches(Regex("classes([0-9]+)?\\.dex"))) {
                                val bytes = zip.readBytes(); dex.add(entry.name)
                                if (bytes.size >= 112 && bytes.copyOfRange(0, 4).toString(Charsets.US_ASCII) == "dex\n") {
                                    val classes = u32(bytes, 96); val methods = u32(bytes, 88)
                                    findings.add("${entry.name}: $classes class definitions, $methods method IDs")
                                }
                                val raw = String(bytes, Charsets.ISO_8859_1).lowercase()
                                needles.filterTo(findings) { raw.contains(it) }
                            }
                            zip.closeEntry(); entry = zip.nextEntry
                        }
                    }
                } ?: error("Unable to open selected file")
                buildString {
                    append("APK ARCHIVE REPORT\\nEntries: $entries\\nDEX files: ${dex.size}\\n")
                    if (dex.isNotEmpty()) append(dex.joinToString(prefix = "\\nDEX inventory:\\n", separator = "\\n"))
                    if (findings.isNotEmpty()) append(findings.joinToString(prefix = "\\n\\nIndicators / headers:\\n", separator = "\\n"))
                    else append("\\nNo configured keyword indicators found in scanned DEX bytes.")
                    append("\\n\\nNote: heuristic archive scan only; not a full Smali decompiler or proof of billing behavior.")
                }
            } catch (e: Exception) { "Analysis failed: ${e.message ?: e.javaClass.simpleName}" }
            runOnUiThread { status.text = report }
        }.start()
    }
    private fun u32(b: ByteArray, p: Int): Long = (b[p].toLong() and 255) or ((b[p+1].toLong() and 255) shl 8) or ((b[p+2].toLong() and 255) shl 16) or ((b[p+3].toLong() and 255) shl 24)

    private fun applyWallpaper(uri: Uri) {
        try {
            val bitmap = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return
            val image = ImageView(this).apply { setImageBitmap(bitmap); scaleType = ImageView.ScaleType.CENTER_CROP; alpha = 0.22f }
            // The image is retained as a subtle overlay behind the dashboard content.
            val parent = root.parent as? ScrollView ?: return
            val frame = parent.parent as? FrameLayout ?: return
            frame.addView(image, 0, FrameLayout.LayoutParams(-1, -1))
            root.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(selectedColor, Color.rgb(10,20,39)))
        } catch (_: Exception) { Toast.makeText(this, "Unable to load wallpaper", Toast.LENGTH_LONG).show() }
    }

    private fun section(s: String) { text(s, 13, 0xFF00E5FF.toInt(), true).also { root.addView(it, lp(bottom = 10, top = 2)) } }
    private fun statCard(a: String, b: String): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(12), 0, dp(12), 0); background = panel()
        addView(text(a, 14, Color.WHITE, true)); addView(text(b, 11, 0xFF91A8C2.toInt()))
    }
    private fun actionButton(label: String, color: Int, click: () -> Unit) = Button(this).apply {
        text = label; textSize = 12f; isAllCaps = false; setTextColor(Color.WHITE)
        background = GradientDrawable().apply { setColor(color); cornerRadius = dp(12).toFloat() }
        setOnClickListener { click() }
    }
    private fun text(s: String, size: Int, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size.toFloat(); setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD
    }
    private fun panel() = GradientDrawable().apply { setColor(0xCC172438.toInt()); cornerRadius = dp(14).toFloat(); setStroke(dp(1), 0x5539DFFF) }
    private fun lp(bottom: Int = 0, top: Int = 0) = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(bottom); topMargin = dp(top) }
    private fun space(w: Int) = View(this)
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
