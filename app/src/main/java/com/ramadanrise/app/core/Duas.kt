package com.ramadanrise.app.core

import java.time.DayOfWeek
import java.time.LocalDate

enum class DuaCat(val label: Tx, val emoji: String) {
    RAMADAN(Tx("Ramadan", "رمضان"), "🌙"),
    AFTER_SALAH(Tx("After salah", "نماز کے بعد"), "🕌"),
    MORNING_EVENING(Tx("Morning & evening", "صبح و شام"), "🌅"),
    SLEEP(Tx("Sleep", "سونے کی دعائیں"), "🌜"),
    DHIKR(Tx("Dhikr", "ذکر"), "📿"),
    QURANIC(Tx("From the Quran", "قرآنی دعائیں"), "📖"),
    DAILY(Tx("Daily life", "روزمرہ"), "🏠"),
}

data class Dua(
    val id: String,
    val cat: DuaCat,
    val title: Tx,
    val arabic: String,
    val transliteration: String,
    val meaning: Tx,
    /** Where it comes from: the verse, or the hadith collection and number (sunnah.com numbering). */
    val source: Tx,
    /** Its virtue (fazilat), as the cited verse or hadith gives it. */
    val virtue: Tx? = null,
    val whenTo: Tx? = null,
    /** Suggested repetitions; above 1 shows a counter. */
    val count: Int = 1,
    /** The source online (sunnah.com or quran.com). */
    val link: String? = null,
    /** Grading or custom notes, so nothing weak is presented as strong. */
    val note: Tx? = null,
    /** Repeated as dhikr, so it opens a counter. */
    val dhikr: Boolean = false,
)

/**
 * The dua library. Hadith references follow sunnah.com numbering and were checked there;
 * gradings are given where scholars differ. Have a local scholar review before release.
 */
object Duas {
    private fun r(en: String, ur: String) = Tx(en, ur)

    private val ashraNote = r(
        "Reciting it in this part of Ramadan is a South Asian custom. Dividing Ramadan into mercy, forgiveness and freedom from the Fire comes from a narration scholars grade weak; every day of Ramadan is a time for all three.",
        "رمضان کے اس حصے میں اسے پڑھنا برصغیر کی روایت ہے۔ رمضان کو رحمت، مغفرت اور نجات میں تقسیم کرنے والی روایت کو علماء ضعیف کہتے ہیں؛ رمضان کا ہر دن ان تینوں کا وقت ہے۔",
    )

    private const val AYAT_KURSI =
        "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ"

    private const val BAQARAH_END =
        "آمَنَ الرَّسُولُ بِمَا أُنزِلَ إِلَيْهِ مِن رَّبِّهِ وَالْمُؤْمِنُونَ ۚ كُلٌّ آمَنَ بِاللَّهِ وَمَلَائِكَتِهِ وَكُتُبِهِ وَرُسُلِهِ لَا نُفَرِّقُ بَيْنَ أَحَدٍ مِّن رُّسُلِهِ ۚ وَقَالُوا سَمِعْنَا وَأَطَعْنَا ۖ غُفْرَانَكَ رَبَّنَا وَإِلَيْكَ الْمَصِيرُ ۞ لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا ۚ لَهَا مَا كَسَبَتْ وَعَلَيْهَا مَا اكْتَسَبَتْ ۗ رَبَّنَا لَا تُؤَاخِذْنَا إِن نَّسِينَا أَوْ أَخْطَأْنَا ۚ رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَا إِصْرًا كَمَا حَمَلْتَهُ عَلَى الَّذِينَ مِن قَبْلِنَا ۚ رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهِ ۖ وَاعْفُ عَنَّا وَاغْفِرْ لَنَا وَارْحَمْنَا ۚ أَنتَ مَوْلَانَا فَانصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ"

    val all: List<Dua> = listOf(
        // ------------------------------------------------------------- Ramadan
        Dua(
            "sehri_niyyah", DuaCat.RAMADAN,
            r("Intention for the fast (Sehri)", "روزے کی نیت (سحری)"),
            "وَبِصَوْمِ غَدٍ نَّوَيْتُ مِنْ شَهْرِ رَمَضَانَ",
            "Wa bi-sawmi ghadin nawaitu min shahri Ramadan",
            r("I intend to keep tomorrow's fast of the month of Ramadan.", "میں نے ماہِ رمضان کے کل کے روزے کی نیت کی۔"),
            r("A common South Asian wording; the intention itself is in the heart.", "برصغیر میں رائج الفاظ؛ اصل نیت دل کا ارادہ ہے۔"),
            virtue = r(
                "“Eat sahur, for there is blessing in sahur.” (Sahih al-Bukhari 1923, Sahih Muslim 1095)",
                "”سحری کھاؤ، کیونکہ سحری میں برکت ہے۔“ (صحیح بخاری 1923، صحیح مسلم 1095)",
            ),
            whenTo = r("At Sehri, before dawn.", "سحری کے وقت، فجر سے پہلے۔"),
            link = "https://sunnah.com/bukhari:1923",
        ),
        Dua(
            "iftar_sunnah", DuaCat.RAMADAN,
            r("Dua after breaking the fast", "روزہ کھولنے کے بعد کی دعا"),
            "ذَهَبَ الظَّمَأُ وَابْتَلَّتِ الْعُرُوقُ وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ",
            "Dhahaba az-zama'u wabtallatil-'urooqu wa thabatal-ajru in sha' Allah",
            r(
                "The thirst is gone, the veins are moistened, and the reward is confirmed, if Allah wills.",
                "پیاس بجھ گئی، رگیں تر ہو گئیں، اور ان شاء اللہ اجر ثابت ہو گیا۔",
            ),
            r("Sunan Abi Dawud 2357 (hasan)", "سنن ابی داؤد 2357 (حسن)"),
            virtue = r(
                "“The fasting person has two joys: one when he breaks his fast, and one when he meets his Lord.” (Sahih al-Bukhari 1904, Sahih Muslim 1151)",
                "”روزہ دار کے لیے دو خوشیاں ہیں: ایک افطار کے وقت اور ایک اپنے رب سے ملاقات کے وقت۔“ (صحیح بخاری 1904، صحیح مسلم 1151)",
            ),
            whenTo = r("Right after breaking the fast with dates or water.", "کھجور یا پانی سے روزہ کھولنے کے فوراً بعد۔"),
            link = "https://sunnah.com/abudawud:2357",
        ),
        Dua(
            "iftar_popular", DuaCat.RAMADAN,
            r("Iftar dua (widely recited)", "افطار کی دعا (عام طور پر پڑھی جانے والی)"),
            "اللَّهُمَّ إِنِّي لَكَ صُمْتُ وَبِكَ آمَنْتُ وَعَلَيْكَ تَوَكَّلْتُ وَعَلَى رِزْقِكَ أَفْطَرْتُ",
            "Allahumma inni laka sumtu wa bika amantu wa 'alayka tawakkaltu wa 'ala rizqika aftartu",
            r(
                "O Allah, I fasted for You, I believe in You, I put my trust in You, and I break my fast with Your provision.",
                "اے اللہ! میں نے تیرے لیے روزہ رکھا، تجھ پر ایمان لایا، تجھ پر بھروسہ کیا، اور تیرے رزق سے افطار کیا۔",
            ),
            r("The shorter wording is in Sunan Abi Dawud 2358", "مختصر الفاظ سنن ابی داؤد 2358 میں ہیں"),
            whenTo = r("At the time of breaking the fast.", "روزہ کھولتے وقت۔"),
            link = "https://sunnah.com/abudawud:2358",
            note = r(
                "Abu Dawud 2358 is a mursal report, which many scholars grade weak. The dua after breaking the fast (Abu Dawud 2357) is better established; either is fine as a personal dua.",
                "ابو داؤد 2358 مرسل روایت ہے جسے کئی علماء ضعیف کہتے ہیں۔ روزہ کھولنے کے بعد کی دعا (ابو داؤد 2357) زیادہ ثابت ہے؛ ذاتی دعا کے طور پر دونوں پڑھی جا سکتی ہیں۔",
            ),
        ),
        Dua(
            "iftar_host", DuaCat.RAMADAN,
            r("When someone gives you iftar", "جب کوئی افطار کرائے"),
            "أَفْطَرَ عِنْدَكُمُ الصَّائِمُونَ وَأَكَلَ طَعَامَكُمُ الْأَبْرَارُ وَصَلَّتْ عَلَيْكُمُ الْمَلَائِكَةُ",
            "Aftara 'indakumus-sa'imun, wa akala ta'amakumul-abrar, wa sallat 'alaykumul-mala'ikah",
            r(
                "May fasting people break their fast with you, may the righteous eat your food, and may the angels pray for you.",
                "روزہ دار تمہارے ہاں افطار کریں، نیک لوگ تمہارا کھانا کھائیں، اور فرشتے تمہارے لیے رحمت کی دعا کریں۔",
            ),
            r("Sunan Abi Dawud 3854", "سنن ابی داؤد 3854"),
            virtue = r(
                "“Whoever gives iftar to a fasting person earns the same reward, without the fasting person's reward being reduced at all.” (Jami at-Tirmidhi 807)",
                "”جو کسی روزہ دار کو افطار کرائے اسے بھی اتنا ہی اجر ملتا ہے، اور روزہ دار کے اجر میں کوئی کمی نہیں ہوتی۔“ (جامع ترمذی 807)",
            ),
            whenTo = r("When someone hosts you for iftar.", "جب کوئی آپ کو افطار کرائے۔"),
            link = "https://sunnah.com/abudawud:3854",
        ),
        Dua(
            "laylatul_qadr", DuaCat.RAMADAN,
            r("Laylatul Qadr dua", "شبِ قدر کی دعا"),
            "اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي",
            "Allahumma innaka 'afuwwun tuhibbul-'afwa fa'fu 'anni",
            r("O Allah, You are Pardoning and You love to pardon, so pardon me.", "اے اللہ! تو بہت معاف کرنے والا ہے، معاف کرنے کو پسند کرتا ہے، پس مجھے معاف فرما دے۔"),
            r("Jami at-Tirmidhi 3513", "جامع ترمذی 3513"),
            virtue = r(
                "Aishah asked what to say if she found Laylatul Qadr, and the Prophet ﷺ taught her this. That night “is better than a thousand months” (Quran 97:3).",
                "حضرت عائشہؓ نے پوچھا کہ اگر شبِ قدر پا لوں تو کیا کہوں؟ نبی ﷺ نے یہ دعا سکھائی۔ یہ رات ”ہزار مہینوں سے بہتر ہے“ (القرآن 97:3)۔",
            ),
            whenTo = r("The last ten nights of Ramadan, especially the odd nights.", "رمضان کی آخری دس راتیں، خاص طور پر طاق راتیں۔"),
            link = "https://sunnah.com/tirmidhi:3513",
        ),
        Dua(
            "new_moon", DuaCat.RAMADAN,
            r("On seeing the new moon", "نیا چاند دیکھنے کی دعا"),
            "اللَّهُمَّ أَهْلِلْهُ عَلَيْنَا بِالْيُمْنِ وَالْإِيمَانِ وَالسَّلَامَةِ وَالْإِسْلَامِ رَبِّي وَرَبُّكَ اللَّهُ",
            "Allahumma ahlilhu 'alayna bil-yumni wal-iman, was-salamati wal-islam. Rabbi wa rabbuk-Allah",
            r(
                "O Allah, let this moon rise over us with blessing and faith, safety and Islam. My Lord and your Lord is Allah.",
                "اے اللہ! اس چاند کو ہم پر برکت، ایمان، سلامتی اور اسلام کے ساتھ طلوع فرما۔ (اے چاند) میرا اور تیرا رب اللہ ہے۔",
            ),
            r("Jami at-Tirmidhi 3451", "جامع ترمذی 3451"),
            virtue = r("The Prophet ﷺ said this whenever he saw the new crescent.", "نبی ﷺ جب نیا چاند دیکھتے تو یہ دعا پڑھتے۔"),
            whenTo = r("On seeing a new moon, including the Ramadan and Eid crescents.", "نیا چاند دیکھ کر، رمضان اور عید کے چاند سمیت۔"),
            link = "https://sunnah.com/tirmidhi:3451",
        ),
        Dua(
            "ashra1", DuaCat.RAMADAN,
            r("First Ashra (Mercy)", "پہلا عشرہ (رحمت)"),
            "رَبِّ اغْفِرْ وَارْحَمْ وَأَنْتَ خَيْرُ الرَّاحِمِينَ",
            "Rabbighfir warham wa anta khayrur-rahimeen",
            r("My Lord, forgive and have mercy, for You are the best of those who show mercy.", "اے میرے رب! بخش دے اور رحم فرما، اور تو سب سے بہتر رحم کرنے والا ہے۔"),
            r("Quran 23:118", "القرآن 23:118"),
            whenTo = r("Days 1–10 of Ramadan, by custom.", "رمضان کے پہلے دس دن، روایتاً۔"),
            link = "https://quran.com/23/118",
            note = ashraNote,
        ),
        Dua(
            "ashra2", DuaCat.RAMADAN,
            r("Second Ashra (Forgiveness)", "دوسرا عشرہ (مغفرت)"),
            "أَسْتَغْفِرُ اللَّهَ رَبِّي مِنْ كُلِّ ذَنْبٍ وَأَتُوبُ إِلَيْهِ",
            "Astaghfirullaha rabbi min kulli dhambin wa atubu ilayh",
            r(
                "I seek forgiveness from Allah, my Lord, for every sin, and I turn to Him in repentance.",
                "میں اللہ سے، جو میرا رب ہے، ہر گناہ کی معافی مانگتا ہوں اور اسی کی طرف رجوع کرتا ہوں۔",
            ),
            r("Words of istighfar, recited by custom", "استغفار کے الفاظ، روایتاً پڑھے جاتے ہیں"),
            virtue = r("“Ask forgiveness of your Lord; He is ever Forgiving.” (Quran 71:10)", "”اپنے رب سے معافی مانگو، بے شک وہ بڑا بخشنے والا ہے۔“ (القرآن 71:10)"),
            whenTo = r("Days 11–20 of Ramadan, by custom — istighfar is good at any time.", "رمضان کے دس سے بیس تک، روایتاً — استغفار ہر وقت اچھا ہے۔"),
            note = ashraNote,
            dhikr = true,
        ),
        Dua(
            "ashra3", DuaCat.RAMADAN,
            r("Third Ashra (Freedom from the Fire)", "تیسرا عشرہ (جہنم سے نجات)"),
            "اللَّهُمَّ أَجِرْنِي مِنَ النَّارِ",
            "Allahumma ajirni minan-nar",
            r("O Allah, save me from the Fire.", "اے اللہ! مجھے آگ سے بچا لے۔"),
            r("The words appear in Sunan Abi Dawud 5079", "یہ الفاظ سنن ابی داؤد 5079 میں ہیں"),
            whenTo = r("Days 21–30 of Ramadan, by custom.", "رمضان کے آخری دس دن، روایتاً۔"),
            link = "https://sunnah.com/abudawud:5079",
            note = r(
                "Scholars differ on the chain of Abu Dawud 5079, and reciting it in the last ten days is a South Asian custom.",
                "ابو داؤد 5079 کی سند پر علماء کا اختلاف ہے، اور آخری عشرے میں اسے پڑھنا برصغیر کی روایت ہے۔",
            ),
            dhikr = true,
        ),

        // --------------------------------------------------------- After salah
        Dua(
            "after_salam", DuaCat.AFTER_SALAH,
            r("Right after the salam", "سلام پھیرنے کے بعد"),
            "أَسْتَغْفِرُ اللَّهَ، أَسْتَغْفِرُ اللَّهَ، أَسْتَغْفِرُ اللَّهَ، اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
            "Astaghfirullah, astaghfirullah, astaghfirullah. Allahumma antas-salamu wa minkas-salam, tabarakta ya dhal-jalali wal-ikram",
            r(
                "I seek Allah's forgiveness (three times). O Allah, You are Peace and from You is peace. Blessed are You, Owner of majesty and honour.",
                "میں اللہ سے معافی مانگتا ہوں (تین بار)۔ اے اللہ! تو سلامتی والا ہے اور تجھ ہی سے سلامتی ہے، تو بابرکت ہے اے جلال اور عزت والے۔",
            ),
            r("Sahih Muslim 591", "صحیح مسلم 591"),
            virtue = r(
                "When the Prophet ﷺ finished his prayer he sought forgiveness three times and then said this.",
                "نبی ﷺ نماز سے فارغ ہوتے تو تین بار استغفار کرتے، پھر یہ کلمات کہتے۔",
            ),
            whenTo = r("Immediately after every obligatory prayer.", "ہر فرض نماز کے فوراً بعد۔"),
            link = "https://sunnah.com/muslim:591",
        ),
        Dua(
            "tasbih_after", DuaCat.AFTER_SALAH,
            r("Tasbih after prayer (33 · 33 · 33)", "نماز کے بعد کی تسبیحات"),
            "سُبْحَانَ اللَّهِ · الْحَمْدُ لِلَّهِ · اللَّهُ أَكْبَرُ\nلَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
            "SubhanAllah ×33 · Alhamdulillah ×33 · Allahu Akbar ×33, then: La ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamdu wa huwa 'ala kulli shay'in qadir",
            r(
                "Glory be to Allah (33), praise be to Allah (33), Allah is the Greatest (33). Then: there is no god but Allah alone, without partner; His is the dominion and His the praise, and He has power over all things.",
                "اللہ پاک ہے (33)، تمام تعریف اللہ کے لیے ہے (33)، اللہ سب سے بڑا ہے (33)۔ پھر: اللہ کے سوا کوئی معبود نہیں، وہ اکیلا ہے، اس کا کوئی شریک نہیں، بادشاہی اور تعریف اسی کی ہے، اور وہ ہر چیز پر قادر ہے۔",
            ),
            r("Sahih Muslim 597", "صحیح مسلم 597"),
            virtue = r(
                "“Whoever says this after every prayer, his sins are forgiven even if they are like the foam of the sea.”",
                "”جو ہر نماز کے بعد یہ پڑھے، اس کے گناہ معاف کر دیے جاتے ہیں چاہے سمندر کی جھاگ کے برابر ہوں۔“",
            ),
            whenTo = r("After every obligatory prayer.", "ہر فرض نماز کے بعد۔"),
            count = 100,
            link = "https://sunnah.com/muslim:597a",
            dhikr = true,
        ),
        Dua(
            "ayat_kursi", DuaCat.AFTER_SALAH,
            r("Ayat al-Kursi", "آیت الکرسی"),
            AYAT_KURSI,
            "Allahu la ilaha illa huwal-hayyul-qayyum. La ta'khudhuhu sinatun wa la nawm. Lahu ma fis-samawati wa ma fil-ard. Man dhal-ladhi yashfa'u 'indahu illa bi-idhnih. Ya'lamu ma bayna aydihim wa ma khalfahum, wa la yuhituna bi-shay'im-min 'ilmihi illa bima sha'. Wasi'a kursiyyuhus-samawati wal-ard, wa la ya'uduhu hifzuhuma, wa huwal-'aliyyul-'azim",
            r(
                "Allah — there is no god but Him, the Ever-Living, the Sustainer of all. Neither drowsiness nor sleep overtakes Him. To Him belongs all that is in the heavens and the earth. Who can intercede with Him except by His permission? He knows what is before them and what is behind them, and they grasp nothing of His knowledge except what He wills. His Throne extends over the heavens and the earth, and guarding them does not tire Him. He is the Most High, the Most Great.",
                "اللہ، اس کے سوا کوئی معبود نہیں، وہ ہمیشہ زندہ، سب کو قائم رکھنے والا ہے۔ اسے نہ اونگھ آتی ہے نہ نیند۔ آسمانوں اور زمین میں جو کچھ ہے سب اسی کا ہے۔ کون ہے جو اس کی اجازت کے بغیر اس کے پاس سفارش کرے؟ وہ جانتا ہے جو ان کے آگے ہے اور جو ان کے پیچھے ہے، اور وہ اس کے علم میں سے کسی چیز کا احاطہ نہیں کر سکتے سوائے اس کے جو وہ چاہے۔ اس کی کرسی آسمانوں اور زمین پر محیط ہے، اور ان کی حفاظت اسے نہیں تھکاتی۔ وہ بلند، عظمت والا ہے۔",
            ),
            r("Quran 2:255", "القرآن 2:255"),
            virtue = r(
                "After every obligatory prayer: “nothing stands between him and Paradise except death” (an-Nasa'i, as-Sunan al-Kubra 9848, graded authentic by Ibn Hibban). At bedtime: a guard from Allah stays with you and no devil comes near until morning (Sahih al-Bukhari 2311).",
                "ہر فرض نماز کے بعد: ”اس کے اور جنت کے درمیان صرف موت حائل ہے“ (نسائی، السنن الکبریٰ 9848، ابن حبان نے صحیح کہا)۔ سوتے وقت: صبح تک اللہ کی طرف سے ایک محافظ ساتھ رہتا ہے اور شیطان قریب نہیں آتا (صحیح بخاری 2311)۔",
            ),
            whenTo = r("After every obligatory prayer and before sleeping.", "ہر فرض نماز کے بعد اور سونے سے پہلے۔"),
            link = "https://quran.com/2/255",
        ),
        Dua(
            "help_remember", DuaCat.AFTER_SALAH,
            r("Help me remember You", "اپنے ذکر میں میری مدد فرما"),
            "اللَّهُمَّ أَعِنِّي عَلَىٰ ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ",
            "Allahumma a'inni 'ala dhikrika wa shukrika wa husni 'ibadatik",
            r("O Allah, help me to remember You, to thank You, and to worship You well.", "اے اللہ! اپنے ذکر، اپنے شکر اور اپنی اچھی عبادت پر میری مدد فرما۔"),
            r("Sunan Abi Dawud 1522 (sahih, al-Albani)", "سنن ابی داؤد 1522 (صحیح، البانی)"),
            virtue = r(
                "The Prophet ﷺ took Mu'adh by the hand, said “By Allah, I love you,” and told him never to leave this dua at the end of any prayer.",
                "نبی ﷺ نے حضرت معاذؓ کا ہاتھ پکڑ کر فرمایا: ”اللہ کی قسم، میں تم سے محبت کرتا ہوں“ اور نصیحت کی کہ کسی نماز کے بعد یہ دعا نہ چھوڑنا۔",
            ),
            whenTo = r("At the end of every prayer.", "ہر نماز کے آخر میں۔"),
            link = "https://sunnah.com/abudawud:1522",
        ),

        // --------------------------------------------------- Morning & evening
        Dua(
            "sayyidul_istighfar", DuaCat.MORNING_EVENING,
            r("Sayyid al-Istighfar (master of forgiveness)", "سید الاستغفار"),
            "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَٰهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَىٰ عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ لَكَ بِذَنْبِي فَاغْفِرْ لِي، فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
            "Allahumma anta rabbi la ilaha illa ant, khalaqtani wa ana 'abduk, wa ana 'ala 'ahdika wa wa'dika mastata't, a'udhu bika min sharri ma sana't, abu'u laka bi-ni'matika 'alayya, wa abu'u laka bi-dhanbi faghfir li, fa-innahu la yaghfirudh-dhunuba illa ant",
            r(
                "O Allah, You are my Lord; there is no god but You. You created me and I am Your servant, and I keep Your covenant and promise as best I can. I seek refuge in You from the evil of what I have done. I acknowledge Your favour upon me and I acknowledge my sin, so forgive me, for none forgives sins but You.",
                "اے اللہ! تو میرا رب ہے، تیرے سوا کوئی معبود نہیں۔ تو نے مجھے پیدا کیا اور میں تیرا بندہ ہوں، اور اپنی استطاعت کے مطابق تیرے عہد اور وعدے پر قائم ہوں۔ میں اپنے کیے کی برائی سے تیری پناہ مانگتا ہوں۔ مجھ پر تیری جو نعمتیں ہیں ان کا اقرار کرتا ہوں اور اپنے گناہ کا اعتراف کرتا ہوں، پس مجھے بخش دے، کیونکہ تیرے سوا کوئی گناہوں کو نہیں بخشتا۔",
            ),
            r("Sahih al-Bukhari 6306", "صحیح بخاری 6306"),
            virtue = r(
                "Whoever says it in the day with firm faith and dies before evening is among the people of Paradise; and whoever says it at night with firm faith and dies before morning is among the people of Paradise.",
                "جو دن میں یقین کے ساتھ پڑھے اور شام سے پہلے فوت ہو جائے وہ جنتی ہے، اور جو رات میں یقین کے ساتھ پڑھے اور صبح سے پہلے فوت ہو جائے وہ بھی جنتی ہے۔",
            ),
            whenTo = r("Once in the morning and once in the evening.", "صبح ایک بار اور شام ایک بار۔"),
            link = "https://sunnah.com/bukhari:6306",
        ),
        Dua(
            "bismillah_protect", DuaCat.MORNING_EVENING,
            r("Protection for the day and night", "دن اور رات کی حفاظت"),
            "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            "Bismillahil-ladhi la yadurru ma'as-mihi shay'un fil-ardi wa la fis-sama'i wa huwas-sami'ul-'alim",
            r(
                "In the name of Allah, with whose name nothing on earth or in heaven can cause harm, and He is the All-Hearing, the All-Knowing.",
                "اللہ کے نام سے، جس کے نام کے ساتھ زمین و آسمان کی کوئی چیز نقصان نہیں پہنچا سکتی، اور وہ سب کچھ سننے والا، جاننے والا ہے۔",
            ),
            r("Jami at-Tirmidhi 3388 (hasan)", "جامع ترمذی 3388 (حسن)"),
            virtue = r(
                "Whoever says it three times in the morning and three times in the evening, nothing will harm him.",
                "جو صبح تین بار اور شام تین بار یہ پڑھے، اسے کوئی چیز نقصان نہیں پہنچائے گی۔",
            ),
            whenTo = r("Three times every morning and evening.", "ہر صبح اور شام تین بار۔"),
            count = 3,
            link = "https://sunnah.com/tirmidhi:3388",
        ),
        Dua(
            "tahlil_100", DuaCat.MORNING_EVENING,
            r("La ilaha illallah ×100", "لا الٰہ الا اللہ (100 بار)"),
            "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
            "La ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamdu wa huwa 'ala kulli shay'in qadir",
            r(
                "There is no god but Allah alone, without partner. His is the dominion and His is the praise, and He has power over all things.",
                "اللہ کے سوا کوئی معبود نہیں، وہ اکیلا ہے، اس کا کوئی شریک نہیں، بادشاہی اسی کی ہے اور تعریف اسی کے لیے ہے، اور وہ ہر چیز پر قادر ہے۔",
            ),
            r("Sahih al-Bukhari 6403", "صحیح بخاری 6403"),
            virtue = r(
                "Said 100 times in a day: the reward of freeing ten slaves, 100 good deeds written, 100 sins erased, and protection from Shaytan that day until evening.",
                "دن میں 100 بار: دس غلام آزاد کرنے کا ثواب، 100 نیکیاں لکھی جاتی ہیں، 100 گناہ مٹائے جاتے ہیں، اور اس دن شام تک شیطان سے حفاظت رہتی ہے۔",
            ),
            whenTo = r("100 times during the day, ideally in the morning.", "دن میں 100 بار، بہتر ہے صبح کے وقت۔"),
            count = 100,
            link = "https://sunnah.com/bukhari:6403",
            dhikr = true,
        ),

        // --------------------------------------------------------------- Sleep
        Dua(
            "sleep", DuaCat.SLEEP,
            r("Before sleeping", "سونے کی دعا"),
            "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
            "Bismika Allahumma amutu wa ahya",
            r("In Your name, O Allah, I die and I live.", "اے اللہ! تیرے نام کے ساتھ ہی میں مرتا ہوں اور جیتا ہوں۔"),
            r("Sahih al-Bukhari 6312", "صحیح بخاری 6312"),
            virtue = r("The Prophet ﷺ said this when he lay down to sleep.", "نبی ﷺ سونے کے لیے لیٹتے تو یہ دعا پڑھتے۔"),
            whenTo = r("When lying down to sleep.", "سونے کے لیے لیٹتے وقت۔"),
            link = "https://sunnah.com/bukhari:6312",
        ),
        Dua(
            "wake", DuaCat.SLEEP,
            r("On waking up", "جاگنے کی دعا"),
            "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ",
            "Alhamdu lillahil-ladhi ahyana ba'da ma amatana wa ilayhin-nushur",
            r(
                "All praise is for Allah, who gave us life after He caused us to die, and to Him is the return.",
                "تمام تعریف اللہ کے لیے ہے جس نے ہمیں مارنے کے بعد زندہ کیا، اور اسی کی طرف لوٹ کر جانا ہے۔",
            ),
            r("Sahih al-Bukhari 6312", "صحیح بخاری 6312"),
            virtue = r("The Prophet ﷺ said this when he woke up.", "نبی ﷺ بیدار ہوتے تو یہ دعا پڑھتے۔"),
            whenTo = r("On waking up — Sehri included.", "بیدار ہوتے ہی — سحری کے وقت بھی۔"),
            link = "https://sunnah.com/bukhari:6312",
        ),
        Dua(
            "bedtime_tasbih", DuaCat.SLEEP,
            r("Bedtime tasbih (33 · 33 · 34)", "سونے سے پہلے کی تسبیحات"),
            "سُبْحَانَ اللَّهِ · الْحَمْدُ لِلَّهِ · اللَّهُ أَكْبَرُ",
            "SubhanAllah ×33 · Alhamdulillah ×33 · Allahu Akbar ×34",
            r("Glory be to Allah (33), praise be to Allah (33), Allah is the Greatest (34).", "اللہ پاک ہے (33)، تمام تعریف اللہ کے لیے ہے (33)، اللہ سب سے بڑا ہے (34)۔"),
            r("Sahih al-Bukhari 5362, Sahih Muslim 2727", "صحیح بخاری 5362، صحیح مسلم 2727"),
            virtue = r(
                "When Fatimah asked for a servant, the Prophet ﷺ taught her and Ali to say these at bedtime and said, “This is better for you than a servant.”",
                "جب حضرت فاطمہؓ نے خادم مانگا تو نبی ﷺ نے انہیں اور حضرت علیؓ کو سوتے وقت یہ تسبیحات سکھائیں اور فرمایا: ”یہ تمہارے لیے خادم سے بہتر ہے۔“",
            ),
            whenTo = r("When going to bed.", "بستر پر جاتے وقت۔"),
            count = 100,
            link = "https://sunnah.com/bukhari:5362",
            dhikr = true,
        ),
        Dua(
            "baqarah_end", DuaCat.SLEEP,
            r("Last two verses of al-Baqarah", "سورۃ البقرہ کی آخری دو آیات"),
            BAQARAH_END,
            "Amanar-rasulu bima unzila ilayhi mir-rabbihi wal-mu'minun. Kullun amana billahi wa mala'ikatihi wa kutubihi wa rusulih, la nufarriqu bayna ahadim-mir-rusulih. Wa qalu sami'na wa ata'na, ghufranaka rabbana wa ilaykal-masir. La yukallifullahu nafsan illa wus'aha, laha ma kasabat wa 'alayha maktasabat. Rabbana la tu'akhidhna in nasina aw akhta'na. Rabbana wa la tahmil 'alayna isran kama hamaltahu 'alal-ladhina min qablina. Rabbana wa la tuhammilna ma la taqata lana bih. Wa'fu 'anna waghfir lana warhamna, anta mawlana fansurna 'alal-qawmil-kafirin",
            r(
                "The Messenger believes in what was sent down to him from his Lord, and so do the believers. Each believes in Allah, His angels, His Books and His messengers: “We make no distinction between any of His messengers.” And they say, “We hear and we obey. Your forgiveness, our Lord; to You is the return.” Allah does not burden a soul beyond what it can bear. It has the good it earned and bears the evil it did. “Our Lord, do not take us to task if we forget or make a mistake. Our Lord, do not lay on us a burden like the one You laid on those before us. Our Lord, do not burden us with more than we can bear. Pardon us, forgive us and have mercy on us. You are our Protector, so help us against the disbelieving people.”",
                "رسول اس پر ایمان لائے جو ان کے رب کی طرف سے ان پر نازل ہوا، اور مومن بھی۔ سب اللہ، اس کے فرشتوں، اس کی کتابوں اور اس کے رسولوں پر ایمان لائے: ”ہم اس کے رسولوں میں سے کسی میں فرق نہیں کرتے۔“ اور انہوں نے کہا: ”ہم نے سنا اور اطاعت کی۔ اے ہمارے رب! تیری بخشش چاہیے اور تیری ہی طرف لوٹنا ہے۔“ اللہ کسی جان پر اس کی طاقت سے زیادہ بوجھ نہیں ڈالتا۔ جو نیکی کمائی اس کا فائدہ اسی کو، اور جو برائی کی اس کا وبال اسی پر۔ ”اے ہمارے رب! اگر ہم بھول جائیں یا غلطی کریں تو ہماری گرفت نہ فرما۔ اے ہمارے رب! ہم پر ویسا بوجھ نہ ڈال جیسا ہم سے پہلے لوگوں پر ڈالا۔ اے ہمارے رب! ہم پر وہ بوجھ نہ ڈال جس کی ہم میں طاقت نہیں۔ ہمیں معاف فرما، بخش دے اور رحم فرما۔ تو ہی ہمارا مولا ہے، پس کافروں کے مقابلے میں ہماری مدد فرما۔“",
            ),
            r("Quran 2:285–286", "القرآن 2:285–286"),
            virtue = r(
                "“Whoever recites the last two verses of Surah al-Baqarah at night, they will suffice him.” (Sahih al-Bukhari 5009, Sahih Muslim 807)",
                "”جو رات کو سورۃ البقرہ کی آخری دو آیتیں پڑھے، وہ اس کے لیے کافی ہو جاتی ہیں۔“ (صحیح بخاری 5009، صحیح مسلم 807)",
            ),
            whenTo = r("At night, before sleeping.", "رات کو، سونے سے پہلے۔"),
            link = "https://quran.com/2/285-286",
        ),
        Dua(
            "mulk", DuaCat.SLEEP,
            r("Surah al-Mulk", "سورۃ الملک"),
            "تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
            "Tabarakal-ladhi bi-yadihil-mulku wa huwa 'ala kulli shay'in qadir",
            r(
                "Blessed is He in whose hand is the dominion, and He has power over all things. (The first of its 30 verses; open the full surah below.)",
                "بابرکت ہے وہ جس کے ہاتھ میں بادشاہی ہے، اور وہ ہر چیز پر قادر ہے۔ (30 آیات میں سے پہلی؛ پوری سورت نیچے سے کھولیں۔)",
            ),
            r("Quran 67 · Jami at-Tirmidhi 2891 (hasan)", "القرآن 67 · جامع ترمذی 2891 (حسن)"),
            virtue = r(
                "“A surah of the Quran with thirty verses interceded for a man until he was forgiven: Tabarakal-ladhi bi-yadihil-mulk.”",
                "”قرآن کی تیس آیتوں والی ایک سورت نے ایک شخص کی سفارش کی یہاں تک کہ اسے بخش دیا گیا: تبارک الذی بیدہ الملک۔“",
            ),
            whenTo = r("Every night before sleeping.", "ہر رات سونے سے پہلے۔"),
            link = "https://quran.com/67",
        ),

        // --------------------------------------------------------------- Dhikr
        Dua(
            "subhanallah_100", DuaCat.DHIKR,
            r("SubhanAllahi wa bihamdihi ×100", "سبحان اللہ وبحمدہ (100 بار)"),
            "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
            "SubhanAllahi wa bihamdihi",
            r("Glory be to Allah, and praise be to Him.", "اللہ پاک ہے اپنی تعریف کے ساتھ۔"),
            r("Sahih al-Bukhari 6405, Sahih Muslim 2691", "صحیح بخاری 6405، صحیح مسلم 2691"),
            virtue = r(
                "Whoever says it 100 times a day has his sins wiped away, even if they are like the foam of the sea.",
                "جو دن میں 100 بار یہ کہے اس کے گناہ مٹا دیے جاتے ہیں چاہے سمندر کی جھاگ کے برابر ہوں۔",
            ),
            whenTo = r("100 times a day, at any time.", "دن میں 100 بار، کسی بھی وقت۔"),
            count = 100,
            link = "https://sunnah.com/bukhari:6405",
            dhikr = true,
        ),
        Dua(
            "two_words", DuaCat.DHIKR,
            r("Two words heavy on the Scale", "ترازو میں بھاری دو کلمے"),
            "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
            "SubhanAllahi wa bihamdihi, SubhanAllahil-'azim",
            r("Glory be to Allah and praise be to Him; glory be to Allah, the Most Great.", "اللہ پاک ہے اپنی تعریف کے ساتھ، اللہ پاک ہے جو عظمت والا ہے۔"),
            r("Sahih al-Bukhari 6406", "صحیح بخاری 6406"),
            virtue = r(
                "“Two words light on the tongue, heavy on the Scale, and beloved to the Most Merciful.”",
                "”دو کلمے زبان پر ہلکے، ترازو میں بھاری اور رحمٰن کو محبوب ہیں۔“",
            ),
            whenTo = r("Any time — while walking, driving or waiting.", "کسی بھی وقت — چلتے، گاڑی چلاتے یا انتظار کرتے ہوئے۔"),
            link = "https://sunnah.com/bukhari:6406",
            dhikr = true,
        ),
        Dua(
            "hawqala", DuaCat.DHIKR,
            r("A treasure of Paradise", "جنت کا خزانہ"),
            "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            "La hawla wa la quwwata illa billah",
            r("There is no power and no strength except with Allah.", "اللہ کے سوا نہ کوئی طاقت ہے نہ قوت۔"),
            r("Sahih al-Bukhari 6384", "صحیح بخاری 6384"),
            virtue = r("“A treasure from the treasures of Paradise.”", "”جنت کے خزانوں میں سے ایک خزانہ۔“"),
            whenTo = r("Any time, and whenever a task feels heavy.", "کسی بھی وقت، اور جب کوئی کام بھاری لگے۔"),
            link = "https://sunnah.com/bukhari:6384",
            dhikr = true,
        ),
        Dua(
            "yunus", DuaCat.DHIKR,
            r("Dua of Yunus (in any hardship)", "دعائے یونس (ہر مشکل میں)"),
            "لَا إِلَٰهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
            "La ilaha illa anta subhanaka inni kuntu minaz-zalimin",
            r("There is no god but You, glory be to You; I have indeed been among the wrongdoers.", "تیرے سوا کوئی معبود نہیں، تو پاک ہے، بے شک میں ہی ظالموں میں سے تھا۔"),
            r("Quran 21:87 · Jami at-Tirmidhi 3505 (sahih)", "القرآن 21:87 · جامع ترمذی 3505 (صحیح)"),
            virtue = r(
                "The dua of Yunus in the belly of the whale: “No Muslim ever calls upon his Lord with it for anything but that Allah answers him.”",
                "مچھلی کے پیٹ میں حضرت یونسؑ کی دعا: ”جو مسلمان بھی کسی معاملے میں اس کے ذریعے اپنے رب کو پکارے، اللہ اس کی دعا قبول فرماتا ہے۔“",
            ),
            whenTo = r("In any hardship or need.", "ہر مشکل اور ضرورت میں۔"),
            link = "https://sunnah.com/tirmidhi:3505",
            dhikr = true,
        ),
        Dua(
            "durood", DuaCat.DHIKR,
            r("Durood Ibrahimi", "درود ابراہیمی"),
            "اللَّهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ وَعَلَىٰ آلِ مُحَمَّدٍ، كَمَا صَلَّيْتَ عَلَىٰ إِبْرَاهِيمَ وَعَلَىٰ آلِ إِبْرَاهِيمَ، إِنَّكَ حَمِيدٌ مَجِيدٌ، اللَّهُمَّ بَارِكْ عَلَىٰ مُحَمَّدٍ وَعَلَىٰ آلِ مُحَمَّدٍ، كَمَا بَارَكْتَ عَلَىٰ إِبْرَاهِيمَ وَعَلَىٰ آلِ إِبْرَاهِيمَ، إِنَّكَ حَمِيدٌ مَجِيدٌ",
            "Allahumma salli 'ala Muhammadin wa 'ala ali Muhammad, kama sallayta 'ala Ibrahima wa 'ala ali Ibrahim, innaka hamidum-majid. Allahumma barik 'ala Muhammadin wa 'ala ali Muhammad, kama barakta 'ala Ibrahima wa 'ala ali Ibrahim, innaka hamidum-majid",
            r(
                "O Allah, send prayers upon Muhammad and the family of Muhammad, as You sent prayers upon Ibrahim and the family of Ibrahim; You are Praiseworthy, Glorious. O Allah, bless Muhammad and the family of Muhammad, as You blessed Ibrahim and the family of Ibrahim; You are Praiseworthy, Glorious.",
                "اے اللہ! محمد ﷺ اور آلِ محمد پر رحمت نازل فرما، جیسے تو نے ابراہیمؑ اور آلِ ابراہیم پر رحمت نازل فرمائی، بے شک تو تعریف والا، بزرگی والا ہے۔ اے اللہ! محمد ﷺ اور آلِ محمد پر برکت نازل فرما، جیسے تو نے ابراہیمؑ اور آلِ ابراہیم پر برکت نازل فرمائی، بے شک تو تعریف والا، بزرگی والا ہے۔",
            ),
            r("Sahih al-Bukhari 3370", "صحیح بخاری 3370"),
            virtue = r(
                "“Whoever sends one blessing upon me, Allah sends ten blessings upon him.” (Sahih Muslim 408) Send it abundantly on Fridays (Sunan Abi Dawud 1047, graded sahih by al-Albani).",
                "”جو مجھ پر ایک بار درود بھیجے، اللہ اس پر دس رحمتیں نازل فرماتا ہے۔“ (صحیح مسلم 408) جمعہ کے دن کثرت سے پڑھیں (سنن ابی داؤد 1047، البانی: صحیح)۔",
            ),
            whenTo = r("Any time, in every prayer, and abundantly on Fridays.", "کسی بھی وقت، ہر نماز میں، اور جمعہ کو کثرت سے۔"),
            link = "https://sunnah.com/bukhari:3370",
            dhikr = true,
        ),

        // ------------------------------------------------------ From the Quran
        Dua(
            "rabbana_atina", DuaCat.QURANIC,
            r("Good in this world and the next", "دنیا اور آخرت کی بھلائی"),
            "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
            "Rabbana atina fid-dunya hasanatan wa fil-akhirati hasanatan wa qina 'adhaban-nar",
            r(
                "Our Lord, give us good in this world and good in the Hereafter, and protect us from the punishment of the Fire.",
                "اے ہمارے رب! ہمیں دنیا میں بھی بھلائی دے اور آخرت میں بھی بھلائی دے، اور ہمیں آگ کے عذاب سے بچا۔",
            ),
            r("Quran 2:201", "القرآن 2:201"),
            virtue = r("The dua the Prophet ﷺ made most often. (Sahih al-Bukhari 6389)", "نبی ﷺ سب سے زیادہ یہی دعا مانگا کرتے تھے۔ (صحیح بخاری 6389)"),
            whenTo = r("Any time — make it a daily habit.", "کسی بھی وقت — اسے روز کی عادت بنائیں۔"),
            link = "https://sunnah.com/bukhari:6389",
        ),
        Dua(
            "accept", DuaCat.QURANIC,
            r("Accept it from us", "ہم سے قبول فرما"),
            "رَبَّنَا تَقَبَّلْ مِنَّا ۖ إِنَّكَ أَنتَ السَّمِيعُ الْعَلِيمُ",
            "Rabbana taqabbal minna, innaka antas-sami'ul-'alim",
            r("Our Lord, accept this from us; You are the All-Hearing, the All-Knowing.", "اے ہمارے رب! ہم سے قبول فرما، بے شک تو سننے والا، جاننے والا ہے۔"),
            r("Quran 2:127", "القرآن 2:127"),
            virtue = r(
                "Ibrahim and Ismail made this dua while raising the foundations of the Kaaba — asking for acceptance even while doing a great deed.",
                "حضرت ابراہیمؑ اور حضرت اسماعیلؑ نے کعبہ کی بنیادیں اٹھاتے ہوئے یہ دعا مانگی — عظیم عمل کرتے ہوئے بھی قبولیت کی فکر۔",
            ),
            whenTo = r("After any good deed — a fast, a khatam, charity.", "ہر نیک عمل کے بعد — روزہ، ختمِ قرآن، صدقہ۔"),
            link = "https://quran.com/2/127",
        ),
        Dua(
            "knowledge", DuaCat.QURANIC,
            r("Increase me in knowledge", "میرے علم میں اضافہ فرما"),
            "رَّبِّ زِدْنِي عِلْمًا",
            "Rabbi zidni 'ilma",
            r("My Lord, increase me in knowledge.", "اے میرے رب! میرے علم میں اضافہ فرما۔"),
            r("Quran 20:114", "القرآن 20:114"),
            virtue = r("Allah taught the Prophet ﷺ to ask for more of only one thing: knowledge.", "اللہ نے نبی ﷺ کو صرف ایک چیز میں اضافہ مانگنا سکھایا: علم۔"),
            whenTo = r("Before studying, reading Quran or work.", "پڑھائی، تلاوت یا کام سے پہلے۔"),
            link = "https://quran.com/20/114",
        ),
        Dua(
            "parents", DuaCat.QURANIC,
            r("For your parents", "والدین کے لیے دعا"),
            "رَّبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا",
            "Rabbir-hamhuma kama rabbayani saghira",
            r("My Lord, have mercy on them as they raised me when I was small.", "اے میرے رب! ان دونوں پر رحم فرما جیسے انہوں نے بچپن میں میری پرورش کی۔"),
            r("Quran 17:24", "القرآن 17:24"),
            virtue = r("Allah Himself tells us to pray for our parents with these words.", "اللہ نے خود ہمیں ان الفاظ میں والدین کے لیے دعا کرنا سکھایا۔"),
            whenTo = r("Daily, and after every prayer.", "روزانہ، اور ہر نماز کے بعد۔"),
            link = "https://quran.com/17/24",
        ),
        Dua(
            "family", DuaCat.QURANIC,
            r("Coolness of our eyes", "آنکھوں کی ٹھنڈک"),
            "رَبَّنَا هَبْ لَنَا مِنْ أَزْوَاجِنَا وَذُرِّيَّاتِنَا قُرَّةَ أَعْيُنٍ وَاجْعَلْنَا لِلْمُتَّقِينَ إِمَامًا",
            "Rabbana hab lana min azwajina wa dhurriyyatina qurrata a'yunin waj'alna lil-muttaqina imama",
            r(
                "Our Lord, grant us spouses and children who are the coolness of our eyes, and make us leaders of the God-conscious.",
                "اے ہمارے رب! ہمیں ہماری بیویوں اور اولاد سے آنکھوں کی ٹھنڈک عطا فرما اور ہمیں پرہیزگاروں کا پیشوا بنا۔",
            ),
            r("Quran 25:74", "القرآن 25:74"),
            virtue = r("A dua of “the servants of the Most Merciful” described in Surah al-Furqan.", "سورۃ الفرقان میں ”رحمٰن کے بندوں“ کی دعا۔"),
            whenTo = r("For your family, any time.", "اپنے گھر والوں کے لیے، کسی بھی وقت۔"),
            link = "https://quran.com/25/74",
        ),
        Dua(
            "salah_family", DuaCat.QURANIC,
            r("Make me steadfast in prayer", "مجھے نماز قائم کرنے والا بنا"),
            "رَبِّ اجْعَلْنِي مُقِيمَ الصَّلَاةِ وَمِن ذُرِّيَّتِي ۚ رَبَّنَا وَتَقَبَّلْ دُعَاءِ",
            "Rabbij-'alni muqimas-salati wa min dhurriyyati, rabbana wa taqabbal du'a'",
            r("My Lord, make me one who establishes prayer, and my children too. Our Lord, accept my dua.", "اے میرے رب! مجھے اور میری اولاد کو نماز قائم کرنے والا بنا۔ اے ہمارے رب! میری دعا قبول فرما۔"),
            r("Quran 14:40", "القرآن 14:40"),
            virtue = r("The dua of Ibrahim for himself and his children.", "حضرت ابراہیمؑ کی اپنے اور اپنی اولاد کے لیے دعا۔"),
            whenTo = r("After prayer, and for your children.", "نماز کے بعد، اور اولاد کے لیے۔"),
            link = "https://quran.com/14/40",
        ),
        Dua(
            "steadfast", DuaCat.QURANIC,
            r("Keep our hearts firm", "ہمارے دلوں کو ثابت رکھ"),
            "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِن لَّدُنكَ رَحْمَةً ۚ إِنَّكَ أَنتَ الْوَهَّابُ",
            "Rabbana la tuzigh qulubana ba'da idh hadaytana wa hab lana mil-ladunka rahmah, innaka antal-wahhab",
            r(
                "Our Lord, do not let our hearts swerve after You have guided us, and grant us mercy from You. You are the Giver.",
                "اے ہمارے رب! ہدایت دینے کے بعد ہمارے دلوں کو ٹیڑھا نہ کر، اور ہمیں اپنی طرف سے رحمت عطا فرما۔ بے شک تو بہت عطا کرنے والا ہے۔",
            ),
            r("Quran 3:8", "القرآن 3:8"),
            virtue = r("The dua of those firmly grounded in knowledge — perfect for keeping Ramadan's habits after Eid.", "علم میں پختہ لوگوں کی دعا — عید کے بعد رمضان کی عادتیں قائم رکھنے کے لیے بہترین۔"),
            whenTo = r("Any time, especially after Ramadan.", "کسی بھی وقت، خاص طور پر رمضان کے بعد۔"),
            link = "https://quran.com/3/8",
        ),
        Dua(
            "adam", DuaCat.QURANIC,
            r("Dua of Adam (repentance)", "دعائے آدمؑ (توبہ)"),
            "رَبَّنَا ظَلَمْنَا أَنفُسَنَا وَإِن لَّمْ تَغْفِرْ لَنَا وَتَرْحَمْنَا لَنَكُونَنَّ مِنَ الْخَاسِرِينَ",
            "Rabbana zalamna anfusana wa il-lam taghfir lana wa tarhamna lanakunanna minal-khasirin",
            r(
                "Our Lord, we have wronged ourselves. If You do not forgive us and have mercy on us, we will surely be among the losers.",
                "اے ہمارے رب! ہم نے اپنی جانوں پر ظلم کیا، اگر تو نے ہمیں نہ بخشا اور ہم پر رحم نہ کیا تو ہم ضرور خسارہ پانے والوں میں سے ہوں گے۔",
            ),
            r("Quran 7:23", "القرآن 7:23"),
            virtue = r("Adam and Hawwa's words of repentance, which Allah accepted (Quran 2:37).", "حضرت آدمؑ اور حضرت حواؑ کی توبہ کے الفاظ، جو اللہ نے قبول فرمائے (القرآن 2:37)۔"),
            whenTo = r("After a mistake — turn back straight away.", "غلطی کے بعد — فوراً لوٹ آئیں۔"),
            link = "https://quran.com/7/23",
        ),

        // ------------------------------------------------------------ Daily life
        Dua(
            "eating", DuaCat.DAILY,
            r("Before eating", "کھانے سے پہلے"),
            "بِسْمِ اللَّهِ",
            "Bismillah",
            r("In the name of Allah.", "اللہ کے نام سے۔"),
            r("Sahih al-Bukhari 5376", "صحیح بخاری 5376"),
            virtue = r(
                "The Prophet ﷺ told a boy: “Say Bismillah, eat with your right hand, and eat from what is in front of you.”",
                "نبی ﷺ نے ایک بچے سے فرمایا: ”بسم اللہ پڑھو، دائیں ہاتھ سے کھاؤ اور اپنے سامنے سے کھاؤ۔“",
            ),
            whenTo = r("Before every meal — Sehri and Iftar too.", "ہر کھانے سے پہلے — سحری اور افطار بھی۔"),
            link = "https://sunnah.com/bukhari:5376",
        ),
        Dua(
            "masjid", DuaCat.DAILY,
            r("Entering and leaving the masjid", "مسجد میں داخل ہونے اور نکلنے کی دعا"),
            "اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ\nاللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ",
            "Entering: Allahummaf-tah li abwaba rahmatik. Leaving: Allahumma inni as'aluka min fadlik",
            r(
                "Entering: O Allah, open for me the doors of Your mercy. Leaving: O Allah, I ask You of Your bounty.",
                "داخل ہوتے وقت: اے اللہ! میرے لیے اپنی رحمت کے دروازے کھول دے۔ نکلتے وقت: اے اللہ! میں تجھ سے تیرا فضل مانگتا ہوں۔",
            ),
            r("Sahih Muslim 713", "صحیح مسلم 713"),
            virtue = r("The Prophet ﷺ taught these words for entering and leaving the masjid.", "نبی ﷺ نے مسجد میں داخل ہونے اور نکلنے کے لیے یہ الفاظ سکھائے۔"),
            whenTo = r("At the masjid door — for Taraweeh too.", "مسجد کے دروازے پر — تراویح کے لیے بھی۔"),
        ),
        Dua(
            "leaving_home", DuaCat.DAILY,
            r("Leaving home", "گھر سے نکلنے کی دعا"),
            "بِسْمِ اللَّهِ، تَوَكَّلْتُ عَلَى اللَّهِ، لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            "Bismillah, tawakkaltu 'alallah, la hawla wa la quwwata illa billah",
            r(
                "In the name of Allah, I put my trust in Allah; there is no power and no strength except with Allah.",
                "اللہ کے نام سے، میں نے اللہ پر بھروسہ کیا، اللہ کے سوا نہ کوئی طاقت ہے نہ قوت۔",
            ),
            r("Jami at-Tirmidhi 3426, Sunan Abi Dawud 5095", "جامع ترمذی 3426، سنن ابی داؤد 5095"),
            virtue = r(
                "It is said to the one who says it: “You are guided, sufficed and protected,” and the devil turns away from him.",
                "پڑھنے والے سے کہا جاتا ہے: ”تمہیں ہدایت دی گئی، تمہاری کفایت کی گئی اور تمہاری حفاظت کی گئی“ اور شیطان اس سے دور ہو جاتا ہے۔",
            ),
            whenTo = r("When leaving home.", "گھر سے نکلتے وقت۔"),
            link = "https://sunnah.com/tirmidhi:3426",
            note = r("At-Tirmidhi graded it hasan gharib; scholars differ on its chain.", "امام ترمذی نے اسے حسن غریب کہا؛ اس کی سند پر علماء کا اختلاف ہے۔"),
        ),
        Dua(
            "anxiety", DuaCat.DAILY,
            r("For worry and stress", "فکر اور پریشانی کی دعا"),
            "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ، وَالْعَجْزِ وَالْكَسَلِ، وَالْجُبْنِ وَالْبُخْلِ، وَضَلَعِ الدَّيْنِ وَغَلَبَةِ الرِّجَالِ",
            "Allahumma inni a'udhu bika minal-hammi wal-hazan, wal-'ajzi wal-kasal, wal-jubni wal-bukhl, wa dala'id-dayni wa ghalabatir-rijal",
            r(
                "O Allah, I seek refuge in You from worry and grief, from weakness and laziness, from cowardice and miserliness, from the burden of debt and from being overpowered by others.",
                "اے اللہ! میں تیری پناہ مانگتا ہوں فکر اور غم سے، عاجزی اور سستی سے، بزدلی اور کنجوسی سے، قرض کے بوجھ سے اور لوگوں کے غلبے سے۔",
            ),
            r("Sahih al-Bukhari 6369", "صحیح بخاری 6369"),
            virtue = r("The Prophet ﷺ often sought refuge with these words.", "نبی ﷺ اکثر ان الفاظ سے پناہ مانگا کرتے تھے۔"),
            whenTo = r("When worried, stressed or in debt.", "فکر، پریشانی یا قرض کی حالت میں۔"),
            link = "https://sunnah.com/bukhari:6369",
        ),
        Dua(
            "kahf_friday", DuaCat.DAILY,
            r("Surah al-Kahf on Friday", "جمعہ کو سورۃ الکہف"),
            "الْحَمْدُ لِلَّهِ الَّذِي أَنزَلَ عَلَىٰ عَبْدِهِ الْكِتَابَ وَلَمْ يَجْعَل لَّهُ عِوَجًا",
            "Alhamdu lillahil-ladhi anzala 'ala 'abdihil-kitaba wa lam yaj'al lahu 'iwaja",
            r(
                "All praise is for Allah, who sent down the Book to His servant and put no crookedness in it. (The first verse; open the full surah below.)",
                "تمام تعریف اللہ کے لیے ہے جس نے اپنے بندے پر کتاب نازل کی اور اس میں کوئی کجی نہ رکھی۔ (پہلی آیت؛ پوری سورت نیچے سے کھولیں۔)",
            ),
            r("Quran 18 · Mustadrak al-Hakim; Sahih at-Targhib 736 (al-Albani)", "القرآن 18 · مستدرک حاکم؛ صحیح الترغیب 736 (البانی)"),
            virtue = r(
                "“Whoever reads Surah al-Kahf on Friday, a light will shine for him between the two Fridays.”",
                "”جو جمعہ کے دن سورۃ الکہف پڑھے، اس کے لیے دو جمعوں کے درمیان نور روشن رہتا ہے۔“",
            ),
            whenTo = r("Every Friday.", "ہر جمعہ۔"),
            link = "https://quran.com/18",
        ),
    )

    fun byId(id: String): Dua? = all.firstOrNull { it.id == id }

    fun get(id: String): Dua = byId(id) ?: all.first()

    fun inCat(c: DuaCat): List<Dua> = all.filter { it.cat == c }

    /** Well-established duas for the daily rotation (customary and situational ones are left out). */
    private val rotation = listOf(
        "sayyidul_istighfar", "yunus", "rabbana_atina", "tasbih_after", "ayat_kursi", "help_remember",
        "bismillah_protect", "two_words", "parents", "subhanallah_100", "baqarah_end", "hawqala",
        "after_salam", "family", "tahlil_100", "anxiety", "steadfast", "mulk", "adam", "knowledge",
        "bedtime_tasbih", "salah_family", "accept", "sleep",
    )

    /** One dua a day: Durood on Fridays, otherwise the rotation. */
    fun ofTheDay(date: LocalDate): Dua {
        if (date.dayOfWeek == DayOfWeek.FRIDAY) return get("durood")
        return get(rotation[Math.floorMod(date.toEpochDay(), rotation.size.toLong()).toInt()])
    }
}
