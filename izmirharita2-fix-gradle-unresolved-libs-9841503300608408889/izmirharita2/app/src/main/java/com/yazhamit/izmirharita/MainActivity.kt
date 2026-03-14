package com.yazhamit.izmirharita

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.google.firebase.FirebaseApp
import com.yazhamit.izmirharita.ui.navigation.UygulamaNavigasyonu
import com.yazhamit.izmirharita.ui.theme.IzmirharitaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            FirebaseApp.initializeApp(this)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        setContent {
            IzmirharitaTheme {
                UygulamaNavigasyonu()
            }
        }
    }
}
