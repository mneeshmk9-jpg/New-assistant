package com.example

import com.example.ui.voice.VaniGesture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VaniGestureTest {
    @Test
    fun greetingGivesNamaste() {
        assertEquals(VaniGesture.NAMASTE, VaniGesture.fromUserText("नमस्ते वाणी"))
        assertEquals(VaniGesture.NAMASTE, VaniGesture.fromUserText("Hello Vani"))
        assertEquals(VaniGesture.NAMASTE, VaniGesture.fromUserText("hey vani"))
    }

    @Test
    fun howAreYouGivesSalute() {
        assertEquals(VaniGesture.SALUTE, VaniGesture.fromUserText("क्या हाल-चाल है"))
        assertEquals(VaniGesture.SALUTE, VaniGesture.fromUserText("Vani kaise ho aap"))
        assertEquals(VaniGesture.SALUTE, VaniGesture.fromUserText("hello, how are you?"))
    }

    @Test
    fun thanksAndByeAreHandled() {
        assertEquals(VaniGesture.NAMASTE, VaniGesture.fromUserText("धन्यवाद"))
        assertEquals(VaniGesture.WAVE, VaniGesture.fromUserText("ok bye"))
    }

    @Test
    fun celebratePhrasesGiveCelebrate() {
        assertEquals(VaniGesture.CELEBRATE, VaniGesture.fromUserText("शाबाश वाणी!"))
        assertEquals(VaniGesture.CELEBRATE, VaniGesture.fromUserText("Awesome, great job"))
        assertEquals(VaniGesture.CELEBRATE, VaniGesture.fromUserText("बधाई हो"))
    }

    @Test
    fun ordinaryRequestsDoNothing() {
        assertNull(VaniGesture.fromUserText("कल सुबह छह बजे का अलार्म लगाओ"))
        assertNull(VaniGesture.fromUserText("this is a longer sentence about shipping"))
        assertNull(VaniGesture.fromUserText("   "))
    }
}
