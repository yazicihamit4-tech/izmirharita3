package com.yazhamit.izmirharita.ui.navigation

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.yazhamit.izmirharita.ui.screens.admin.AdminEkrani
import com.yazhamit.izmirharita.ui.screens.harita.HaritaEkrani
import com.yazhamit.izmirharita.ui.screens.lobi.LobiEkrani
import com.yazhamit.izmirharita.ui.screens.takip.TakipEkrani
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import android.util.Log

@Composable
fun UygulamaNavigasyonu() {
    var mevcutEkran by remember { mutableStateOf(Ekran.LOBI) }
    var currentUser by remember { mutableStateOf(FirebaseAuth.getInstance().currentUser) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Admin giriş dialog kontrolü
    var showAdminDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Üst Bar - Profil Durumu
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (mevcutEkran != Ekran.LOBI) {
                    IconButton(onClick = { mevcutEkran = Ekran.LOBI }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = Color.White)
                    }
                } else {
                    TextButton(onClick = { showAdminDialog = true }) {
                        Text(
                            text = "Sinyal 35.5",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }

                if (currentUser == null) {
                    // Uygulama açılışında otomatik anonim giriş yap (Google Sign-in yerine)
                    LaunchedEffect(Unit) {
                        try {
                            val auth = FirebaseAuth.getInstance()
                            if (auth.currentUser == null) {
                                auth.signInAnonymously().await()
                                currentUser = auth.currentUser
                                Log.d("Auth", "Anonim giriş yapıldı: ${currentUser?.uid}")
                            } else {
                                currentUser = auth.currentUser
                            }
                        } catch (e: Exception) {
                            Log.e("Auth", "Anonim giriş hatası", e)
                        }
                    }
                } else {
                    // Sağ üstte kullanıcı id'sinin ufak bir parçası veya durumu
                    Text(
                        text = "Aktif (Anonim)",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        if (showAdminDialog) {
            var username by remember { mutableStateOf("") }
            var password by remember { mutableStateOf("") }
            var isLoggingIn by remember { mutableStateOf(false) }

            AlertDialog(
                onDismissRequest = { showAdminDialog = false },
                title = { Text("Yetkili Girişi") },
                text = {
                    Column {
                        OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Kullanıcı Adı") })
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Şifre") }
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            isLoggingIn = true
                            coroutineScope.launch {
                                try {
                                    val doc = FirebaseFirestore.getInstance()
                                        .collection("admin_config")
                                        .document("credentials")
                                        .get()
                                        .await()

                                    val dbUser = doc.getString("username")
                                    val dbPass = doc.getString("password")

                                    if (dbUser == username && dbPass == password) {
                                        mevcutEkran = Ekran.ADMIN
                                        showAdminDialog = false
                                        Toast.makeText(context, "Admin Paneline Hoşgeldiniz", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Hatalı Kullanıcı Adı veya Şifre", Toast.LENGTH_SHORT).show()
                                    }
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Bağlantı kurulamadı veya Hatalı Giriş", Toast.LENGTH_LONG).show()
                                } finally {
                                    isLoggingIn = false
                                }
                            }
                        },
                        enabled = !isLoggingIn
                    ) {
                        Text("Giriş")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAdminDialog = false }) { Text("İptal") }
                }
            )
        }

        // Ana İçerik Değişimi
        Box(modifier = Modifier.fillMaxSize()) {
            when (mevcutEkran) {
                Ekran.LOBI -> LobiEkrani(
                    isLoggedIn = currentUser != null,
                    onNavigateToHarita = { mevcutEkran = Ekran.HARITA },
                    onNavigateToTakip = { mevcutEkran = Ekran.TAKIP }
                )
                Ekran.HARITA -> HaritaEkrani { mevcutEkran = Ekran.LOBI }
                Ekran.TAKIP -> TakipEkrani()
                Ekran.ADMIN -> AdminEkrani()
            }
        }
    }
}
