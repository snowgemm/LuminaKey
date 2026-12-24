package com.example

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas

/** Vẽ cửa sổ ra bitmap. captureToImage bị treo trên Robolectric ở máy này nên vẽ thẳng cây View. */
internal fun screenshot(activity: Activity): Bitmap {
    val view = activity.window.decorView
    val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
    view.draw(Canvas(bitmap))
    return bitmap
}
