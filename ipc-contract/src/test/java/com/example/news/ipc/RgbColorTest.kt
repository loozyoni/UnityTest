package com.example.news.ipc

import android.os.Parcel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RgbColorTest {

    @Test
    fun rejectsOutOfRangeChannels() {
        assertThrows(IllegalArgumentException::class.java) { RgbColor(-1, 0, 0) }
        assertThrows(IllegalArgumentException::class.java) { RgbColor(256, 0, 0) }
        assertThrows(IllegalArgumentException::class.java) { RgbColor(0, -1, 0) }
        assertThrows(IllegalArgumentException::class.java) { RgbColor(0, 256, 0) }
        assertThrows(IllegalArgumentException::class.java) { RgbColor(0, 0, -1) }
        assertThrows(IllegalArgumentException::class.java) { RgbColor(0, 0, 256) }
    }

    @Test
    fun roundTripsThroughParcel() {
        val original = RgbColor(195, 186, 177)
        val parcel = Parcel.obtain()
        try {
            original.writeToParcel(parcel, 0)
            parcel.setDataPosition(0)
            val restored = RgbColor.CREATOR.createFromParcel(parcel)
            assertEquals(original, restored)
        } finally {
            parcel.recycle()
        }
    }
}
