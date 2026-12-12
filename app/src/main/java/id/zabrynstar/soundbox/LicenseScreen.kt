package id.zabrynstar.soundbox

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

@Composable
fun LicenseScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val license = remember { LicenseStore(context) }
    val clipboard = LocalClipboardManager.current
    var token by remember { mutableStateOf("") }
    var expiry by remember { mutableStateOf(license.expiry()) }
    var plan by remember { mutableStateOf(license.plan()) }
    val handler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    var message by remember { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { TextButton(onClick = onBack) { Text("‹ Pengaturan") }; Text("Lisensi pelanggan", style = MaterialTheme.typography.headlineSmall) }
        item { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) {
            Text(if (!license.configured()) "Mode pengembangan / konfigurasi belum lengkap" else if (expiry != null) "Paket ${plan ?: "-"} aktif" else "Lisensi belum aktif / kedaluwarsa", style = MaterialTheme.typography.titleMedium)
            Text(expiry?.let { "Berlaku hingga " + DateFormat.getDateTimeInstance().format(Date(it)) } ?: if (!license.configured()) "Kunci publik penerbit belum dipasang saat build." else "Pengumuman Android tetap berjalan.")
        } } }
        item { Text("Kode perangkat"); OutlinedButton(onClick = { clipboard.setText(AnnotatedString(license.device())); message = "Kode disalin." }) { Text("Salin kode perangkat") } }
        item { Text("Basic · Rp15.000 / 30 hari"); Text("Premium · Rp35.000 / 30 hari (kredit API terpisah)") }
        if (license.online()) { item { Button(onClick = { license.refreshAsync(true) { result -> handler.post { expiry = license.expiry(); plan = license.plan(); message = result } } }) { Text("Sinkronkan lisensi") }; Text("Masa berlaku yang ditampilkan adalah lease lokal, maksimal 24 jam.") } }
        if (!license.online()) item { OutlinedTextField(token, { token = it.take(4096) }, label = { Text("Kode aktivasi") }, modifier = Modifier.fillMaxWidth(), minLines = 2) }
        if (!license.online()) item { Button(enabled = license.configured() && token.isNotBlank(), onClick = { if (license.activate(token)) { expiry = license.expiry(); plan = license.plan(); token = ""; message = "Lisensi berhasil diaktifkan." } else message = "Kode tidak valid, kedaluwarsa, atau untuk perangkat lain." }) { Text("Aktifkan") } }
        item { Text(message); Text("Lisensi mengatur akses suara cloud. Riwayat dan pengumuman lokal tidak diblokir.", style = MaterialTheme.typography.bodySmall) }
    }
}
