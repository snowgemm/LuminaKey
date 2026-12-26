package com.example

import android.app.Application
import com.example.data.LuminaCrashGuard

/** Điểm khởi động chung của tiến trình: cài lớp Tự bảo vệ trước cả Activity lẫn dịch vụ bàn phím. */
class LuminaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        LuminaCrashGuard.install(this)
    }
}
