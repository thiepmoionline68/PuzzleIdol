package com.ls.entertainment.puzzleidol.data.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.provider.Settings
import com.ls.entertainment.puzzleidol.data.image.CropRect
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class WallpaperTarget(val flags: Int) {
    HOME(WallpaperManager.FLAG_SYSTEM),
    LOCK(WallpaperManager.FLAG_LOCK),
    BOTH(WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK),
}

interface Wallpapers {
    /** False on devices and work profiles that do not let an app change the wallpaper. */
    val allowed: Boolean

    /** True when the phone draws its own pictures over the lock screen wallpaper. */
    val lockScreenCovered: Boolean

    /** Sets [crop] of [image], scaled to the screen size; false leaves the old wallpaper. */
    suspend fun set(image: Bitmap, crop: CropRect, width: Int, height: Int, target: WallpaperTarget): Boolean
}

class SystemWallpapers @Inject constructor(
    @ApplicationContext private val context: Context,
) : Wallpapers {
    private val manager = WallpaperManager.getInstance(context)

    override val allowed: Boolean
        get() = manager.isWallpaperSupported && manager.isSetWallpaperAllowed

    // Xiaomi's Wallpaper Carousel. An app may read this setting but not change it.
    override val lockScreenCovered: Boolean
        get() = try {
            Settings.Secure.getString(context.contentResolver, "lock_screen_magazine_status") == "1"
        } catch (_: SecurityException) {
            false
        }

    override suspend fun set(
        image: Bitmap,
        crop: CropRect,
        width: Int,
        height: Int,
        target: WallpaperTarget,
    ): Boolean = withContext(Dispatchers.Default) {
        try {
            val cut = Bitmap.createBitmap(image, crop.x, crop.y, crop.width, crop.height)
            val sized = Bitmap.createScaledBitmap(cut, width, height, true)
            manager.setBitmap(sized, null, true, target.flags) != 0
        } catch (_: Exception) {
            false // IOException, or a vendor's own refusal
        }
    }
}
