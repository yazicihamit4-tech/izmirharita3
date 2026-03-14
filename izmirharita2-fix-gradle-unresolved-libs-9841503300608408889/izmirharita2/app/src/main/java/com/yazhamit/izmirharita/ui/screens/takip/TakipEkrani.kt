package com.yazhamit.izmirharita.ui.screens.takip

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.yazhamit.izmirharita.model.Sinyal
import kotlinx.coroutines.tasks.await

@Composable
fun TakipEkrani() {
    val userId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    var bildirimler by remember { mutableStateOf<List<Sinyal>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        try {
            val snapshot = FirebaseFirestore.getInstance().collection("sinyaller")
                .whereEqualTo("userId", userId)
                .get().await()
            // Firestore Composite Index gereksinimini aşmak için sıralamayı istemci tarafında (Client-side) yapıyoruz
            bildirimler = snapshot.toObjects(Sinyal::class.java).sortedByDescending { it.timestamp }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            isLoading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Bildirimlerim",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        } else if (bildirimler.isEmpty()) {
            Text("Henüz bir sinyal çakmadınız.", color = Color.Gray)
        } else {
            bildirimler.forEach { sinyal ->
                val durumRengi = when (sinyal.durum) {
                    "Çözüldü" -> Color(0xFF4CAF50)
                    "Bildirildi" -> Color(0xFF03A9F4)
                    else -> Color(0xFFFFA000)
                }
                BildirimKarti(
                    konum = "Enlem: ${sinyal.lat.toString().take(6)}...",
                    sorun = sinyal.aciklama,
                    durum = sinyal.durum,
                    adminMesaji = sinyal.adminCevap.ifEmpty { "Henüz yanıtlanmadı." },
                    durumRengi = durumRengi
                )
            }
        }
    }
}

@Composable
fun BildirimKarti(konum: String, sorun: String, durum: String, adminMesaji: String, durumRengi: Color) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(konum, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = durumRengi.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = durum,
                        color = durumRengi,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 12.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("Sizin Bildiriminiz: $sorun", style = MaterialTheme.typography.bodyMedium)

            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Yetkili Yanıtı:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(adminMesaji, style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
                }
            }
        }
    }
}
