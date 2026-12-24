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
    fun expressiveAndTaskPhrasesMapToPoses() {
        assertEquals(VaniGesture.PROUD, VaniGesture.fromUserText("कमाल कर दिया"))
        assertEquals(VaniGesture.SURPRISED, VaniGesture.fromUserText("अरे वाह, सच में?"))
        assertEquals(VaniGesture.READ, VaniGesture.fromUserText("एक कहानी सुनाओ"))
        assertEquals(VaniGesture.SHY, VaniGesture.fromUserText("you are so cute"))
        assertEquals(VaniGesture.LOVE, VaniGesture.fromUserText("love you Vani"))
        assertEquals(VaniGesture.SLEEPY, VaniGesture.fromUserText("good night Vani"))
        assertEquals(VaniGesture.IDEA, VaniGesture.fromUserText("कोई अच्छा आइडिया दो"))
        assertEquals(VaniGesture.SORRY, VaniGesture.fromUserText("sorry meri galti"))
        assertEquals(VaniGesture.MUSIC, VaniGesture.fromUserText("play a song"))
        assertEquals(VaniGesture.SEARCH, VaniGesture.fromUserText("आज का मौसम कैसा है"))
        assertEquals(VaniGesture.OFFER, VaniGesture.fromUserText("can you help me"))
    }

    @Test
    fun ordinaryRequestsDoNothing() {
        assertNull(VaniGesture.fromUserText("कल सुबह छह बजे का अलार्म लगाओ"))
        assertNull(VaniGesture.fromUserText("this is a longer sentence about shipping"))
        assertNull(VaniGesture.fromUserText("   "))
    }
}
