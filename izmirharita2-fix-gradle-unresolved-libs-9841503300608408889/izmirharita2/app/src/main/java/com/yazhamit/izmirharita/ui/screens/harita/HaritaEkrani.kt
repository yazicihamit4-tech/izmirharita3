package com.yazhamit.izmirharita.ui.screens.harita

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.location.Location
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.maps.android.compose.*
import com.yazhamit.izmirharita.R
import com.yazhamit.izmirharita.model.Sinyal
import com.yazhamit.izmirharita.utils.FlashLightUtil.flashLightEffect
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.File
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HaritaEkrani(onComplete: () -> Unit) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState()
    var showSheet by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    // Anlık Konum
    var currentLocation by remember { mutableStateOf<LatLng?>(null) }
    var hasLocationPermission by remember { mutableStateOf(false) }

    // Lifecycle aware olarak location provider almak uygulamanın çökmesini engeller
    val fusedLocationClient = remember(context) {
        LocationServices.getFusedLocationProviderClient(context)
    }

    // İzin Durumu Kontrolü (Açılışta)
    LaunchedEffect(Unit) {
        hasLocationPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    // Form
    var yorum by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val karsiyakaMerkez = LatLng(38.4552, 27.1235)
    val karsiyakaBounds = LatLngBounds(
        LatLng(38.4410, 27.0850), // Güney-Batı (Örn: Mavişehir ucu)
        LatLng(38.4850, 27.1650)  // Kuzey-Doğu (Örn: Yamanlar tarafı)
    )

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(karsiyakaMerkez, 13f)
    }

    // Haritada Görünen Sinyaller
    var haritaSinyalleri by remember { mutableStateOf<List<Sinyal>>(emptyList()) }

    LaunchedEffect(Unit) {
        try {
            val snapshot = FirebaseFirestore.getInstance().collection("sinyaller").get().await()
            haritaSinyalleri = snapshot.toObjects(Sinyal::class.java)
        } catch (e: Exception) {
            e.printStackTrace()
            // Hata loglaması çökme engellemek için
            Log.e("HaritaEkrani", "Firestore fetch error: ${e.message}")
        }
    }

    // Resim Seçiciler
    var tempUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        photoUri = uri
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            photoUri = tempUri
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            try {
                fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
                    if (location != null) {
                        currentLocation = LatLng(location.latitude, location.longitude)
                        showSheet = true
                    } else {
                        Toast.makeText(context, "Konum alınamadı, lütfen GPS'i kontrol edin.", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: SecurityException) {
                e.printStackTrace()
            } catch (e: Exception) {
                e.printStackTrace()
                Log.e("HaritaEkrani", "Location error: ${e.message}")
            }
        } else {
            Toast.makeText(context, "Konum izni gerekli!", Toast.LENGTH_SHORT).show()
        }
    }

    fun getBitmapDescriptorFromVector(context: Context, vectorResId: Int): BitmapDescriptor? {
        val drawable = ContextCompat.getDrawable(context, vectorResId) ?: return null
        drawable.setBounds(0, 0, drawable.intrinsicWidth, drawable.intrinsicHeight)
        val bitmap = Bitmap.createBitmap(drawable.intrinsicWidth, drawable.intrinsicHeight, Bitmap.Config.ARGB_8888)
        drawable.draw(Canvas(bitmap))
        return BitmapDescriptorFactory.fromBitmap(bitmap)
    }

    val yelkenliIcon = remember(context) { getBitmapDescriptorFromVector(context, R.drawable.ic_yelkenli_pin) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Not: Compose içinde doğrudan GoogleMap etrafında try-catch desteklenmez.
        // Crash'i önlemek için cameraPositionState, state hoisting ve try-catch callback'leri kullanılır.
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(
                isMyLocationEnabled = hasLocationPermission,
                latLngBoundsForCameraTarget = karsiyakaBounds,
                minZoomPreference = 12f
            ),
            onMapLoaded = {
                Log.d("HaritaEkrani", "Harita başarıyla yüklendi.")
            }
        ) {
            haritaSinyalleri.forEach { sinyal ->
                Marker(
                    state = MarkerState(position = LatLng(sinyal.lat, sinyal.lng)),
                    title = "Sinyal: ${sinyal.durum}",
                    snippet = sinyal.aciklama,
                    icon = yelkenliIcon
                )
            }
        }

        Button(
            onClick = {
                permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.CAMERA))
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
                .height(64.dp)
                .fillMaxWidth(0.7f),
            shape = RoundedCornerShape(32.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
        ) {
            Icon(Icons.Filled.Place, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
            Text("KONUMU SEÇ VE BİLDİR", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        if (showSheet) {
            ModalBottomSheet(onDismissRequest = { showSheet = false }, sheetState = sheetState) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("Detayları Bildir", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                    Text(
                        text = "Konumunuz otomatik olarak alındı.\nEnlem: ${currentLocation?.latitude?.toString()?.take(7)} Boylam: ${currentLocation?.longitude?.toString()?.take(7)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )

                    // Fotoğraf Alanı
                    if (photoUri != null) {
                        AsyncImage(
                            model = photoUri,
                            contentDescription = "Seçilen Fotoğraf",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                        )
                        TextButton(onClick = { photoUri = null }) { Text("Fotoğrafı Kaldır", color = Color.Red) }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Button(onClick = { galleryLauncher.launch("image/*") }) {
                                Text("Galeriden Seç")
                            }
                            Button(onClick = {
                                try {
                                    val photoFile = File(context.cacheDir, "sinyal_${UUID.randomUUID()}.jpg")
                                    tempUri = FileProvider.getUriForFile(context, "${context.packageName}.provider", photoFile)
                                    cameraLauncher.launch(tempUri!!)
                                } catch (e: Exception) {
                                    Log.e("HaritaEkrani", "Camera file error: ${e.message}")
                                    Toast.makeText(context, "Kamera başlatılamadı.", Toast.LENGTH_SHORT).show()
                                }
                            }) {
                                Text("Kamera ile Çek")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = yorum,
                        onValueChange = { yorum = it },
                        label = { Text("Sorunu detaylı açıklayın (En az 20 karakter)*") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4
                    )

                    var isSubmitting by remember { mutableStateOf(false) }
                    Button(
                        onClick = {
                            if (yorum.length < 20) {
                                Toast.makeText(context, "Lütfen en az 20 karakterlik açıklama girin.", Toast.LENGTH_SHORT).show()
                            } else {
                                isSubmitting = true
                                coroutineScope.launch {
                                    try {
                                        var uploadedImageUrl: String? = null
                                        if (photoUri != null) {
                                            val storageRef = FirebaseStorage.getInstance().reference.child("sinyal_fotograflari/${UUID.randomUUID()}.jpg")
                                            storageRef.putFile(photoUri!!).await()
                                            uploadedImageUrl = storageRef.downloadUrl.await().toString()
                                        }

                                        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: "anonim"
                                        val yeniSinyal = Sinyal(
                                            id = UUID.randomUUID().toString(),
                                            userId = userId,
                                            lat = currentLocation?.latitude ?: 0.0,
                                            lng = currentLocation?.longitude ?: 0.0,
                                            aciklama = yorum,
                                            photoUri = uploadedImageUrl
                                        )

                                        FirebaseFirestore.getInstance().collection("sinyaller")
                                            .document(yeniSinyal.id)
                                            .set(yeniSinyal).await()

                                        Toast.makeText(context, "Sinyal Çakıldı! Ekiplerimize iletildi.", Toast.LENGTH_LONG).show()
                                        flashLightEffect(context, coroutineScope)
                                        showSheet = false
                                        yorum = ""
                                        photoUri = null
                                    } catch (e: Exception) {
                                        Log.e("FirebaseUpload", "Upload hatasi", e)
                                        Toast.makeText(context, "Gönderim Hatası: ${e.message}", Toast.LENGTH_LONG).show()
                                    } finally {
                                        isSubmitting = false
                                    }
                                }
                            }
                        },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("SİNYAL ÇAK", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }
}
