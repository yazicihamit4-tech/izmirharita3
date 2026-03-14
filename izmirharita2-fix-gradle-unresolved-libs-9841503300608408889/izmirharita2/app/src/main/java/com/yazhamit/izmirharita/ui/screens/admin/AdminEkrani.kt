package com.yazhamit.izmirharita.ui.screens.admin

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.yazhamit.izmirharita.model.Sinyal
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun AdminEkrani() {
    var tumSinyaller by remember { mutableStateOf<List<Sinyal>>(emptyList()) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    fun fetchSinyaller() {
        coroutineScope.launch {
            try {
                val snapshot = FirebaseFirestore.getInstance().collection("sinyaller")
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .get().await()
                tumSinyaller = snapshot.toObjects(Sinyal::class.java)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    LaunchedEffect(Unit) {
        fetchSinyaller()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Admin Paneli - Tüm Sinyaller",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        tumSinyaller.forEach { sinyal ->
            AdminBildirimKarti(sinyal = sinyal, onGuncelle = { id, durum, cevap ->
                coroutineScope.launch {
                    try {
                        FirebaseFirestore.getInstance().collection("sinyaller").document(id)
                            .update(mapOf("durum" to durum, "adminCevap" to cevap)).await()
                        Toast.makeText(context, "Güncellendi", Toast.LENGTH_SHORT).show()
                        fetchSinyaller() // Listeyi yenile
                    } catch (e: Exception) {
                        Toast.makeText(context, "Hata: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            })
        }
    }
}

@Composable
fun AdminBildirimKarti(sinyal: Sinyal, onGuncelle: (String, String, String) -> Unit) {
    var cevap by remember(sinyal.adminCevap) { mutableStateOf(sinyal.adminCevap) }
    var seciliDurum by remember(sinyal.durum) { mutableStateOf(sinyal.durum) }
    val durumlar = listOf("İnceleniyor", "Bildirildi", "Çözüldü")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Konum: ${sinyal.lat}, ${sinyal.lng}", fontSize = 12.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Sorun: ${sinyal.aciklama}", fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))

            if (sinyal.photoUri != null) {
                AsyncImage(
                    model = sinyal.photoUri,
                    contentDescription = null,
                    modifier = Modifier.height(100.dp).fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Durum Seçici
            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                durumlar.forEach { d ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = (seciliDurum == d),
                            onClick = { seciliDurum = d }
                        )
                        Text(d, fontSize = 12.sp)
                    }
                }
            }

            OutlinedTextField(
                value = cevap,
                onValueChange = { cevap = it },
                label = { Text("Kullanıcıya Cevap Yazın") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = { onGuncelle(sinyal.id, seciliDurum, cevap) }) {
                Text("Güncelle ve İlet")
            }
        }
    }
}
