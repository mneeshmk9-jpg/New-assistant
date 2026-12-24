package com.example.ui.voice

/**
 * Body-language poses Vani can show on the voice home screen using dedicated pose artwork.
 */
enum class VaniGesture {
    NONE, WAVE, THUMBS_UP, NOD_YES, NAMASTE, SALUTE, CELEBRATE;

    companion object {
        private val greeting = Regex(
            "(नमस्ते|नमस्कार|प्रणाम|सुप्रभात|शुभ संध्या|हेलो|हैलो|namaste|namaskar|good morning|good evening|\\b(hi|hello|hey)\\b)"
        )
        private val howAreYou = Regex(
            "(हाल-चाल|हाल चाल|क्या हाल|कैसे हो|कैसी हो|कैसे हैं|how are you|kaise ho|kaisi ho|kya haal|hal chal|haal chaal)"
        )
        private val thanks = Regex("(धन्यवाद|शुक्रिया|thank you|thanks|shukriya|dhanyavad)")
        private val bye = Regex("(अलविदा|बाय|फिर मिलेंगे|good bye|goodbye|\\bbye\\b|alvida)")
        private val celebrate = Regex(
            "(शाबाश|वाह|बढ़िया|ज़बरदस्त|जबरदस्त|बधाई|shabash|zabardast|badhai|\\b(yay|hooray|bravo|congrats|congratulations|awesome|well done|great job|good job)\\b)"
        )

        /** The gesture that fits what the user said, or null when nothing special applies. */
        fun fromUserText(text: String): VaniGesture? {
            val t = text.lowercase().trim()
            return when {
                t.isEmpty() -> null
                howAreYou.containsMatchIn(t) -> SALUTE
                celebrate.containsMatchIn(t) -> CELEBRATE
                greeting.containsMatchIn(t) -> NAMASTE
                thanks.containsMatchIn(t) -> NAMASTE
                bye.containsMatchIn(t) -> WAVE
                else -> null
            }
        }
    }
}
