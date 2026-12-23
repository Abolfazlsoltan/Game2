package com.abolfazl.avatarstudio.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.abolfazl.avatarstudio.AvatarCatalog
import com.abolfazl.avatarstudio.AvatarLook
import com.abolfazl.avatarstudio.MotionPreset
import org.json.JSONObject

private val Canvas = Color(0xFF0B1020)
private val Panel = Color(0xFF151D30)
private val SoftText = Color(0xFFAAB6CC)
private val Accent = Color(0xFF9CB8FF)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvatarStudioApp() {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("avatar-studio", Context.MODE_PRIVATE) }

    var look by remember { mutableStateOf(AvatarLook()) }
    var characterName by rememberSaveable { mutableStateOf("شخصیت من") }
    var useStickWarModel by rememberSaveable { mutableStateOf(false) }
    var stickWarVariant by rememberSaveable { mutableIntStateOf(0) }
    var motion by rememberSaveable { mutableStateOf(MotionPreset.IDLE) }
    var archerAnimation by rememberSaveable { mutableStateOf("Idle") }
    var activeTab by rememberSaveable { mutableIntStateOf(0) }

    val savedProfiles = remember {
        mutableStateListOf<String>().apply {
            addAll(preferences.getStringSet("profiles", emptySet()).orEmpty().sortedBy { it.substringBefore("|") })
        }
    }

    fun persistProfiles() {
        preferences.edit().putStringSet("profiles", savedProfiles.toSet()).apply()
    }

    fun saveProfile() {
        val safeName = characterName.trim().ifBlank { "شخصیت جدید" }.replace("|", " ")
        val record = JSONObject()
            .put("name", safeName)
            .put("skin", look.skinTone)
            .put("hairColor", look.hairColor)
            .put("eye", look.eyeColor)
            .put("outfitColor", look.outfitColor)
            .put("hairStyle", look.hairStyle)
            .put("outfitStyle", look.outfitStyle)
            .put("face", look.faceShape)
            .put("width", look.bodyWidth.toDouble())
            .put("beard", look.beard)
            .toString()
        val previous = savedProfiles.filterNot {
            runCatching { JSONObject(it).optString("name") == safeName }.getOrDefault(false)
        }
        savedProfiles.clear()
        savedProfiles.addAll((previous + record).takeLast(30))
        persistProfiles()
    }

    fun loadProfile(record: String) {
        runCatching {
            val json = JSONObject(record)
            characterName = json.optString("name", "شخصیت من")
            look = AvatarLook(
                skinTone = json.optInt("skin", 1).coerceIn(0, AvatarCatalog.skinTones.lastIndex),
                hairColor = json.optInt("hairColor", 0).coerceIn(0, AvatarCatalog.hairColors.lastIndex),
                eyeColor = json.optInt("eye", 0).coerceIn(0, AvatarCatalog.eyeColors.lastIndex),
                outfitColor = json.optInt("outfitColor", 0).coerceIn(0, AvatarCatalog.outfitColors.lastIndex),
                hairStyle = json.optInt("hairStyle", 0).coerceIn(0, AvatarCatalog.hairStyles.lastIndex),
                outfitStyle = json.optInt("outfitStyle", 0).coerceIn(0, AvatarCatalog.outfitStyles.lastIndex),
                faceShape = json.optInt("face", 0).coerceIn(0, AvatarCatalog.faceShapes.lastIndex),
                bodyWidth = json.optDouble("width", 1.0).toFloat().coerceIn(0.78f, 1.36f),
                beard = json.optBoolean("beard", false)
            )
            useStickWarModel = false
            motion = MotionPreset.IDLE
            activeTab = 0
        }
    }

    Scaffold(
        containerColor = Canvas,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("استودیو شخصیت", style = MaterialTheme.typography.titleLarge)
                        Text("طراحی سه‌بعدی و انیمیشن", style = MaterialTheme.typography.labelSmall, color = SoftText)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Canvas),
                actions = {
                    TextButton(onClick = { saveProfile() }) { Text("ذخیره", color = Accent) }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !useStickWarModel,
                    onClick = { useStickWarModel = false },
                    label = { Text("ساخت شخصیت") }
                )
                FilterChip(
                    selected = useStickWarModel,
                    onClick = { useStickWarModel = true },
                    label = { Text("قهرمان سه‌بعدی Stick War") }
                )
                Spacer(Modifier.width(4.dp))
            }

            Box(
                modifier = Modifier.fillMaxWidth().height(340.dp)
                    .padding(top = 8.dp, bottom = 10.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Panel)
            ) {
                AvatarStage(
                    look = look,
                    motion = motion,
                    useStickWarModel = useStickWarModel,
                    stickWarVariant = stickWarVariant,
                    archerAnimation = archerAnimation,
                    modifier = Modifier.fillMaxSize()
                )
                Column(modifier = Modifier.align(Alignment.TopStart).padding(16.dp)) {
                    Text(
                        if (useStickWarModel) "STICK WAR / ARCHER" else "CHARACTER PREVIEW",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        if (useStickWarModel) "مدل سه‌بعدی با ریگ و حرکت‌های اصلی" else "نمایش زنده؛ تغییرات را همان لحظه ببین",
                        color = SoftText,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Text(
                    text = if (useStickWarModel) "مدل‌های سه‌بعدی اختصاصی مخزن تو" else "360°  •  لمس و چرخش",
                    color = SoftText,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                listOf("چهره", "لباس", "حرکت", "کتابخانه").forEachIndexed { index, title ->
                    FilterChip(
                        selected = activeTab == index,
                        onClick = { activeTab = index },
                        label = { Text(title) }
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        if (useStickWarModel) {
                            ChoiceGroup("رنگ مدل کماندار", AvatarCatalog.stickWarVariants.map { it.title }, stickWarVariant) {
                                stickWarVariant = it
                            }
                            Text(
                                "این پنج مدل از پروژه Stickman-Archer خودت می‌آیند؛ هر پنج مدل ریگ و کلیپ‌های Idle، Walk، Run و Jump دارند.",
                                color = SoftText,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            Text("شخصیت‌های آمادهٔ Small Warriors", color = Color.White, style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                AvatarCatalog.presets.forEach { preset ->
                                    FilterChip(
                                        selected = characterName == preset.title,
                                        onClick = {
                                            look = preset.look
                                            characterName = preset.title
                                        },
                                        label = { Text(preset.title) }
                                    )
                                }
                            }
                            ChoiceGroup("مدل مو", AvatarCatalog.hairStyles, look.hairStyle) {
                                look = look.copy(hairStyle = it)
                            }
                            ChoiceGroup("فرم صورت", AvatarCatalog.faceShapes, look.faceShape) {
                                look = look.copy(faceShape = it)
                            }
                            ColorGroup("رنگ پوست", AvatarCatalog.skinTones.map { it.title to it.argb }, look.skinTone) {
                                look = look.copy(skinTone = it)
                            }
                            ColorGroup("رنگ مو", AvatarCatalog.hairColors.map { it.title to it.argb }, look.hairColor) {
                                look = look.copy(hairColor = it)
                            }
                            ColorGroup("رنگ چشم", AvatarCatalog.eyeColors.map { it.title to it.argb }, look.eyeColor) {
                                look = look.copy(eyeColor = it)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("ریش", color = Color.White)
                                Spacer(Modifier.width(8.dp))
                                Switch(checked = look.beard, onCheckedChange = { look = look.copy(beard = it) })
                            }
                        }
                    }
                    1 -> {
                        if (useStickWarModel) {
                            Text(
                                "در این مدل آماده، رنگ شنل و افکت نورانی با انتخاب مدل تغییر می‌کند. ویرایش اجزای بدن کماندار در نسخهٔ بعدی به ویرایشگر اسکلت اضافه می‌شود.",
                                color = SoftText,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                            ChoiceGroup("رنگ مدل", AvatarCatalog.stickWarVariants.map { it.title }, stickWarVariant) {
                                stickWarVariant = it
                            }
                        } else {
                            ChoiceGroup("سبک پوشاک", AvatarCatalog.outfitStyles, look.outfitStyle) {
                                look = look.copy(outfitStyle = it)
                            }
                            ColorGroup("رنگ لباس", AvatarCatalog.outfitColors.map { it.title to it.argb }, look.outfitColor) {
                                look = look.copy(outfitColor = it)
                            }
                            Text("پهنای اندام", color = Color.White, modifier = Modifier.padding(top = 12.dp))
                            Slider(
                                value = look.bodyWidth,
                                onValueChange = { look = look.copy(bodyWidth = it) },
                                valueRange = 0.78f..1.36f
                            )
                            Text(
                                "عرض اندام: " + String.format("%.2f", look.bodyWidth),
                                color = SoftText,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    2 -> {
                        Text("حرکت شخصیت", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            MotionPreset.entries.forEach { item ->
                                FilterChip(
                                    selected = motion == item,
                                    onClick = {
                                        motion = item
                                        if (item != MotionPreset.DANCE) archerAnimation = item.archerClip
                                    },
                                    label = { Text(item.title) }
                                )
                            }
                        }
                        Text(
                            if (useStickWarModel) {
                                "رقص کماندار به‌صورت یک اجرای ترکیبی از کلیپ‌های موجود Walk، Jump و Run ساخته می‌شود؛ کلیپ جدیدی به مدل اصلی نسبت داده نشده است."
                            } else {
                                "حرکت‌های ایستادن، راه رفتن، دویدن، پرش و رقص روی ریگ سه‌بعدی همین شخصیت اجرا می‌شوند."
                            },
                            color = SoftText,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                        Button(
                            onClick = {
                                motion = MotionPreset.DANCE
                                if (useStickWarModel) archerAnimation = "Walk"
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (motion == MotionPreset.DANCE) "رقص در حال اجرا" else "اجرای رقص")
                        }
                    }
                    else -> {
                        Text("کتابخانهٔ شخصیت‌ها", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = characterName,
                            onValueChange = { characterName = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("نام شخصیت") },
                            singleLine = true
                        )
                        Button(onClick = { saveProfile() }, modifier = Modifier.fillMaxWidth()) {
                            Text("ذخیرهٔ این شخصیت")
                        }
                        if (savedProfiles.isEmpty()) {
                            Text("هنوز شخصیتی ذخیره نشده است.", color = SoftText, modifier = Modifier.padding(12.dp))
                        } else {
                            savedProfiles.forEach { record ->
                                val title = runCatching { JSONObject(record).optString("name", "شخصیت") }.getOrDefault("شخصیت")
                                Card(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    colors = CardDefaults.cardColors(containerColor = Panel),
                                    onClick = { loadProfile(record) }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(title, color = Color.White, modifier = Modifier.weight(1f))
                                        Text("ویرایش", color = Accent, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceGroup(title: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 9.dp, bottom = 3.dp)) {
        Text(title, color = Color.White, style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            options.forEachIndexed { index, option ->
                FilterChip(selected = selected == index, onClick = { onSelect(index) }, label = { Text(option) })
            }
        }
    }
}

@Composable
private fun ColorGroup(
    title: String,
    options: List<Pair<String, Long>>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 9.dp, bottom = 3.dp)) {
        Text(title, color = Color.White, style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, option ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.width(34.dp).height(34.dp).clip(CircleShape)
                            .background(Color(option.second))
                            .then(if (selected == index) Modifier.border(2.dp, Color.White, CircleShape) else Modifier)
                    )
                    TextButton(onClick = { onSelect(index) }) {
                        Text(option.first, color = if (selected == index) Accent else SoftText, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}