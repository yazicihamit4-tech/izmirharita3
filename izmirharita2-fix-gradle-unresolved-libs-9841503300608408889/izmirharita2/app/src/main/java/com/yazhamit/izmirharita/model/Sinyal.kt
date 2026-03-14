package com.yazhamit.izmirharita.model

data class Sinyal(
    val id: String = "",
    val userId: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val aciklama: String = "",
    val photoUri: String? = null,
    val durum: String = "İnceleniyor", // İnceleniyor, Bildirildi, Çözüldü
    val adminCevap: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
