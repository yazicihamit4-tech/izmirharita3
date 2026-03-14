package com.yazhamit.izmirharita.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

// Karşıyaka Teması Renkleri (Kırmızı ve Yeşil)
val KarsiyakaColorScheme = lightColorScheme(
    primary = Color(0xFFD32F2F), // Kırmızı
    onPrimary = Color.White,
    secondary = Color(0xFF388E3C), // Yeşil
    onSecondary = Color.White,
    tertiary = Color(0xFF1B5E20), // Koyu Yeşil (Vurgular)
    background = Color(0xFFFDF0F0), // Çok Açık Kırmızımsı Arkaplan
    surface = Color.White,
    onSurface = Color(0xFF212121)
)

@Composable
fun IzmirharitaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = KarsiyakaColorScheme) {
        Surface(modifier = Modifier, color = MaterialTheme.colorScheme.background) {
            content()
        }
    }
}
