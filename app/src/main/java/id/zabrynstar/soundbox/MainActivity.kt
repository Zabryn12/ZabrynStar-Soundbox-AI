package id.zabrynstar.soundbox

import androidx.compose.ui.Alignment
import androidx.compose.material3.TextButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Edit
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class MainActivity : ComponentActivity() {
    private var lockEpoch by mutableStateOf(0)
    override fun onStop() { super.onStop(); lockEpoch++ }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SoundboxApp(lockEpoch) }
    }
}

private val rupiahFormat: NumberFormat =
    NumberFormat.getCurrencyInstance(Locale("id", "ID")).apply { maximumFractionDigits = 0 }

fun formatRupiah(amount: Long): String = rupiahFormat.format(amount).replace("Rp", "Rp ")

private fun colorSchemeFor(theme: String) = when (theme) {
    "Premium Emas" -> darkColorScheme(
        primary = Color(0xFFE8C476), onPrimary = Color(0xFF2A1E00),
        secondary = Color(0xFF35D0A5), background = Color(0xFF0B0B0F),
        surface = Color(0xFF17171F), onSurface = Color(0xFFF2EDE3)
    )
    "Emerald Gelap" -> darkColorScheme(
        primary = Color(0xFF35D0A5), onPrimary = Color(0xFF00382A),
        secondary = Color(0xFFE8C476), background = Color(0xFF07120E),
        surface = Color(0xFF10201A), onSurface = Color(0xFFE6F4EE)
    )
    "Terang Bersih" -> lightColorScheme(
        primary = Color(0xFF087F5B), secondary = Color(0xFF146C2E),
        background = Color(0xFFF8FAFD), surface = Color(0xFFFFFFFF)
    )
    else -> lightColorScheme( // Pixel Material You (bawaan)
        primary = Color(0xFF087F5B), onPrimary = Color.White,
        primaryContainer = Color(0xFFD8F3E7), onPrimaryContainer = Color(0xFF12382C),
        secondary = Color(0xFF146C2E), secondaryContainer = Color(0xFFC4EED0),
        background = Color(0xFFF5F7F6), surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFE4ECE8)
    )
}

private fun fontFamilyFor(font: String): FontFamily = when (font) {
    "Elegan Serif" -> FontFamily.Serif
    "Monospace Angka" -> FontFamily.Monospace
    else -> FontFamily.SansSerif // Pixel / Plus Jakarta Sans (fallback sistem)
}

private fun shapesFor(style: String): Shapes {
    val radius = when (style) {
        "Minimalis" -> 8.dp
        "Premium" -> 20.dp
        else -> 12.dp // Google Pixel: membulat besar
    }
    return Shapes(
        small = RoundedCornerShape(radius / 2),
        medium = RoundedCornerShape(radius),
        large = RoundedCornerShape(radius + 8.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundboxApp(lockEpoch: Int = 0) {
    val context = LocalContext.current
    val store = remember { Store(context) }
    var theme by remember { mutableStateOf(store.themeName) }
    var font by remember { mutableStateOf(store.fontName) }
    var uiStyle by remember { mutableStateOf(store.uiStyleName) }
    var tab by remember { mutableStateOf(0) }
    val admin = remember { AdminSettings(context) }
    var pinEnabled by remember { mutableStateOf(admin.enabled()) }
    var unlocked by remember(lockEpoch) { mutableStateOf(false) }
    var requestedTab by remember { mutableStateOf<Int?>(null) }
    var storeName by remember { mutableStateOf(admin.storeName()) }
    LaunchedEffect(lockEpoch) { requestedTab = null; if (pinEnabled && tab in listOf(2,3,4,5,6,7,8)) tab = 0 }
    fun navigate(target: Int) {
        if (target in listOf(2,3,4,5,6,7,8) && pinEnabled && !unlocked) requestedTab = target
        else { tab = target; if (target in listOf(0,1)) unlocked = false }
    }
    var transactions by remember { mutableStateOf(store.transactions()) }
    var clock by remember { mutableStateOf("") }
    var accessGranted by remember { mutableStateOf(isNotificationAccessGranted(context)) }

    LaunchedEffect(Unit) {
        while (true) {
            transactions = store.transactions()
            accessGranted = isNotificationAccessGranted(context)
            val fmt = SimpleDateFormat("EEEE, d MMMM yyyy • HH:mm:ss 'WIB'", Locale("id", "ID"))
            fmt.timeZone = TimeZone.getTimeZone("Asia/Jakarta")
            clock = fmt.format(Date())
            delay(1000)
        }
    }

    LaunchedEffect(Unit) { val license = LicenseStore(context); while (true) { license.refreshAsync(); delay(900000) } }

    val typography = Typography().let { base ->
        val family = fontFamilyFor(font)
        base.copy(
            displayLarge = base.displayLarge.copy(fontFamily = family),
            headlineLarge = base.headlineLarge.copy(fontFamily = family),
            headlineMedium = base.headlineMedium.copy(fontFamily = family),
            titleLarge = base.titleLarge.copy(fontFamily = family),
            titleMedium = base.titleMedium.copy(fontFamily = family),
            bodyLarge = base.bodyLarge.copy(fontFamily = family),
            bodyMedium = base.bodyMedium.copy(fontFamily = family),
            labelLarge = base.labelLarge.copy(fontFamily = family)
        )
    }

    MaterialTheme(
        colorScheme = colorSchemeFor(theme),
        typography = typography,
        shapes = shapesFor(uiStyle)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(storeName, maxLines = 1, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text("Soundbox • ${if (BuildConfig.IS_OWNER) "Owner" else "Merchant"} 1.1", fontSize = 12.sp)
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    val items = listOf(
                        Triple("Beranda", Icons.Filled.Dashboard, 0),
                        Triple("Riwayat", Icons.Filled.ReceiptLong, 1),
                        Triple("Suara", Icons.Filled.RecordVoiceOver, 2),
                        Triple("Pengaturan", Icons.Filled.Settings, 4)
                    )
                    items.forEach { (label, icon, index) ->
                        NavigationBarItem(
                            selected = tab == index || (index == 4 && tab in listOf(3, 5, 6, 7, 8)),
                            onClick = { navigate(index) },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        ) { padding ->
            Surface(modifier = Modifier.fillMaxSize().padding(padding)) {
                when (if (pinEnabled && !unlocked && tab in listOf(2,3,4,5,6,7,8)) 0 else tab) {
                    0 -> DashboardScreen(transactions, accessGranted, store) { navigate(2) }
                    1 -> HistoryScreen(transactions)
                    2 -> CharacterScreen(store)
                    3 -> Column { TextButton(onClick = { tab = 4 }) { Text("‹ Pengaturan") }; SimulatorScreen(store) { transactions = store.transactions() } }
                    5 -> LazyColumn(Modifier.fillMaxSize().padding(16.dp)) { item { TextButton(onClick = { tab = 4 }) { Text("‹ Pengaturan") }; VoiceProviderPanel() } }
                    8 -> if (BuildConfig.IS_OWNER) OwnerPhraseScreen { tab = 4 } else LicenseScreen { tab = 4 }
                    7 -> LicenseScreen { tab = 4 }
                    6 -> AdminScreen(admin, storeName, { storeName = it }, pinEnabled, { pinEnabled = it; unlocked = it }, { tab = 4 })
                    else -> MenuScreen(
                        theme = theme, font = font, uiStyle = uiStyle, onApi = { tab = 5 }, onSimulator = { tab = 3 }, onBusiness = { tab = 6 }, onLicense = { tab = 7 }, onPhrases = { tab = 8 },
                        onTheme = { theme = it; store.themeName = it },
                        onFont = { font = it; store.fontName = it },
                        onUiStyle = { uiStyle = it; store.uiStyleName = it }
                    )
                }
            }
        }
        requestedTab?.let { target ->
            AdminUnlockDialog(admin, onDismiss = { requestedTab = null }, onSuccess = {
                unlocked = true; tab = target; requestedTab = null
            })
        }
    }
}

private fun isNotificationAccessGranted(context: android.content.Context): Boolean {
    val enabled = Settings.Secure.getString(
        context.contentResolver, "enabled_notification_listeners"
    ).orEmpty()
    return enabled.contains(context.packageName)
}

private fun startOfTodayWib(): Long {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"))
    cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

@Composable
private fun DashboardScreen(transactions: List<Transaction>, accessGranted: Boolean, store: Store, onVoices: () -> Unit) {
    val context = LocalContext.current
    val real = transactions.filter { !it.simulation }
    val today = real.filter { it.timestamp >= startOfTodayWib() }
    val last = real.firstOrNull()
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text("Pembayaran terakhir", fontSize = 13.sp)
                    Text(
                        last?.let { formatRupiah(it.amount) } ?: "Belum ada",
                        fontSize = 36.sp, fontWeight = FontWeight.Bold
                    )
                    if (last != null) {
                        Text("Tier ${last.tier.number} • ${last.tier.label}" +
                            if (last.overLimit) " • DI ATAS BATAS TOKO" else "")
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(Modifier.weight(1f)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Total hari ini (asli)", fontSize = 12.sp)
                        Text(formatRupiah(today.sumOf { it.amount }),
                            fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Card(Modifier.weight(1f)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Transaksi hari ini", fontSize = 12.sp)
                        Text("${today.size}", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pembaca notifikasi GoPay Merchant", fontWeight = FontWeight.Bold)
                    Text(
                        if (accessGranted) "Status: AKTIF. Menunggu pembayaran QRIS masuk."
                        else "Status: BELUM AKTIF. Aktifkan Akses Notifikasi agar soundbox bisa membaca pembayaran."
                    )
                    if (!accessGranted) {
                        Button(onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }) { Text("Aktifkan Akses Notifikasi") }
                    }
                    OutlinedButton(onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }) { Text("Pengaturan Baterai (matikan optimasi untuk aplikasi ini)") }
                    Text(
                        "Notifikasi pembayaran adalah pemicu suara, bukan bukti final dana settlement. " +
                            "Selalu cocokkan nominal dengan aplikasi GoPay Merchant.",
                        fontSize = 12.sp
                    )
                }
            }
        }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Button(onClick = { val c = store.nextCharacter(simulation = true); Announcer.speak(context, "Tes suara. " + CustomPhrases.announcement(context, 50_000, c), c) }) { Text("Tes suara") }; OutlinedButton(onClick = onVoices) { Text("Kelola suara") } } }
        item { Text("Riwayat terbaru", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
        items(real.take(10)) { tx -> TransactionRow(tx) }
    }
}

@Composable
private fun TransactionRow(tx: Transaction) {
    val fmt = SimpleDateFormat("d MMM yyyy HH:mm:ss", Locale("id", "ID"))
    fmt.timeZone = TimeZone.getTimeZone("Asia/Jakarta")
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(formatRupiah(tx.amount), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(fmt.format(Date(tx.timestamp)) + " WIB", fontSize = 12.sp)
            }
            Column {
                Text("Tier ${tx.tier.number} ${tx.tier.label}", fontSize = 12.sp)
                if (tx.simulation) Text("SIMULASI", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                if (tx.overLimit) Text("DI ATAS BATAS TOKO", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun HistoryScreen(transactions: List<Transaction>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Riwayat Transaksi", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Tersimpan lokal di HP. Simulasi ditandai dan tidak masuk total asli.", fontSize = 13.sp)
        }
        if (transactions.isEmpty()) {
            item { Text("Belum ada transaksi. Coba Simulator, atau tunggu pembayaran QRIS masuk.") }
        }
        items(transactions) { tx -> TransactionRow(tx) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CharacterScreen(store: Store) {
    val context = LocalContext.current
    val settings = remember { VoiceSettings(context) }
    var active by remember { mutableStateOf(store.activeNames) }
    var random by remember { mutableStateOf(store.randomVoices) }
    var count by remember { mutableStateOf(store.customCount) }
    var onlyActive by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf<String?>(null) }
    var revision by remember { mutableStateOf(0) }
    var message by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(Announcer.status) }
    LaunchedEffect(Unit) { while (true) { status = Announcer.status; delay(500) } }
    val visible = remember(count, revision, onlyActive, active) { store.visibleCharacters().filter { !onlyActive || it.name in active } }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text("Suara Pembayaran", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("${active.size} suara aktif • satu suara per pembayaran")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = random, onClick = { random = true; store.randomVoices = true }, label = { Text("Acak") })
                FilterChip(selected = !random, onClick = { random = false; store.randomVoices = false }, label = { Text("Berurutan") })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = onlyActive, onClick = { onlyActive = !onlyActive }, label = { Text("Aktif saja") })
                TextButton(onClick = { if (count < 20) { count++; store.customCount = count; expanded = if (count == 1) "Custom Voice" else "Custom Voice $count"; onlyActive = false } }, enabled = count < 20) { Text("+ Suara custom") }
            }
            OutlinedButton(onClick = {
                val c = store.nextCharacter(simulation = true)
                Announcer.speak(context, "Tes rotasi. " + CustomPhrases.announcement(context, 50_000, c), c)
                message = "Tes: ${settings.label(c.name)}"
            }) { Text("Tes suara berikutnya") }
            Text(message, fontSize = 12.sp)
            Text("Status: $status", fontSize = 12.sp)
            Text("API menerima teks dan nominal. Jangan masukkan data pelanggan.", fontSize = 12.sp)
        }
        items(visible, key = { it.name }) { character ->
            val label = remember(character.name, revision) { settings.label(character.name) }
            val provider = remember(character.name, revision) { settings.providerFor(character.name) }
            val isActive = character.name in active
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text(provider, fontSize = 12.sp)
                    }
                    IconButton(onClick = { Announcer.speak(context, "Tes suara. " + CustomPhrases.announcement(context, 150_000, character), character) }) { Icon(Icons.Filled.PlayCircle, "Tes $label") }
                    IconButton(onClick = { expanded = character.name }) { Icon(Icons.Filled.Edit, "Edit $label") }
                    androidx.compose.material3.Switch(checked = isActive, onCheckedChange = { enabled ->
                        val next = if (enabled) active + character.name else active - character.name
                        if (next.isEmpty()) message = "Minimal satu suara harus aktif."
                        else { settings.saveProvider(character.name, provider); active = next; store.activeNames = next; message = "${next.size} suara aktif" }
                    })
                }
            }
        }

    }
    expanded?.let { name ->
        val character = Characters.byName(name)
        var label by remember(name) { mutableStateOf(settings.label(name)) }
        var provider by remember(name) { mutableStateOf(settings.providerFor(name)) }
        var slot by remember(name, provider) { mutableStateOf(settings.preferredSlot(name, provider)) }
        var id by remember(name, provider) { mutableStateOf(settings.id(provider, name)) }
        var note by remember(name) { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { expanded = null }) {
            LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Text("Edit suara", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                item { OutlinedTextField(label, { label = it.take(40) }, label = { Text("Nama suara") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { listOf("Android", "ElevenLabs", "Fish Audio").forEach { option -> FilterChip(selected = provider == option, onClick = { provider = option }, label = { Text(option, fontSize = 11.sp) }) } } }
                if (provider != "Android") {
                    item { OutlinedTextField(id, { id = it }, label = { Text("Voice ID / Reference ID") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { TextButton(onClick = { val options = listOf(0) + settings.configuredSlots(provider); slot = options[(options.indexOf(slot) + 1).mod(options.size)] }) { Text("API: ${if (slot == 0) "Otomatis" else "Key $slot"} · Ganti") } }
                }
                item {
                    fun save(): Boolean {
                        if (provider != "Android" && !id.trim().matches(Regex("[A-Za-z0-9_-]{1,128}"))) { note = "Isi Voice ID yang valid."; return false }
                        settings.saveProvider(name, provider); settings.saveLabel(name, label)
                        if (provider != "Android") { settings.saveId(provider, name, id); settings.savePreferredSlot(name, provider, slot) }
                        revision++; return true
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { if (save()) expanded = null }) { Text("Simpan") }
                        OutlinedButton(onClick = { if (save()) { Announcer.speak(context, "Tes suara. " + CustomPhrases.announcement(context, 150_000, character), character); note = "Tersimpan • tes dimulai" } }) { Text("Simpan & Tes") }
                    }
                    Text(note, fontSize = 12.sp)
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

}

@Composable
private fun SimulatorScreen(store: Store, onChanged: () -> Unit) {
    val context = LocalContext.current
    var amountText by remember { mutableStateOf("50000") }
    var message by remember { mutableStateOf("") }
    val samples = listOf(10_000L, 35_000L, 75_000L, 150_000L, 300_000L, 450_000L)
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Simulator Pembayaran", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                "SIMULASI: tidak masuk total transaksi asli. Batas QRIS toko Rp500.000; " +
                    "nominal di atas itu tetap diumumkan sebagai Tier 6 dan ditandai.",
                fontSize = 13.sp
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                samples.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { sample ->
                            FilterChip(
                                selected = amountText == sample.toString(),
                                onClick = { amountText = sample.toString() },
                                label = { Text(formatRupiah(sample)) }
                            )
                        }
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                label = { Text("Nominal (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val amount = amountText.toLongOrNull()
                    if (amount == null || amount <= 0) {
                        message = "Isi nominal yang benar dulu ya."
                    } else {
                        store.addTransaction(
                            Transaction(
                                timestamp = System.currentTimeMillis(),
                                amount = amount,
                                simulation = true,
                                overLimit = amount > Tier.STORE_LIMIT
                            )
                        )
                        val character = store.nextCharacter(simulation = true)
                        Announcer.speak(context, "Simulasi. " + CustomPhrases.announcement(context, amount, character), character)
                        message = "Simulasi ${formatRupiah(amount)} • " +
                            "Tier ${Tier.forAmount(amount).number} ${Tier.forAmount(amount).label}"
                        onChanged()
                    }
                }
            ) { Text("Simulasikan Pembayaran Masuk") }
            if (message.isNotEmpty()) Text(message)
        }
    }
}

@Composable
private fun MenuScreen(
    theme: String, font: String, uiStyle: String,
    onApi: () -> Unit, onSimulator: () -> Unit, onBusiness: () -> Unit, onLicense: () -> Unit, onPhrases: () -> Unit,
    onTheme: (String) -> Unit, onFont: (String) -> Unit, onUiStyle: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Pengaturan", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        if (BuildConfig.IS_OWNER) item { OutlinedButton(onClick = onPhrases, modifier = Modifier.fillMaxWidth()) { Text("Kalimat custom & tes bebas") } }
        item { OutlinedButton(onClick = onLicense, modifier = Modifier.fillMaxWidth()) { Text("Lisensi pelanggan") } }
        item { OutlinedButton(onClick = onBusiness, modifier = Modifier.fillMaxWidth()) { Text("Profil toko & PIN admin") } }
        item { Button(onClick = onApi, modifier = Modifier.fillMaxWidth()) { Text("Kelola API Key") } }
        item { OutlinedButton(onClick = onSimulator, modifier = Modifier.fillMaxWidth()) { Text("Simulator pembayaran") } }
        item {
            SettingGroup(
                "Tema", listOf("Pixel Material You", "Premium Emas", "Emerald Gelap", "Terang Bersih"),
                theme, onTheme
            )
        }
        item {
            SettingGroup(
                "Font", listOf("Pixel", "Plus Jakarta Sans", "Elegan Serif", "Monospace Angka"),
                font, onFont
            )
        }
        item {
            SettingGroup(
                "Gaya UI", listOf("Google Pixel", "Premium", "Minimalis"),
                uiStyle, onUiStyle
            )
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Tier Nominal", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Tier.values().forEach { tier ->
                        Text("Tier ${tier.number} • ${tier.rangeLabel} • ${tier.label}")
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Phase 08: kelola API utama dan cadangan di Pengaturan. Key terenkripsi. Cloud gagal akan memakai Android TTS.",
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingGroup(
    title: String, options: List<String>, selected: String, onSelect: (String) -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            options.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { option ->
                        FilterChip(
                            selected = selected == option,
                            onClick = { onSelect(option) },
                            label = { Text(option) }
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun VoiceProviderPanel() {
    val context = LocalContext.current
    val settings = remember { VoiceSettings(context) }
    var provider by remember { mutableStateOf("ElevenLabs") }
    var slot by remember(provider) { mutableStateOf(1) }
    var key by remember(provider, slot) { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var revision by remember { mutableStateOf(0) }
    var advanced by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val slots = remember(provider, revision) { settings.configuredSlots(provider) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Pengaturan API", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ElevenLabs", "Fish Audio").forEach { option ->
                    FilterChip(selected = provider == option, onClick = { provider = option; message = ""; confirmDelete = false }, label = { Text(option) })
                }
            }
            Text("${slots.size} key tersimpan • cadangan otomatis", fontSize = 12.sp)
            val visibleSlots = if (advanced) (1..10).toList() else (listOf(1,2) + slots + slot).distinct().sorted()
            visibleSlots.chunked(3).forEach { group ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    group.forEach { n -> FilterChip(selected = slot == n, onClick = { slot = n; message = ""; confirmDelete = false }, label = { Text("Key $n${if (n in slots) " ✓" else ""}") }) }
                }
            }
            OutlinedButton(onClick = { advanced = !advanced }) { Text(if (advanced) "Lebih sedikit" else "Tambah slot API") }
            Text(if (slot in slots) "Key $slot tersimpan • ${settings.usage(provider,slot)} percobaan API" else "Key $slot belum diisi", fontSize = 12.sp)
            OutlinedTextField(value = key, onValueChange = { key = it; confirmDelete = false }, label = { Text("Masukkan API key") }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            Button(enabled = key.isNotBlank(), onClick = {
                message = runCatching { settings.saveKey(provider, key, slot); key = ""; revision++; "Key tersimpan" }.getOrDefault("Gagal menyimpan key")
            }, modifier = Modifier.fillMaxWidth()) { Text("Simpan") }
            if (slot in slots) OutlinedButton(onClick = {
                if (!confirmDelete) confirmDelete = true else {
                    message = runCatching { settings.saveKey(provider, "", slot); revision++; "Key dihapus" }.getOrDefault("Gagal menghapus key")
                    key = ""; confirmDelete = false
                }
            }) { Text(if (confirmDelete) "Konfirmasi hapus" else "Hapus key") }
            Text(message, fontSize = 12.sp)
            Text("Key 1 utama. Cadangan digunakan untuk key tidak valid atau gangguan server tertentu. Batas kuota tidak dilewati. Tes melalui menu suara.", fontSize = 12.sp)
        }
    }
}
