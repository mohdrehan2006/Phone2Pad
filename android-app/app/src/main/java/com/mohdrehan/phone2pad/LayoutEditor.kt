package com.mohdrehan.phone2pad

import android.content.Context
import android.content.SharedPreferences
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject

data class ControlTransform(val dx: Float = 0f, val dy: Float = 0f, val scale: Float = 1f, val opacity: Float = 1f)

class LayoutEditor(private val prefs: SharedPreferences, val controller: ControllerType) {
    private val transforms = mutableStateMapOf<String, ControlTransform>()
    private val prefix = "layout_${controller.name}_"
    var editing by mutableStateOf(false)
        private set
    var selected by mutableStateOf<String?>(null)
        private set
    var profileName by mutableStateOf("Default")
        private set

    init {
        prefs.getString(prefix + "active", null)?.let {
            try { importJson(it, persist = false) } catch (_: Exception) {}
        }
    }

    fun get(id: String) = transforms[id] ?: ControlTransform()
    fun toggle(input: ControllerInputState) {
        editing = !editing
        input.updateEditing(editing)
        if (!editing) {
            selected = null
            persist()
        }
    }
    fun select(id: String) { selected = id }
    fun move(id: String, dx: Float, dy: Float) {
        val t = get(id)
        transforms[id] = t.copy(dx = (t.dx + dx).coerceIn(-.8f,.8f), dy = (t.dy + dy).coerceIn(-.8f,.8f))
    }
    fun resize(delta: Float) {
        selected?.let { id -> val t = get(id); transforms[id] = t.copy(scale = (t.scale+delta).coerceIn(.55f,1.45f)) }
    }
    fun fade(delta: Float) {
        selected?.let { id -> val t = get(id); transforms[id] = t.copy(opacity = (t.opacity+delta).coerceIn(.30f,1f)) }
    }
    fun reset() {
        transforms.clear()
        persist()
    }
    fun toJson() = JSONObject().put("version", 1).put("controller", controller.name).put("name", profileName)
        .put("controls", JSONObject().also { obj ->
            transforms.toSortedMap().forEach { (name,t) ->
                obj.put(name, JSONObject().put("dx", t.dx.toDouble()).put("dy",t.dy.toDouble())
                    .put("scale",t.scale.toDouble()).put("opacity",t.opacity.toDouble()))
            }
        }).toString(2)
    fun importJson(text: String, persist: Boolean = true) {
        require(text.length <= 32768) { "Profile too large" }
        val obj = JSONObject(text)
        require(obj.getInt("version") == 1 && obj.getString("controller") == controller.name) { "Wrong layout or version" }
        val name = obj.getString("name")
        require(name.isNotBlank() && name.length <= 50) { "Invalid name" }
        val controls = obj.getJSONObject("controls")
        require(controls.length() <= 40)
        val next = mutableMapOf<String, ControlTransform>()
        controls.keys().forEach { id ->
            require(id.matches(Regex("[A-Za-z0-9_]{1,24}")))
            val entry = controls.getJSONObject(id)
            fun bounded(key: String, min: Float, max: Float): Float =
                entry.getDouble(key).toFloat().also { require(it.isFinite() && it in min..max) }
            next[id] = ControlTransform(bounded("dx",-.8f,.8f), bounded("dy",-.8f,.8f),
                bounded("scale",.55f,1.45f), bounded("opacity",.30f,1f))
        }
        transforms.clear()
        transforms.putAll(next)
        profileName = name
        selected = null
        if (persist) persist()
    }
    fun persist() { prefs.edit().putString(prefix+"active",toJson()).apply() }
    fun save(name: String) {
        require(name.matches(Regex("[A-Za-z0-9 _-]{1,50}")) && name.isNotBlank())
        profileName = name
        prefs.edit().putString(prefix+"saved_"+name,toJson()).apply()
        persist()
    }
    fun names() = prefs.all.keys.filter { it.startsWith(prefix+"saved_") }.map { it.removePrefix(prefix+"saved_") }.sorted()
    fun load(name: String) { prefs.getString(prefix+"saved_"+name,null)?.let { importJson(it) } }
}

val LocalLayoutEditor = compositionLocalOf<LayoutEditor?> { null }

@Composable
fun Modifier.customControl(
    id: String, screenWidth: Dp, screenHeight: Dp, x: Dp, y: Dp, width: Dp, height: Dp
): Modifier {
    val editor = LocalLayoutEditor.current
    val t = editor?.get(id) ?: ControlTransform()
    val w = (width*t.scale).coerceAtMost(screenWidth)
    val h = (height*t.scale).coerceAtMost(screenHeight)
    val left = (x + (width-w)/2 + screenWidth*t.dx).coerceIn(0.dp,(screenWidth-w).coerceAtLeast(0.dp))
    val top = (y + (height-h)/2 + screenHeight*t.dy).coerceIn(0.dp,(screenHeight-h).coerceAtLeast(0.dp))
    var result = offset(left,top).size(w,h).graphicsLayer { alpha = t.opacity }
    if (editor?.editing == true) {
        result = result.border(if (editor.selected == id) 2.dp else 1.dp,
            if (editor.selected == id) Color(0xFF35D4FF) else Color(0x884D9CAA))
            .pointerInput(editor,id,screenWidth,screenHeight) {
                val pw=screenWidth.toPx().coerceAtLeast(1f)
                val ph=screenHeight.toPx().coerceAtLeast(1f)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    editor.select(id)
                    down.consume()
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) { change.consume(); break }
                        val delta = change.position-change.previousPosition
                        if (delta.x != 0f || delta.y != 0f) editor.move(id,delta.x/pw,delta.y/ph)
                        change.consume()
                    }
                }
            }
    }
    return result
}

@Composable
fun LayoutEditorBar(editor: LayoutEditor, input: ControllerInputState, modifier: Modifier = Modifier) {
    var showProfiles by remember { mutableStateOf(false) }
    if (showProfiles) {
        LayoutProfilesDialog(editor, onDismiss = { showProfiles = false })
    }
    Row(modifier = modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
        if (editor.editing) {
            Text(editor.selected ?: "Drag a control", color = Color.White, fontSize = 11.sp)
            TextButton(enabled = editor.selected != null,onClick = { editor.resize(-.1f) }) { Text("SIZE−") }
            TextButton(enabled = editor.selected != null,onClick = { editor.resize(.1f) }) { Text("SIZE+") }
            TextButton(enabled = editor.selected != null,onClick = { editor.fade(-.1f) }) { Text("OP−") }
            TextButton(enabled = editor.selected != null,onClick = { editor.fade(.1f) }) { Text("OP+") }
            TextButton(onClick = { editor.reset() }) { Text("RESET") }
            TextButton(onClick = { showProfiles = true }) { Text("PROFILES") }
            TextButton(onClick = { editor.toggle(input) }) { Text("DONE") }
        } else {
            TextButton(onClick = { editor.toggle(input) }) { Text("EDIT",fontSize = 10.sp) }
        }
    }
}

@Composable
private fun LayoutProfilesDialog(editor: LayoutEditor, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(editor.profileName) }
    var message by remember { mutableStateOf("") }
    var names by remember { mutableStateOf(editor.names()) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) try {
            context.contentResolver.openOutputStream(uri)?.use { it.write(editor.toJson().toByteArray()) }
            message = "Exported"
        } catch (e: Exception) { message = "Export failed: ${e.message}" }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) try {
            val data = context.contentResolver.openInputStream(uri)?.use { source ->
                val bytes = ByteArray(32769)
                var total = 0
                while (total < bytes.size) {
                    val n = source.read(bytes,total,bytes.size-total)
                    if (n <= 0) break
                    total += n
                }
                require(total <= 32768)
                String(bytes,0,total,Charsets.UTF_8)
            } ?: error("Cannot read file")
            editor.importJson(data)
            name = editor.profileName
            message = "Imported"
        } catch (e: Exception) { message = "Import failed: ${e.message}" }
    }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Layout profiles") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(name, { name=it.take(50) },label={Text("Profile name")},singleLine=true)
            TextButton(onClick = {
                try { editor.save(name); names=editor.names(); message="Saved" }
                catch (_:Exception) { message="Use letters, numbers, spaces, - or _" }
            }) { Text("Save named profile") }
            names.forEach { n -> TextButton(onClick={editor.load(n); name=n; message="Loaded"}) { Text("Load $n") } }
            Row {
                TextButton(onClick={import.launch(arrayOf("application/json","text/plain"))}){Text("IMPORT")}
                TextButton(onClick={export.launch("phone2pad-layout.json")}){Text("EXPORT")}
            }
            if (message.isNotBlank()) Text(message)
        }
    }, confirmButton = { TextButton(onClick=onDismiss){Text("CLOSE")} })
}
