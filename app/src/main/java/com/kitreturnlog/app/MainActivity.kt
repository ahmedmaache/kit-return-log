package com.kitreturnlog.app

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import java.io.IOException
import java.text.DateFormat
import java.util.Date
import java.util.UUID

class MainActivity : Activity() {
    private enum class Screen { LOG, RECORD, EDIT, PRIVACY }

    private data class RecordDraft(
        val id: String?,
        var title: String,
        var notes: String,
        val items: MutableList<GearItem>,
    )

    private lateinit var store: HandoverStore
    private var records = emptyList<Handover>()
    private var loadFailed = false
    private var screen = Screen.LOG
    private var activeId: String? = null
    private var draft: RecordDraft? = null
    private var search = ""
    private var exportId: String? = null
    private var scroll: ScrollView? = null
    private var removeBackCallback: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        actionBar?.hide()
        prepareWindow()
        store = HandoverStore(this)
        savedInstanceState?.let { saved ->
            screen = Screen.valueOf(saved.getString("screen", Screen.LOG.name))
            activeId = saved.getString("activeId")
            search = saved.getString("search", "")
            exportId = saved.getString("exportId")
            draft = saved.getBundle("draft")?.let { state ->
                val names = state.getStringArrayList("itemNames").orEmpty()
                val statuses = state.getStringArrayList("itemStatuses").orEmpty()
                RecordDraft(
                    state.getString("id"),
                    state.getString("title", ""),
                    state.getString("notes", ""),
                    names.zip(statuses) { name, status -> GearItem(name, ItemStatus.valueOf(status)) }
                        .toMutableList(),
                )
            }
        }
        loadRecords(savedInstanceState?.getInt("scrollY") ?: 0)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("screen", screen.name)
        outState.putString("activeId", activeId)
        outState.putString("search", search)
        outState.putString("exportId", exportId)
        outState.putInt("scrollY", scroll?.scrollY ?: 0)
        draft?.let { editing ->
            outState.putBundle("draft", Bundle().apply {
                putString("id", editing.id)
                putString("title", editing.title)
                putString("notes", editing.notes)
                putStringArrayList("itemNames", ArrayList(editing.items.map { it.name }))
                putStringArrayList("itemStatuses", ArrayList(editing.items.map { it.status.name }))
            })
        }
    }

    override fun onDestroy() {
        removeBackCallback?.invoke()
        super.onDestroy()
    }

    // Android 13 and later use the platform callback registered in updateBackHandler.
    @SuppressLint("GestureBackNavigation")
    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        if (Build.VERSION.SDK_INT < 33 && !loadFailed && screen != Screen.LOG) {
            navigateBack()
        } else {
            super.onBackPressed()
        }
    }

    @Suppress("DEPRECATION")
    private fun prepareWindow() {
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
            val lightBars = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            window.insetsController?.setSystemBarsAppearance(lightBars, lightBars)
        } else {
            window.statusBarColor = SURFACE
            window.navigationBarColor = SURFACE
            window.decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
    }

    private fun loadRecords(scrollY: Int = 0) {
        try {
            records = store.load()
            loadFailed = false
        } catch (_: IOException) {
            loadFailed = true
        }
        if (!loadFailed && ((screen == Screen.RECORD && record() == null) || (screen == Screen.EDIT && draft == null))) {
            screen = Screen.LOG
            activeId = null
        }
        render(scrollY)
    }

    private fun render(scrollY: Int = 0) {
        val viewport = FrameLayout(this).apply { setBackgroundColor(SURFACE) }
        if (Build.VERSION.SDK_INT >= 30) {
            viewport.setOnApplyWindowInsetsListener { view, insets ->
                val edges = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime(),
                )
                view.setPadding(edges.left, edges.top, edges.right, edges.bottom)
                insets
            }
        }
        val scroller = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
        }
        val viewportWidth = if (resources.configuration.screenWidthDp > 680) dp(680) else MATCH
        viewport.addView(scroller, FrameLayout.LayoutParams(viewportWidth, MATCH, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        val body = column().apply {
            setPadding(dp(20), dp(18), dp(20), dp(32))
            isFocusableInTouchMode = true
        }
        scroller.addView(body, FrameLayout.LayoutParams(MATCH, WRAP))
        if (loadFailed) {
            body.addView(heading("Kit Return Log"))
            body.addView(panel().apply {
                addView(heading("Couldn’t open your log", 20))
                addView(label("Try loading your handovers again.", color = MUTED), verticalParams(6))
                addView(button("Retry", primary = true) { loadRecords() }, verticalParams(16))
            }, verticalParams(20))
        } else {
            when (screen) {
                Screen.LOG -> renderLog(body)
                Screen.RECORD -> record()?.let { renderRecord(body, it) }
                Screen.EDIT -> draft?.let { renderEditor(body, it) }
                Screen.PRIVACY -> renderPrivacy(body)
            }
        }
        scroll = scroller
        setContentView(viewport)
        body.requestFocus()
        if (scrollY > 0) scroller.post { scroller.scrollTo(0, scrollY) }
        updateBackHandler()
    }

    private fun updateBackHandler() {
        removeBackCallback?.invoke()
        removeBackCallback = null
        if (Build.VERSION.SDK_INT >= 33 && !loadFailed && screen != Screen.LOG) {
            val dispatcher = onBackInvokedDispatcher
            val callback = OnBackInvokedCallback { navigateBack() }
            dispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback)
            removeBackCallback = { dispatcher.unregisterOnBackInvokedCallback(callback) }
        }
    }

    private fun renderLog(body: LinearLayout) {
        val header = row()
        header.addView(heading("Kit Return Log"), LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginEnd = dp(8) })
        header.addView(button("Privacy") {
            screen = Screen.PRIVACY
            render()
        })
        body.addView(header)
        body.addView(button("New handover", primary = true) { openEditor(null) }, verticalParams(18))

        if (records.isEmpty()) {
            body.addView(panel().apply {
                addView(heading("Your handovers", 20))
                addView(label("Create a handover with the equipment going out. When it comes back, record what was returned, damaged, or missing.", color = MUTED), verticalParams(7))
            }, verticalParams(16))
            return
        }

        val visibleRecords = column()
        val searchInput = input("Search handovers", search, 120) { text ->
            search = text
            renderCards(visibleRecords)
        }
        body.addView(searchInput, verticalParams(15))
        body.addView(visibleRecords, verticalParams(14))
        renderCards(visibleRecords)
    }

    private fun renderCards(list: LinearLayout) {
        list.removeAllViews()
        val query = search.trim()
        val matching = records.filter { record ->
            record.title.contains(query, ignoreCase = true) ||
                record.items.any { it.name.contains(query, ignoreCase = true) }
        }.sortedByDescending { it.createdAt }

        if (matching.isEmpty()) {
            list.addView(label("No handovers match this search.", color = MUTED), verticalParams(8))
        }

        for (record in matching) {
            val card = panel()
            card.addView(heading(record.title, 20))
            card.addView(label(formatDate(record.createdAt), 14f, MUTED), verticalParams(4))
            card.addView(label(summary(record), 15f), verticalParams(8))
            card.addView(button("Open handover") {
                activeId = record.id
                screen = Screen.RECORD
                render()
            }.apply { contentDescription = "Open handover ${record.title}" }, verticalParams(12))
            list.addView(card, verticalParams(10))
        }
    }

    private fun renderRecord(body: LinearLayout, record: Handover) {
        addBack(body, "All handovers")
        body.addView(heading(record.title), verticalParams(10))
        body.addView(label("Opened ${formatDate(record.createdAt)}", color = MUTED), verticalParams(7))
        if (record.notes.isNotBlank()) body.addView(label(record.notes), verticalParams(12))

        val actions = row()
        actions.addView(button("Edit") { openEditor(record) }, actionParams())
        actions.addView(button("Export CSV") { requestExport(record) }, actionParams(8))
        body.addView(actions, verticalParams(18))
        body.addView(heading("Equipment", 22), verticalParams(22))
        body.addView(label(summary(record), color = MUTED), verticalParams(4))
        record.items.forEachIndexed { index, item ->
            body.addView(panel().apply {
                addView(heading(item.name, 18))
                addView(button("${statusLabel(item.status)}  ▾", status = item.status) {
                    changeStatus(record, index)
                }.apply {
                    contentDescription = "${item.name}, ${statusLabel(item.status)}. Change return status."
                }, verticalParams(8))
            }, verticalParams(10))
        }
        body.addView(button("Delete handover", destructive = true) { confirmDelete(record) }, verticalParams(22))
    }

    private fun openEditor(record: Handover?) {
        draft = RecordDraft(record?.id, record?.title.orEmpty(), record?.notes.orEmpty(), record?.items.orEmpty().toMutableList())
        screen = Screen.EDIT
        render()
    }

    private fun renderEditor(body: LinearLayout, editing: RecordDraft) {
        addBack(body, if (editing.id == null) "All handovers" else "Handover")
        body.addView(heading(if (editing.id == null) "New handover" else "Edit handover"), verticalParams(10))

        val title = input("Handover title", editing.title, 120) { editing.title = it }
        addField(body, "Handover title", title, 18)
        val notes = input("Condition, job number, or other details", editing.notes, 1000, multiline = true) { editing.notes = it }
        addField(body, "Notes (optional)", notes, 12)

        body.addView(heading("Equipment", 22), verticalParams(20))
        if (editing.items.isEmpty()) {
            body.addView(label("Add each item you want to track.", color = MUTED), verticalParams(5))
        }
        editing.items.forEachIndexed { index, item ->
            body.addView(panel().apply {
                addView(heading(item.name, 18))
                val actions = row()
                actions.addView(button("Rename") { editItem(editing, index) }.apply {
                    contentDescription = "Rename ${item.name}"
                }, actionParams())
                actions.addView(button("Remove", destructive = true) {
                    editing.items.removeAt(index)
                    render(scroll?.scrollY ?: 0)
                }.apply { contentDescription = "Remove ${item.name}" }, actionParams(8))
                addView(actions, verticalParams(8))
            }, verticalParams(10))
        }
        body.addView(button("Add item") {
            if (editing.items.size >= 100) {
                toast("A handover can hold up to 100 items.")
            } else {
                editItem(editing, null)
            }
        }, verticalParams(12))
        body.addView(button("Save handover", primary = true) {
            if (editing.title.isBlank()) {
                title.error = "Enter a handover title."
                title.requestFocus()
            } else if (editing.items.isEmpty()) {
                toast("Add at least one item to this handover.")
            } else {
                saveDraft(editing)
            }
        }, verticalParams(12))
    }

    private fun editItem(editing: RecordDraft, index: Int?) {
        val old = index?.let { editing.items[it] }
        val field = input("Item name", old?.name.orEmpty(), 120) {}
        val container = column().apply {
            setPadding(dp(20), dp(10), dp(20), 0)
            addField(this, "Item name", field, 0)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle(if (old == null) "Add equipment" else "Rename equipment")
            .setView(container)
            .setNegativeButton("Cancel", null)
            .setPositiveButton(if (old == null) "Add" else "Save", null)
            .create()
        dialog.setOnShowListener {
            field.requestFocus()
            field.setSelection(field.text.length)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = field.text.toString().trim()
                if (name.isEmpty()) {
                    field.error = "Enter an item name."
                } else {
                    if (index == null || old == null) editing.items.add(GearItem(name))
                    else editing.items[index] = old.copy(name = name)
                    dialog.dismiss()
                    render(scroll?.scrollY ?: 0)
                }
            }
        }
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)
        dialog.show()
    }

    private fun saveDraft(editing: RecordDraft) {
        val previous = records.firstOrNull { it.id == editing.id }
        val updated = Handover(
            previous?.id ?: UUID.randomUUID().toString(),
            editing.title.trim(),
            editing.notes.trim(),
            previous?.createdAt ?: System.currentTimeMillis(),
            editing.items.toList(),
        )
        val changed = if (previous == null) records + updated else records.map { if (it.id == updated.id) updated else it }
        if (persist(changed)) {
            activeId = updated.id
            draft = null
            screen = Screen.RECORD
            search = ""
            render()
        }
    }

    private fun changeStatus(record: Handover, index: Int) {
        val item = record.items[index]
        val choices = ItemStatus.entries
        AlertDialog.Builder(this)
            .setTitle(item.name)
            .setSingleChoiceItems(choices.map(::statusLabel).toTypedArray(), choices.indexOf(item.status)) { dialog, selected ->
                val items = record.items.toMutableList().apply { set(index, item.copy(status = choices[selected])) }
                val updated = records.map { if (it.id == record.id) record.copy(items = items) else it }
                if (persist(updated)) {
                    dialog.dismiss()
                    render(scroll?.scrollY ?: 0)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmDelete(record: Handover) {
        AlertDialog.Builder(this)
            .setTitle("Delete handover?")
            .setMessage("Remove this equipment record from the log. Manage exported copies in your file app.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                if (persist(records.filterNot { it.id == record.id })) {
                    activeId = null
                    screen = Screen.LOG
                    render()
                }
            }
            .show()
    }

    private fun persist(changed: List<Handover>): Boolean {
        if (!store.save(changed)) {
            toast("Couldn’t save the change. Try again.")
            return false
        }
        records = changed
        return true
    }

    @Suppress("DEPRECATION")
    private fun requestExport(record: Handover) {
        val filename = record.title.replace(Regex("[^\\p{L}\\p{N}_-]+"), "-")
            .trim('-').take(55).ifBlank { "handover" }
        val picker = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/csv"
            putExtra(Intent.EXTRA_TITLE, "$filename.csv")
        }
        try {
            exportId = record.id
            startActivityForResult(picker, EXPORT_CSV)
        } catch (_: ActivityNotFoundException) {
            exportId = null
            toast("A system file picker is needed to export CSV.")
        }
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != EXPORT_CSV) return
        val record = records.firstOrNull { it.id == exportId }
        exportId = null
        if (resultCode != RESULT_OK) return
        val uri = data?.data
        if (uri == null || record == null) {
            toast("Couldn’t open the export destination. Try again.")
            return
        }
        val app = applicationContext
        Thread {
            val saved = try {
                val stream = app.contentResolver.openOutputStream(uri, "wt")
                    ?: throw IOException("No writable stream for the selected document")
                stream.bufferedWriter(Charsets.UTF_8).use { it.write(exportCsv(record)) }
                true
            } catch (_: SecurityException) {
                false
            } catch (_: IOException) {
                false
            }
            runOnUiThread {
                Toast.makeText(app, if (saved) "CSV saved." else "Couldn’t write the CSV. Try again.", Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    private fun renderPrivacy(body: LinearLayout) {
        addBack(body, "All handovers")
        body.addView(heading("Privacy"), verticalParams(10))
        val publisher = getString(R.string.release_publisher_name)
        if (publisher.isNotBlank()) {
            body.addView(label("Published by $publisher", color = MUTED), verticalParams(8))
        }
        addPrivacySection(body, "Data stored on this device", "Kit Return Log keeps handover titles, dates, notes, equipment names, and return statuses in the app’s private storage. The records are excluded from standard Android app backups. The app uses no accounts, ads, analytics, or network service.")
        addPrivacySection(body, "CSV exports", "When you export, Android lets you choose where to save a copy. A destination such as a cloud file provider may handle the copy under its own privacy terms.")
        addPrivacySection(body, "Deleting records", "Delete a handover from its detail screen. To remove all local records, clear the app’s storage in Android Settings or uninstall it. Manage exported CSV files separately in the location you selected.")

        val policy = Uri.parse(getString(R.string.release_privacy_url))
        if (policy.scheme == "https" && !policy.host.isNullOrBlank()) {
            body.addView(button("Open privacy policy") { openExternal(Intent(Intent.ACTION_VIEW, policy)) }, verticalParams(16))
        }
        val supportEmail = getString(R.string.release_support_email)
        if (supportEmail.isNotBlank()) {
            val mail = Uri.fromParts("mailto", supportEmail, null)
            body.addView(button("Email support") { openExternal(Intent(Intent.ACTION_SENDTO, mail)) }, verticalParams(10))
        }
    }

    private fun addPrivacySection(body: LinearLayout, title: String, description: String) {
        val section = panel()
        section.addView(heading(title, 18))
        section.addView(label(description, color = MUTED), verticalParams(7))
        body.addView(section, verticalParams(12))
    }

    private fun openExternal(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            toast("No app is available for this link.")
        }
    }

    private fun addBack(body: LinearLayout, destination: String) {
        body.addView(button("‹  $destination") { navigateBack() }.apply { contentDescription = "Back to $destination" })
    }

    private fun navigateBack() {
        if (screen == Screen.EDIT && draftChanged()) {
            AlertDialog.Builder(this)
                .setTitle("Discard changes?")
                .setMessage("The edits you made on this screen will be lost.")
                .setNegativeButton("Keep editing", null)
                .setPositiveButton("Discard") { _, _ -> leaveScreen() }
                .show()
            return
        }
        leaveScreen()
    }

    private fun draftChanged(): Boolean {
        val editing = draft ?: return false
        val old = records.firstOrNull { it.id == editing.id }
        return editing.title.trim() != old?.title.orEmpty() ||
            editing.notes.trim() != old?.notes.orEmpty() || editing.items != old?.items.orEmpty()
    }

    private fun leaveScreen() {
        if (screen == Screen.EDIT && record() != null) {
            screen = Screen.RECORD
        } else {
            screen = Screen.LOG
            activeId = null
        }
        draft = null
        render()
    }

    private fun record(): Handover? = records.firstOrNull { it.id == activeId }

    private fun summary(record: Handover): String {
        val count = record.items.size
        val pending = record.items.count { it.status == ItemStatus.PENDING }
        val problems = record.items.count { it.status == ItemStatus.DAMAGED || it.status == ItemStatus.MISSING }
        val quantity = if (count == 1) "1 item" else "$count items"
        return if (problems == 0) "$quantity · $pending awaiting return"
        else "$quantity · $pending awaiting return · $problems flagged"
    }

    private fun statusLabel(status: ItemStatus): String = when (status) {
        ItemStatus.PENDING -> "Awaiting return"
        ItemStatus.RETURNED -> "Returned"
        ItemStatus.DAMAGED -> "Damaged"
        ItemStatus.MISSING -> "Missing"
    }

    private fun formatDate(value: Long): String =
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(value))

    private fun addField(parent: LinearLayout, title: String, field: EditText, topMargin: Int) {
        parent.addView(label(title, 15f).apply { labelFor = field.id }, verticalParams(topMargin))
        parent.addView(field, verticalParams(5))
    }

    private fun input(
        hintText: String,
        value: String,
        maxLength: Int,
        multiline: Boolean = false,
        onChange: (String) -> Unit,
    ): EditText = EditText(this).apply {
        id = View.generateViewId()
        hint = hintText
        setHintTextColor(MUTED)
        setTextColor(INK)
        textSize = 16f
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
            (if (multiline) InputType.TYPE_TEXT_FLAG_MULTI_LINE else 0)
        if (multiline) {
            minLines = 3
            maxLines = 6
            gravity = Gravity.TOP or Gravity.START
        } else {
            setSingleLine()
            ellipsize = TextUtils.TruncateAt.END
        }
        filters = arrayOf(InputFilter.LengthFilter(maxLength))
        background = shape(CARD, BORDER, 12)
        minHeight = dp(48)
        setPadding(dp(14), dp(12), dp(14), dp(12))
        setText(value)
        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = onChange(s?.toString().orEmpty())
        })
    }

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun row() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    private fun panel() = column().apply {
        background = shape(CARD, BORDER, 16)
        setPadding(dp(15), dp(14), dp(15), dp(14))
    }

    private fun heading(value: String, size: Int = 30): TextView = label(value, size.toFloat()).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        if (Build.VERSION.SDK_INT >= 28) setAccessibilityHeading(true)
    }

    private fun label(value: String, size: Float = 16f, color: Int = INK) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        setLineSpacing(dp(2).toFloat(), 1f)
    }

    private fun button(
        caption: String,
        primary: Boolean = false,
        destructive: Boolean = false,
        status: ItemStatus? = null,
        onClick: () -> Unit,
    ): Button = Button(this).apply {
        val statusColors = when (status) {
            ItemStatus.PENDING -> 0xFFF6EBCF.toInt() to 0xFF63470B.toInt()
            ItemStatus.RETURNED -> 0xFFDBEFE1.toInt() to 0xFF155034.toInt()
            ItemStatus.DAMAGED -> 0xFFF8E5D8.toInt() to 0xFF763A19.toInt()
            ItemStatus.MISSING -> 0xFFF7E3E2.toInt() to DANGER
            null -> null
        }
        val fill = statusColors?.first ?: if (primary) ACCENT else CARD
        val ink = statusColors?.second ?: when {
            primary -> Color.WHITE
            destructive -> DANGER
            else -> ACCENT
        }
        text = caption
        textSize = 15f
        setAllCaps(false)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        minHeight = dp(48)
        minimumHeight = dp(48)
        minWidth = 0
        minimumWidth = 0
        stateListAnimator = null
        background = RippleDrawable(
            ColorStateList.valueOf(if (primary) 0x33FFFFFF else 0x1F005A52),
            shape(fill, if (primary || status != null) fill else BORDER, 12),
            null,
        )
        setTextColor(ink)
        setPadding(dp(12), dp(9), dp(12), dp(9))
        setOnClickListener { onClick() }
    }

    private fun shape(fill: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), stroke)
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    private fun verticalParams(top: Int) = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(top) }

    private fun actionParams(start: Int = 0) = LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginStart = dp(start) }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private companion object {
        val SURFACE = 0xFFF5F7F4.toInt()
        val CARD = Color.WHITE
        val INK = 0xFF182925.toInt()
        val MUTED = 0xFF4E605A.toInt()
        val ACCENT = 0xFF005A52.toInt()
        val DANGER = 0xFF8A302D.toInt()
        val BORDER = 0xFFD0DBD5.toInt()
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
        const val EXPORT_CSV = 5460
    }
}
