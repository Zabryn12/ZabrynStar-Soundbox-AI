package id.zabrynstar.soundbox

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun PinField(value: String, onChange: (String) -> Unit, label: String) {
    OutlinedTextField(value, { onChange(it.filter { c -> c in '0'..'9' }.take(6)) },
        label = { Text(label) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        visualTransformation = PasswordVisualTransformation())
}

@Composable
fun AdminUnlockDialog(admin: AdminSettings, onDismiss: () -> Unit, onSuccess: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AlertDialog(onDismissRequest = { if (!busy) onDismiss() }, title = { Text("Akses admin") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Masukkan PIN pemilik toko. Pengumuman pembayaran tetap berjalan.")
            PinField(pin, { pin = it }, "PIN 6 digit")
            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        } }, confirmButton = { Button(enabled = !busy && PinHash.valid(pin), onClick = {
            busy = true
            scope.launch {
                val ok = withContext(Dispatchers.IO) { runCatching { admin.verify(pin) }.getOrDefault(false) }
                busy = false
                if (ok) onSuccess() else { pin = ""; error = if (admin.remainingSeconds() > 0) "Terlalu banyak percobaan. Tunggu ${admin.remainingSeconds()} detik." else "PIN salah." }
            }
        }) { Text("Buka") } }, dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Batal") } })
}

@Composable
fun AdminScreen(admin: AdminSettings, storeName: String, onName: (String) -> Unit,
                enabled: Boolean, onEnabled: (Boolean) -> Unit, onBack: () -> Unit) {
    var name by remember(storeName) { mutableStateOf(storeName) }
    var old by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { TextButton(onClick = onBack) { Text("‹ Pengaturan") }; Text("Profil bisnis", style = MaterialTheme.typography.headlineSmall) }
        item { OutlinedTextField(name, { name = it.take(40) }, label = { Text("Nama toko") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(enabled = name.isNotBlank(), onClick = { if (admin.saveStoreName(name)) { onName(admin.storeName()); message = "Nama toko tersimpan." } else message = "Gagal menyimpan." }) { Text("Simpan nama") } }
        item { HorizontalDivider(); Text(if (enabled) "PIN admin aktif" else "PIN admin belum aktif", style = MaterialTheme.typography.titleMedium)
            Text("Karyawan tetap dapat melihat beranda dan riwayat. Menu suara dan pengaturan dilindungi PIN. Simpan PIN dengan aman; belum ada pemulihan online.") }
        if (enabled) item { PinField(old, { old = it }, "PIN saat ini") }
        item { PinField(pin, { pin = it }, "PIN baru (6 digit)"); PinField(confirm, { confirm = it }, "Ulangi PIN baru") }
        item { Button(enabled = !busy && PinHash.valid(pin) && pin == confirm && (!enabled || PinHash.valid(old)), onClick = {
            busy = true; scope.launch {
                val ok = withContext(Dispatchers.IO) { runCatching { admin.changePin(old,pin) }.getOrDefault(false) }
                busy = false; old = ""; pin = ""; confirm = ""
                if (ok) { onEnabled(true); message = "PIN aktif." } else message = "Gagal. Periksa PIN saat ini atau tunggu jika terkunci."
            }
        }) { Text(if (enabled) "Ubah PIN" else "Aktifkan PIN") } }
        if (enabled) item { OutlinedButton(enabled = !busy && PinHash.valid(old), onClick = {
            busy = true; scope.launch {
                val ok = withContext(Dispatchers.IO) { runCatching { admin.disable(old) }.getOrDefault(false) }
                busy = false; old = ""
                if (ok) { onEnabled(false); message = "PIN dinonaktifkan." } else message = "PIN salah atau akses terkunci."
            }
        }) { Text("Nonaktifkan PIN") } }
        item { Text(message); Text("Proteksi lokal antarmuka, bukan lisensi atau keamanan perangkat terhadap pemilik akses root.", style = MaterialTheme.typography.bodySmall) }
    }
}
