package com.ykatchou.ylauncher.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class NiagaraWaveMathTest {

    @Test
    fun `computeWaveTransform returns peak inward shift and scale at fingerY`() {
        val rightHand = computeWaveTransform(
            itemCenterY = 300f,
            fingerY = 300f,
            waveRadiusPx = 100f,
            maxShiftPx = 40f,
            leftHandMode = false,
        )
        assertEquals(-40f, rightHand.translationX, 0.001f)
        assertEquals(1.45f, rightHand.scale, 0.001f)
        assertEquals(1f, rightHand.alpha, 0.001f)

        val leftHand = computeWaveTransform(
            itemCenterY = 300f,
            fingerY = 300f,
            waveRadiusPx = 100f,
            maxShiftPx = 40f,
            leftHandMode = true,
        )
        assertEquals(40f, leftHand.translationX, 0.001f)
        assertEquals(1.45f, leftHand.scale, 0.001f)
    }

    @Test
    fun `computeWaveTransform drops to zero shift and neutral scale outside waveRadius`() {
        val outside = computeWaveTransform(
            itemCenterY = 500f,
            fingerY = 300f,
            waveRadiusPx = 100f,
            maxShiftPx = 40f,
            leftHandMode = false,
        )
        assertEquals(0f, outside.translationX, 0.001f)
        assertEquals(1f, outside.scale, 0.001f)
        assertEquals(0.68f, outside.alpha, 0.001f)
    }

    @Test
    fun `computeWaveTransform follows smooth raised cosine at half radius`() {
        val mid = computeWaveTransform(
            itemCenterY = 350f,
            fingerY = 300f,
            waveRadiusPx = 100f,
            maxShiftPx = 40f,
            leftHandMode = false,
        )
        assertEquals(-20f, mid.translationX, 0.01f)
        assertEquals(1.225f, mid.scale, 0.01f)
    }

    @Test
    fun `railIndexForY clamps out of bounds coordinates and handles empty rail`() {
        assertEquals(-1, railIndexForY(100f, 500f, 0))
        assertEquals(0, railIndexForY(-50f, 500f, 10))
        assertEquals(9, railIndexForY(600f, 500f, 10))
        assertEquals(5, railIndexForY(275f, 500f, 10))
    }
}
