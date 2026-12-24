package com.example.ui.voice

/**
 * Body-language poses Vani can show on the voice home screen using dedicated pose artwork.
 */
enum class VaniGesture {
    NONE,
    WAVE,
    THUMBS_UP,
    NOD_YES,
    NAMASTE,
    SALUTE,
    CELEBRATE,
    PROUD,
    SURPRISED,
    READ,
    SHY,
    LOVE,
    SLEEPY,
    IDEA,
    SORRY,
    MUSIC,
    SEARCH,
    OFFER;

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
        private val proud = Regex(
            "(गर्व|कमाल|शानदार|लाजवाब|सुपर|kamaal|kamal|shandar|\\b(proud|legend|superb|nailed it|crushed it)\\b)"
        )
        private val surprised = Regex(
            "(अरे वाह|सच में|ओह|चौंक|हैरान|are wah|sach mein|\\b(wow|whoa|omg|oh my god|really|surprised)\\b)"
        )
        private val love = Regex(
            "(प्यार|लव|बहुत पसंद|दिल से|pyaar|pyar|\\b(love|i love you|heart)\\b)"
        )
        private val shy = Regex(
            "(शर्मा|शर्म|सुंदर|प्यारी|क्यूट|sharma|\\b(shy|blush|cute|pretty|beautiful|sweet)\\b)"
        )
        private val sleepy = Regex(
            "(नींद|शुभ रात्रि|गुड नाइट|सो जा|थक|neend|shubh ratri|so ja|\\b(sleep|sleepy|tired|good night|goodnight)\\b)"
        )
        private val sorry = Regex(
            "(माफ़|माफ|सॉरी|गलती|क्षमा|maaf|galti|kshama|\\b(sorry|apologize|my bad|oops)\\b)"
        )
        private val music = Regex(
            "(गाना|गीत|संगीत|म्यूज़िक|म्यूजिक|भजन|gaana|gana|bhajan|play music|play a song|play song|\\b(music|song|songs)\\b)"
        )
        private val search = Regex(
            "(ढूँढ|ढूंढ|खोज|सर्च|गूगल|मौसम|समाचार|खबर|dhoond|khoj|\\b(search|find|google|weather|news|lookup)\\b)"
        )
        private val read = Regex(
            "(पढ़|किताब|कहानी|पुस्तक|लेख|सारांश|padh|kitab|kahani|\\b(read|book|story|article|summary)\\b)"
        )
        private val idea = Regex(
            "(आइडिया|विचार|सुझाव|उपाय|सलाह|sujhav|vichar|\\b(idea|suggest|suggestion|tip|tips|brainstorm)\\b)"
        )
        private val offer = Regex(
            "(मदद|सहायता|सेवा|madad|sahayata|\\b(help|offer|assist)\\b)"
        )

        /** The gesture that fits what the user said, or null when nothing special applies. */
        fun fromUserText(text: String): VaniGesture? {
            val t = text.lowercase().trim()
            return when {
                t.isEmpty() -> null
                howAreYou.containsMatchIn(t) -> SALUTE
                sorry.containsMatchIn(t) -> SORRY
                sleepy.containsMatchIn(t) -> SLEEPY
                bye.containsMatchIn(t) -> WAVE
                surprised.containsMatchIn(t) -> SURPRISED
                love.containsMatchIn(t) -> LOVE
                shy.containsMatchIn(t) -> SHY
                proud.containsMatchIn(t) -> PROUD
                celebrate.containsMatchIn(t) -> CELEBRATE
                music.containsMatchIn(t) -> MUSIC
                search.containsMatchIn(t) -> SEARCH
                read.containsMatchIn(t) -> READ
                idea.containsMatchIn(t) -> IDEA
                greeting.containsMatchIn(t) -> NAMASTE
                thanks.containsMatchIn(t) -> NAMASTE
                offer.containsMatchIn(t) -> OFFER
                else -> null
            }
        }
    }
}
