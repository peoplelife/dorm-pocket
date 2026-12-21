package com.dormpocket.splashfit

import kotlin.math.max

internal data class CenterCrop(val scale: Float, val offsetX: Float, val offsetY: Float) {
    companion object {
        fun calculate(imageWidth: Int, imageHeight: Int, width: Int, height: Int): CenterCrop {
            require(imageWidth > 0 && imageHeight > 0 && width > 0 && height > 0)
            val scale = max(width.toFloat() / imageWidth, height.toFloat() / imageHeight)
            return CenterCrop(scale, (width - imageWidth * scale) / 2f,
                (height - imageHeight * scale) / 2f)
        }
    }
}
