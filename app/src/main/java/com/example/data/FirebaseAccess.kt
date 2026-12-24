package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser

/** Null khi bản cài không có cấu hình Firebase: mọi nơi coi như chưa đăng nhập. */
fun firebaseAuthOrNull(): FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()

fun currentFirebaseUser(): FirebaseUser? = firebaseAuthOrNull()?.currentUser
