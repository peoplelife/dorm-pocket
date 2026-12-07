package com.dormpocket.splashfit

import kotlin.math.abs

fun main() {
    // A 9:20 viewport must cover the screen with the same horizontal/vertical scale.
    val tall = CenterCrop.calculate(1024, 2304, 1080, 2400)
    check(abs(tall.scale - 1.0546875f) < 0.00001f)
    check(abs(tall.offsetX) < 0.00001f)
    check(abs(tall.offsetY - (-15f)) < 0.00001f)
    // A tablet crops above/below; it must never squeeze the scene to fit.
    val tablet = CenterCrop.calculate(1024, 2304, 1536, 2048)
    check(tablet.scale == 1.5f && tablet.offsetX == 0f && tablet.offsetY == -704f)
    for ((width, height) in listOf(480 to 762, 720 to 1600, 1080 to 1920, 1080 to 2400,
            1440 to 3200, 1170 to 2532, 1536 to 2048, 2400 to 1080)) {
        val crop = CenterCrop.calculate(1024, 2304, width, height)
        check(crop.offsetX <= 0.001f && crop.offsetY <= 0.001f)
        check(1024 * crop.scale + crop.offsetX >= width - 0.001f)
        check(2304 * crop.scale + crop.offsetY >= height - 0.001f)
        check(abs(crop.offsetX * 2 + 1024 * crop.scale - width) < 0.001f)
        check(abs(crop.offsetY * 2 + 2304 * crop.scale - height) < 0.001f)
    }
    println("PASS: uniform center crop covers 8 phone/tablet/landscape sizes without stretching")
}