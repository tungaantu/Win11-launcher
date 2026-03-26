package com.tap.win11launcher

import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.PaintDrawable
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.RectShape

object WallpaperUtils {

    data class WallpaperInfo(
        val id: String,
        val label: String,
        val colors: IntArray
    )

    val builtInWallpapers = listOf(
        WallpaperInfo("win11_blue", "Windows Blue", intArrayOf(
            Color.parseColor("#FF001845"),
            Color.parseColor("#FF0353A4"),
            Color.parseColor("#FF023E7D")
        )),
        WallpaperInfo("win11_sunrise", "Sunrise", intArrayOf(
            Color.parseColor("#FF0F0C29"),
            Color.parseColor("#FF302B63"),
            Color.parseColor("#FF24243E")
        )),
        WallpaperInfo("win11_bloom", "Bloom", intArrayOf(
            Color.parseColor("#FF1A2980"),
            Color.parseColor("#FF26D0CE"),
            Color.parseColor("#FF1A2980")
        )),
        WallpaperInfo("win11_sunset", "Sunset", intArrayOf(
            Color.parseColor("#FFFC466B"),
            Color.parseColor("#FF3F5EFB"),
            Color.parseColor("#FF1A1A2E")
        )),
        WallpaperInfo("win11_forest", "Forest", intArrayOf(
            Color.parseColor("#FF0B3D0B"),
            Color.parseColor("#FF1B5E20"),
            Color.parseColor("#FF004D40")
        )),
        WallpaperInfo("win11_ocean", "Ocean", intArrayOf(
            Color.parseColor("#FF0D324D"),
            Color.parseColor("#FF7F5A83"),
            Color.parseColor("#FF0D324D")
        )),
        WallpaperInfo("win11_aurora", "Aurora", intArrayOf(
            Color.parseColor("#FF0F2027"),
            Color.parseColor("#FF203A43"),
            Color.parseColor("#FF2C5364")
        )),
        WallpaperInfo("win11_lavender", "Lavender", intArrayOf(
            Color.parseColor("#FF2E1437"),
            Color.parseColor("#FF6B3FA0"),
            Color.parseColor("#FF3C1053")
        )),
        WallpaperInfo("win11_midnight", "Midnight", intArrayOf(
            Color.parseColor("#FF0C0C1D"),
            Color.parseColor("#FF1A1A2E"),
            Color.parseColor("#FF16213E")
        )),
        WallpaperInfo("win11_warm", "Warm", intArrayOf(
            Color.parseColor("#FF2C3E50"),
            Color.parseColor("#FFFD746C"),
            Color.parseColor("#FFFF9068")
        ))
    )

    fun getBuiltInWallpaper(id: String): Drawable {
        val info = builtInWallpapers.find { it.id == id } ?: builtInWallpapers[0]
        return GradientDrawable(GradientDrawable.Orientation.TL_BR, info.colors)
    }

    fun getWallpaperThumbnail(id: String): Drawable {
        return getBuiltInWallpaper(id)
    }
}
