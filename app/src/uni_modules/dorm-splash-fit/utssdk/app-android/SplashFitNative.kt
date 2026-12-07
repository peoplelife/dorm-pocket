package com.dormpocket.splashfit

import android.app.Activity
import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import io.dcloud.common.DHInterface.SplashView
import io.dcloud.WebAppActivity
import java.util.WeakHashMap

object SplashFitNative {
    private var installed = false
    private val pending = WeakHashMap<Activity, Pair<View, ViewTreeObserver.OnPreDrawListener>>()
    private val prepared = WeakHashMap<Activity, Boolean>()

    @JvmStatic fun install(application: Application) {
        if (installed) return
        installed = true
        application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, state: Bundle?) = watch(activity)
            override fun onActivityResumed(activity: Activity) = watch(activity)
            override fun onActivityDestroyed(activity: Activity) {
                stopWatching(activity)
                prepared.remove(activity)
            }
            override fun onActivityPaused(activity: Activity) = stopWatching(activity)
            override fun onActivityStarted(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) {}
        })
    }

    @JvmStatic fun prepare(activity: Activity) {
        activity.runOnUiThread {
            install(activity.application)
            watch(activity)
        }
    }

    private fun watch(activity: Activity) {
        if (activity !is WebAppActivity || pending.containsKey(activity) || prepared.containsKey(activity)) return
        val decor = activity.window.decorView
        val deadline = SystemClock.uptimeMillis() + 10000
        val listener = ViewTreeObserver.OnPreDrawListener {
            // SDK 的普通 PNG 背景默认 FILL；只替换启动图，保持自动关闭等行为。
            if (fitSplash(decor)) {
                prepared[activity] = true
                stopWatching(activity)
            } else if (SystemClock.uptimeMillis() >= deadline) {
                prepared[activity] = true
                stopWatching(activity)
                Log.w("DormSplashFit", "Native splash not found; verify the packaged DCloud runtime")
            }
            true
        }
        pending[activity] = decor to listener
        decor.viewTreeObserver.addOnPreDrawListener(listener)
        fitSplash(decor)
    }

    private fun stopWatching(activity: Activity) {
        val (view, listener) = pending.remove(activity) ?: return
        if (view.viewTreeObserver.isAlive) view.viewTreeObserver.removeOnPreDrawListener(listener)
    }

    internal fun fitSplash(view: View): Boolean {
        if (view is SplashView) {
            val background = view.background
            if (background is CoverDrawable) return true
            if (background is BitmapDrawable) {
                view.background = CoverDrawable(background.bitmap)
                return true
            }
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                if (fitSplash(view.getChildAt(index))) return true
            }
        }
        return false
    }

    private class CoverDrawable(private val bitmap: Bitmap) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val matrix = Matrix()

        override fun onBoundsChange(bounds: Rect) {
            if (bounds.isEmpty) return
            val crop = CenterCrop.calculate(bitmap.width, bitmap.height, bounds.width(), bounds.height())
            matrix.setScale(crop.scale, crop.scale)
            matrix.postTranslate(bounds.left + crop.offsetX, bounds.top + crop.offsetY)
        }

        override fun draw(canvas: Canvas) {
            if (bounds.isEmpty) return
            val checkpoint = canvas.save()
            canvas.clipRect(bounds)
            canvas.drawBitmap(bitmap, matrix, paint)
            canvas.restoreToCount(checkpoint)
        }

        override fun setAlpha(alpha: Int) { paint.alpha = alpha; invalidateSelf() }
        override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter; invalidateSelf() }
        @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
