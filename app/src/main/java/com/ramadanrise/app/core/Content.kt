package com.ramadanrise.app.core

/** A daily motivational message. [ref] cites the Quran or hadith when quoted. */
data class Spark(val text: Tx, val ref: Tx? = null)

data class Dua(
    val id: String,
    val title: Tx,
    val arabic: String,
    val transliteration: String,
    val meaning: Tx,
    val source: Tx,
)

/**
 * All motivational and religious text in the app. Quotations were checked against the
 * cited collections (sunnah.com numbering). Have a local scholar review before release.
 */
object Content {

    private fun r(en: String, ur: String) = Tx(en, ur)

    private val BUKHARI_MUSLIM_1904 = r("Sahih al-Bukhari 1904, Sahih Muslim 1151", "صحیح بخاری 1904، صحیح مسلم 1151")

    val sparks: List<Spark> = listOf(
        Spark(r(
            "Day 1. Allah has given you 30 days to rise. Start small, start sincere, and keep going.",
            "پہلا دن۔ اللہ نے آپ کو بلند ہونے کے لیے 30 دن دیے ہیں۔ چھوٹا شروع کریں، خلوص سے شروع کریں، اور جاری رکھیں۔",
        )),
        Spark(
            r(
                "“Whoever fasts Ramadan out of faith and hoping for reward, his past sins will be forgiven.”",
                "”جس نے ایمان اور ثواب کی امید کے ساتھ رمضان کے روزے رکھے، اس کے پچھلے گناہ معاف کر دیے جائیں گے۔“",
            ),
            r("Sahih al-Bukhari 38, Sahih Muslim 760", "صحیح بخاری 38، صحیح مسلم 760"),
        ),
        Spark(
            r(
                "Consistency beats intensity. “The most beloved deeds to Allah are those done consistently, even if small.”",
                "تسلسل، جوش سے بہتر ہے۔ ”اللہ کو سب سے محبوب عمل وہ ہے جو ہمیشہ کیا جائے، چاہے تھوڑا ہو۔“",
            ),
            r("Sahih al-Bukhari 6464, Sahih Muslim 783", "صحیح بخاری 6464، صحیح مسلم 783"),
        ),
        Spark(
            r(
                "“O you who believe, fasting has been prescribed for you as it was for those before you, so that you may become mindful of Allah.”",
                "”اے ایمان والو! تم پر روزے فرض کیے گئے جیسے تم سے پہلے لوگوں پر فرض کیے گئے تھے، تاکہ تم پرہیزگار بن جاؤ۔“",
            ),
            r("Quran 2:183", "القرآن 2:183"),
        ),
        Spark(
            r(
                "Sehri is your secret strength: “Take Sehri, for in Sehri there is blessing.”",
                "سحری آپ کی خفیہ طاقت ہے: ”سحری کھایا کرو، کیونکہ سحری میں برکت ہے۔“",
            ),
            r("Sahih al-Bukhari 1923, Sahih Muslim 1095", "صحیح بخاری 1923، صحیح مسلم 1095"),
        ),
        Spark(r(
            "Your hunger is not empty. Every patient hour today is being written for you.",
            "آپ کی بھوک خالی نہیں۔ آج صبر کا ہر گھنٹہ آپ کے لیے لکھا جا رہا ہے۔",
        )),
        Spark(
            r(
                "“The fasting person has two joys: one when he breaks his fast, and one when he meets his Lord.”",
                "”روزہ دار کے لیے دو خوشیاں ہیں: ایک افطار کے وقت، اور ایک جب وہ اپنے رب سے ملے گا۔“",
            ),
            BUKHARI_MUSLIM_1904,
        ),
        Spark(r(
            "Mercy given is mercy received. Forgive someone today, even if only in your heart.",
            "رحم کرو گے تو رحم پاؤ گے۔ آج کسی کو معاف کر دیں، چاہے صرف دل میں ہی سہی۔",
        )),
        Spark(r(
            "Don't wait to feel motivated. Start, and the motivation will follow. One page of Quran is still a step forward.",
            "حوصلے کا انتظار نہ کریں۔ شروع کریں، حوصلہ خود آ جائے گا۔ قرآن کا ایک صفحہ بھی آگے کی طرف ایک قدم ہے۔",
        )),
        Spark(
            r(
                "Ten days of mercy complete. Be grateful: “If you are grateful, I will surely give you more.”",
                "رحمت کے دس دن مکمل۔ شکر ادا کریں: ”اگر تم شکر کرو گے تو میں تمہیں اور زیادہ دوں گا۔“",
            ),
            r("Quran 14:7", "القرآن 14:7"),
        ),
        Spark(
            r(
                "The days of forgiveness begin. “Do not despair of the mercy of Allah. Indeed, Allah forgives all sins.”",
                "مغفرت کے دن شروع ہو گئے۔ ”اللہ کی رحمت سے مایوس نہ ہو، بے شک اللہ سارے گناہ معاف فرما دیتا ہے۔“",
            ),
            r("Quran 39:53", "القرآن 39:53"),
        ),
        Spark(
            r(
                "Allah is close: “When My servants ask you about Me, I am near. I answer the call of the one who calls upon Me.”",
                "اللہ قریب ہے: ”جب میرے بندے آپ سے میرے بارے میں پوچھیں تو میں قریب ہوں، پکارنے والے کی پکار کا جواب دیتا ہوں جب وہ مجھے پکارتا ہے۔“",
            ),
            r("Quran 2:186", "القرآن 2:186"),
        ),
        Spark(
            r(
                "Feed a fasting person: “Whoever gives iftar to a fasting person gets the same reward, without the fasting person's reward being reduced at all.”",
                "کسی روزہ دار کو افطار کرائیں: ”جس نے کسی روزہ دار کو افطار کرایا، اسے بھی اتنا ہی ثواب ملے گا، اور روزہ دار کے ثواب میں کوئی کمی نہیں ہوگی۔“",
            ),
            r("Jami at-Tirmidhi 807", "جامع ترمذی 807"),
        ),
        Spark(
            r(
                "Your tongue fasts too. If anyone insults you today, simply say: “I am fasting.”",
                "زبان کا بھی روزہ ہے۔ آج اگر کوئی برا بھلا کہے تو بس اتنا کہیں: ”میں روزے سے ہوں۔“",
            ),
            BUKHARI_MUSLIM_1904,
        ),
        Spark(r(
            "Halfway is not the finish line. It is proof that you can. Keep rising.",
            "آدھا سفر منزل نہیں۔ یہ اس بات کا ثبوت ہے کہ آپ کر سکتے ہیں۔ بلند ہوتے رہیں۔",
        )),
        Spark(
            r(
                "“Allah intends ease for you and does not intend hardship for you.” Be gentle with yourself and keep going.",
                "”اللہ تمہارے ساتھ آسانی چاہتا ہے، سختی نہیں چاہتا۔“ اپنے ساتھ نرمی کریں اور چلتے رہیں۔",
            ),
            r("Quran 2:185", "القرآن 2:185"),
        ),
        Spark(
            r(
                "Break your fast on time: “People will remain upon goodness as long as they hasten to break the fast.”",
                "افطار وقت پر کریں: ”لوگ اس وقت تک بھلائی پر رہیں گے جب تک افطار میں جلدی کریں گے۔“",
            ),
            r("Sahih al-Bukhari 1957, Sahih Muslim 1098", "صحیح بخاری 1957، صحیح مسلم 1098"),
        ),
        Spark(
            r(
                "The Prophet ﷺ sought Allah's forgiveness a hundred times a day. Try 100 Astaghfirullah today.",
                "نبی کریم ﷺ دن میں سو مرتبہ اللہ سے استغفار کرتے تھے۔ آج 100 مرتبہ استغفراللہ پڑھیں۔",
            ),
            r("Sahih Muslim 2702", "صحیح مسلم 2702"),
        ),
        Spark(
            r(
                "“Whoever stands in prayer in Ramadan out of faith and hoping for reward, his past sins will be forgiven.”",
                "”جس نے ایمان اور ثواب کی امید کے ساتھ رمضان میں قیام کیا، اس کے پچھلے گناہ معاف کر دیے جائیں گے۔“",
            ),
            r("Sahih al-Bukhari 37, Sahih Muslim 759", "صحیح بخاری 37، صحیح مسلم 759"),
        ),
        Spark(r(
            "The last ten nights begin tonight. Plan them now: what will you read, give and ask for?",
            "آج رات سے آخری عشرہ شروع۔ ابھی منصوبہ بنائیں: کیا پڑھیں گے، کیا دیں گے، کیا مانگیں گے؟",
        )),
        Spark(
            r(
                "These are the best nights of the year. “The Night of Decree is better than a thousand months.”",
                "یہ سال کی بہترین راتیں ہیں۔ ”شبِ قدر ہزار مہینوں سے بہتر ہے۔“",
            ),
            r("Quran 97:3", "القرآن 97:3"),
        ),
        Spark(
            r(
                "Ask for pardon: “O Allah, You are Pardoning and You love to pardon, so pardon me.”",
                "معافی مانگیں: ”اے اللہ! تو معاف کرنے والا ہے، معافی کو پسند کرتا ہے، پس مجھے معاف فرما دے۔“",
            ),
            r("Jami at-Tirmidhi 3513", "جامع ترمذی 3513"),
        ),
        Spark(
            r(
                "“Seek Laylatul Qadr in the odd nights of the last ten nights of Ramadan.”",
                "”شبِ قدر کو رمضان کی آخری دس راتوں کی طاق راتوں میں تلاش کرو۔“",
            ),
            r("Sahih al-Bukhari 2017", "صحیح بخاری 2017"),
        ),
        Spark(
            r(
                "“Whoever stands in prayer on Laylatul Qadr out of faith and hoping for reward, his past sins will be forgiven.”",
                "”جس نے ایمان اور ثواب کی امید کے ساتھ شبِ قدر میں قیام کیا، اس کے پچھلے گناہ معاف کر دیے جائیں گے۔“",
            ),
            r("Sahih al-Bukhari 1901, Sahih Muslim 760", "صحیح بخاری 1901، صحیح مسلم 760"),
        ),
        Spark(
            r(
                "Don't slow down near the finish. The Prophet ﷺ strove harder in the last ten nights than at any other time.",
                "منزل کے قریب رفتار کم نہ کریں۔ نبی کریم ﷺ آخری عشرے میں باقی دنوں سے زیادہ محنت فرماتے تھے۔",
            ),
            r("Sahih Muslim 1175", "صحیح مسلم 1175"),
        ),
        Spark(r(
            "Make your dua list today and ask with certainty. Many hope tonight, the 27th night, is the Night of Power.",
            "آج اپنی دعاؤں کی فہرست بنائیں اور یقین کے ساتھ مانگیں۔ بہت سے لوگ امید رکھتے ہیں کہ آج کی رات، ستائیسویں شب، شبِ قدر ہے۔",
        )),
        Spark(
            r(
                "“Indeed, with hardship comes ease. Indeed, with hardship comes ease.” Your effort is not wasted.",
                "”بے شک مشکل کے ساتھ آسانی ہے۔ بے شک مشکل کے ساتھ آسانی ہے۔“ آپ کی محنت ضائع نہیں ہوگی۔",
            ),
            r("Quran 94:5-6", "القرآن 94:5-6"),
        ),
        Spark(
            r(
                "Give your Fitrana before the Eid prayer. It purifies your fast and feeds those in need.",
                "عید کی نماز سے پہلے فطرانہ ادا کریں۔ یہ روزے کو پاک کرتا ہے اور ضرورت مندوں تک کھانا پہنچاتا ہے۔",
            ),
            r("Sunan Abi Dawud 1609", "سنن ابی داؤد 1609"),
        ),
        Spark(r(
            "Ramadan isn't measured by perfection but by sincerity. Allah saw every effort you made.",
            "رمضان کمال سے نہیں، خلوص سے ناپا جاتا ہے۔ اللہ نے آپ کی ہر کوشش دیکھی ہے۔",
        )),
        Spark(
            r(
                "Keep what Ramadan built. “Whoever fasts Ramadan and follows it with six days of Shawwal, it is like fasting for a lifetime.”",
                "رمضان نے جو بنایا اسے سنبھال کر رکھیں۔ ”جس نے رمضان کے روزے رکھے، پھر شوال کے چھ روزے رکھے، تو گویا اس نے ساری عمر روزے رکھے۔“",
            ),
            r("Sahih Muslim 1164", "صحیح مسلم 1164"),
        ),
    )

    /** Daily mini challenges. Even days 20-28 point at the odd night that follows them. */
    val challenges: List<Tx> = listOf(
        r("Write down 3 personal goals for this Ramadan.", "اس رمضان کے لیے اپنے 3 ذاتی اہداف لکھیں۔"),
        r("Read one page of the Quran with its meaning.", "قرآن کا ایک صفحہ ترجمے کے ساتھ پڑھیں۔"),
        r("Call your parents or a relative and make them smile.", "والدین یا کسی رشتہ دار کو فون کریں اور انہیں خوش کریں۔"),
        r("Give charity today. Even Rs 50 counts.", "آج صدقہ دیں۔ 50 روپے بھی گنتی میں آتے ہیں۔"),
        r("Wake 10 minutes before Sehri and make dua in that quiet time.", "سحری سے 10 منٹ پہلے اٹھیں اور اس خاموش وقت میں دعا کریں۔"),
        r("After a prayer, say SubhanAllah, Alhamdulillah and Allahu Akbar 33 times each.", "کسی نماز کے بعد سبحان اللہ، الحمدللہ اور اللہ اکبر 33، 33 مرتبہ پڑھیں۔"),
        r("Go the whole day without complaining.", "پورا دن شکایت کیے بغیر گزاریں۔"),
        r("Share iftar with a neighbour or someone in need.", "کسی پڑوسی یا ضرورت مند کے ساتھ افطاری بانٹیں۔"),
        r("Learn the meaning of Surah Al-Fatihah word by word.", "سورۃ الفاتحہ کا لفظی ترجمہ سیکھیں۔"),
        r("Thank three people today, and mean it.", "آج تین لوگوں کا دل سے شکریہ ادا کریں۔"),
        r("Forgive one person who hurt you.", "کسی ایک شخص کو معاف کر دیں جس نے آپ کا دل دکھایا ہو۔"),
        r("Say Astaghfirullah 100 times.", "100 مرتبہ استغفراللہ پڑھیں۔"),
        r("Pray Taraweeh tonight, or at least two extra rakats.", "آج رات تراویح پڑھیں، یا کم از کم دو رکعت نفل۔"),
        r("Help with the iftar preparation at home.", "گھر میں افطاری کی تیاری میں ہاتھ بٹائیں۔"),
        r("Spend 30 minutes after Iftar without your phone. Reflect instead.", "افطار کے بعد 30 منٹ فون کے بغیر گزاریں اور غور و فکر کریں۔"),
        r("Memorise one new short dua.", "ایک نئی مختصر دعا یاد کریں۔"),
        r("Send a kind message to a friend you haven't spoken to in a while.", "کسی ایسے دوست کو اچھا پیغام بھیجیں جس سے کافی عرصے سے بات نہ ہوئی ہو۔"),
        r("Pray every prayer on time today.", "آج ہر نماز وقت پر پڑھیں۔"),
        r("Read the story of a Prophet with your family.", "گھر والوں کے ساتھ کسی نبی کا واقعہ پڑھیں۔"),
        r(
            "Tonight is the first odd night (21st). Plan your last ten: dua list, Quran target, charity.",
            "آج رات پہلی طاق رات (اکیسویں) ہے۔ آخری عشرے کا منصوبہ بنائیں: دعاؤں کی فہرست، قرآن کا ہدف، صدقہ۔",
        ),
        r("Pray two rakats of Tahajjud before Sehri.", "سحری سے پہلے دو رکعت تہجد پڑھیں۔"),
        r("Tonight is the 23rd night: recite the Laylatul Qadr dua 100 times.", "آج تئیسویں رات ہے: شبِ قدر کی دعا 100 مرتبہ پڑھیں۔"),
        r("Write down the deepest duas of your heart.", "اپنے دل کی سب سے گہری دعائیں لکھ لیں۔"),
        r("Tonight is the 25th night: give charity, even a small amount.", "آج پچیسویں رات ہے: صدقہ دیں، چاہے تھوڑا ہی ہو۔"),
        r("Visit or call someone who is sick or lonely.", "کسی بیمار یا تنہا شخص کی عیادت کریں یا فون کریں۔"),
        r("Tonight is the 27th night: spend part of the night in worship.", "آج ستائیسویں رات ہے: رات کا کچھ حصہ عبادت میں گزاریں۔"),
        r("Read Surah Al-Qadr and reflect on its meaning.", "سورۃ القدر پڑھیں اور اس کے معنی پر غور کریں۔"),
        r("Tonight is the 29th night. Also pay Fitrana for every family member.", "آج انتیسویں رات ہے۔ گھر کے ہر فرد کا فطرانہ بھی ادا کریں۔"),
        r("Write 10 blessings you received this Ramadan and thank Allah.", "اس رمضان میں ملنے والی 10 نعمتیں لکھیں اور اللہ کا شکر ادا کریں۔"),
        r("Choose one good habit to keep after Ramadan.", "رمضان کے بعد جاری رکھنے کے لیے ایک اچھی عادت چنیں۔"),
    )

    /** Sparks shown outside Ramadan (preparation and after Eid). */
    private val consistency = Spark(
        r(
            "Consistency beats intensity. “The most beloved deeds to Allah are those done consistently, even if small.”",
            "تسلسل، جوش سے بہتر ہے۔ ”اللہ کو سب سے محبوب عمل وہ ہے جو ہمیشہ کیا جائے، چاہے تھوڑا ہو۔“",
        ),
        r("Sahih al-Bukhari 6464, Sahih Muslim 783", "صحیح بخاری 6464، صحیح مسلم 783"),
    )

    private val makeUp = r("Quran 2:184", "القرآن 2:184")

    /** Shown in the months before Ramadan. */
    val beforeSparks: List<Spark> = listOf(
        Spark(r(
            "Ramadan is coming. The best time to prepare your heart is today.",
            "رمضان آ رہا ہے۔ دل کو تیار کرنے کا بہترین وقت آج ہے۔",
        )),
        Spark(r(
            "Set your goals before the month starts. A clear plan turns hope into habit.",
            "مہینہ شروع ہونے سے پہلے اپنے اہداف طے کریں۔ واضح منصوبہ امید کو عادت بنا دیتا ہے۔",
        )),
        Spark(
            r(
                "Warm up with a Sunnah fast. “Deeds are presented on Monday and Thursday, and I love that my deeds are presented while I am fasting.”",
                "نفلی روزے سے تیاری کریں۔ ”پیر اور جمعرات کو اعمال پیش کیے جاتے ہیں، اور مجھے پسند ہے کہ میرے اعمال اس حال میں پیش ہوں کہ میں روزے سے ہوں۔“",
            ),
            r("Jami at-Tirmidhi 747", "جامع ترمذی 747"),
        ),
        Spark(
            r(
                "Outside Ramadan, the Prophet ﷺ fasted most in Sha'ban. Start warming up before the month arrives.",
                "رمضان کے علاوہ نبی ﷺ سب سے زیادہ روزے شعبان میں رکھتے تھے۔ مہینہ آنے سے پہلے تیاری شروع کریں۔",
            ),
            r("Sahih al-Bukhari 1969", "صحیح بخاری 1969"),
        ),
        Spark(
            r(
                "Fasts left from last year? Make them up before Ramadan: “…then an equal number of other days.”",
                "پچھلے سال کے روزے باقی ہیں؟ رمضان سے پہلے قضا کر لیں: ”…تو دوسرے دنوں میں گنتی پوری کر لے۔“",
            ),
            makeUp,
        ),
        consistency,
    )

    /** Shown in Shawwal, the month after Ramadan. */
    val afterSparks: List<Spark> = listOf(
        Spark(
            r(
                "Keep what Ramadan built. “Whoever fasts Ramadan and follows it with six days of Shawwal, it is like fasting for a lifetime.”",
                "رمضان نے جو بنایا اسے سنبھال کر رکھیں۔ ”جس نے رمضان کے روزے رکھے، پھر شوال کے چھ روزے رکھے، تو گویا اس نے ساری عمر روزے رکھے۔“",
            ),
            r("Sahih Muslim 1164", "صحیح مسلم 1164"),
        ),
        consistency,
        Spark(r(
            "Keep one Ramadan habit alive this month: two rakats at night, one page of Quran, or a small daily sadaqah.",
            "اس مہینے رمضان کی ایک عادت زندہ رکھیں: رات کو دو رکعت، روزانہ قرآن کا ایک صفحہ، یا تھوڑا سا روزانہ صدقہ۔",
        )),
        Spark(
            r(
                "Missed fasts? Make them up while the habit is fresh: “…then an equal number of other days.”",
                "روزے رہ گئے؟ عادت ابھی تازہ ہے، قضا کر لیں: ”…تو دوسرے دنوں میں گنتی پوری کر لے۔“",
            ),
            makeUp,
        ),
    )

    fun spark(day: Int): Spark = sparks[(day - 1).coerceIn(0, sparks.lastIndex)]

    fun challenge(day: Int): Tx = challenges[(day - 1).coerceIn(0, challenges.lastIndex)]

    /** A spark for days outside Ramadan; [afterRamadan] picks the Shawwal set. Rotates daily. */
    fun offSeasonSpark(epochDay: Long, afterRamadan: Boolean): Spark {
        val list = if (afterRamadan) afterSparks else beforeSparks
        return list[Math.floorMod(epochDay, list.size.toLong()).toInt()]
    }

    // ------------------------------------------------------------------ Ashras

    val ashraTitles: List<Tx> = listOf(
        r("Days 1-10 · Mercy (Rahmah)", "پہلا عشرہ · رحمت"),
        r("Days 11-20 · Forgiveness (Maghfirah)", "دوسرا عشرہ · مغفرت"),
        r("Days 21-30 · Freedom from the Fire (Najat)", "تیسرا عشرہ · جہنم سے نجات"),
    )

    fun ashraDuaId(ashra: Int): String = when (ashra) {
        1 -> "ashra1"
        2 -> "ashra2"
        else -> "ashra3"
    }

    // ------------------------------------------------------------------ Duas

    val duas: List<Dua> = listOf(
        Dua(
            "sehri_niyyah",
            r("Intention for the fast (Sehri)", "روزے کی نیت (سحری)"),
            "وَبِصَوْمِ غَدٍ نَّوَيْتُ مِنْ شَهْرِ رَمَضَانَ",
            "Wa bi-sawmi ghadin nawaitu min shahri Ramadan",
            r(
                "I intend to keep tomorrow's fast of the month of Ramadan.",
                "میں نے ماہِ رمضان کے کل کے روزے کی نیت کی۔",
            ),
            r(
                "The intention is in the heart; these words are a common practice in South Asia.",
                "نیت دل کا ارادہ ہے؛ یہ الفاظ برصغیر میں عام طور پر پڑھے جاتے ہیں۔",
            ),
        ),
        Dua(
            "iftar_sunnah",
            r("Dua after breaking the fast", "افطار کے بعد کی دعا"),
            "ذَهَبَ الظَّمَأُ وَابْتَلَّتِ الْعُرُوقُ وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ",
            "Dhahaba az-zama'u wabtallatil-'urooqu wa thabatal-ajru in sha' Allah",
            r(
                "The thirst is gone, the veins are moistened, and the reward is confirmed, if Allah wills.",
                "پیاس بجھ گئی، رگیں تر ہو گئیں، اور ان شاء اللہ اجر ثابت ہو گیا۔",
            ),
            r("Sunan Abi Dawud 2357", "سنن ابی داؤد 2357"),
        ),
        Dua(
            "iftar_popular",
            r("Iftar dua (widely recited)", "افطار کی دعا (عام طور پر پڑھی جانے والی)"),
            "اللَّهُمَّ إِنِّي لَكَ صُمْتُ وَبِكَ آمَنْتُ وَعَلَيْكَ تَوَكَّلْتُ وَعَلَى رِزْقِكَ أَفْطَرْتُ",
            "Allahumma inni laka sumtu wa bika amantu wa 'alayka tawakkaltu wa 'ala rizqika aftartu",
            r(
                "O Allah, I fasted for You, I believe in You, I put my trust in You, and I break my fast with Your provision.",
                "اے اللہ! میں نے تیرے لیے روزہ رکھا، تجھ پر ایمان لایا، تجھ پر بھروسہ کیا، اور تیرے رزق سے افطار کیا۔",
            ),
            r(
                "The shorter wording “Allahumma laka sumtu wa 'ala rizqika aftartu” is in Sunan Abi Dawud 2358.",
                "مختصر الفاظ ”اللہم لک صمت وعلی رزقک افطرت“ سنن ابی داؤد 2358 میں ہیں۔",
            ),
        ),
        Dua(
            "laylatul_qadr",
            r("Laylatul Qadr dua", "شبِ قدر کی دعا"),
            "اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي",
            "Allahumma innaka 'afuwwun tuhibbul-'afwa fa'fu 'anni",
            r(
                "O Allah, You are Pardoning and You love to pardon, so pardon me.",
                "اے اللہ! تو بہت معاف کرنے والا ہے، معاف کرنے کو پسند کرتا ہے، پس مجھے معاف فرما دے۔",
            ),
            r("Jami at-Tirmidhi 3513", "جامع ترمذی 3513"),
        ),
        Dua(
            "ashra1",
            r("First Ashra (Mercy)", "پہلا عشرہ (رحمت)"),
            "رَبِّ اغْفِرْ وَارْحَمْ وَأَنْتَ خَيْرُ الرَّاحِمِينَ",
            "Rabbighfir warham wa anta khayrur-rahimeen",
            r(
                "My Lord, forgive and have mercy, for You are the best of those who show mercy.",
                "اے میرے رب! بخش دے اور رحم فرما، اور تو سب سے بہتر رحم کرنے والا ہے۔",
            ),
            r(
                "Quran 23:118. Recited for the first ten days by custom in South Asia.",
                "القرآن 23:118۔ برصغیر میں روایتاً پہلے عشرے میں پڑھی جاتی ہے۔",
            ),
        ),
        Dua(
            "ashra2",
            r("Second Ashra (Forgiveness)", "دوسرا عشرہ (مغفرت)"),
            "أَسْتَغْفِرُ اللَّهَ رَبِّي مِنْ كُلِّ ذَنْبٍ وَأَتُوبُ إِلَيْهِ",
            "Astaghfirullaha rabbi min kulli dhambin wa atubu ilayh",
            r(
                "I seek forgiveness from Allah, my Lord, for every sin, and I turn to Him in repentance.",
                "میں اللہ سے، جو میرا رب ہے، ہر گناہ کی معافی مانگتا ہوں اور اسی کی طرف رجوع کرتا ہوں۔",
            ),
            r(
                "Recited for the middle ten days by custom in South Asia.",
                "برصغیر میں روایتاً دوسرے عشرے میں پڑھی جاتی ہے۔",
            ),
        ),
        Dua(
            "ashra3",
            r("Third Ashra (Freedom from the Fire)", "تیسرا عشرہ (جہنم سے نجات)"),
            "اللَّهُمَّ أَجِرْنِي مِنَ النَّارِ",
            "Allahumma ajirni minan-nar",
            r("O Allah, save me from the Fire.", "اے اللہ! مجھے آگ سے بچا لے۔"),
            r(
                "Sunan Abi Dawud 5079. Recited for the last ten days by custom in South Asia.",
                "سنن ابی داؤد 5079۔ برصغیر میں روایتاً آخری عشرے میں پڑھی جاتی ہے۔",
            ),
        ),
        Dua(
            "iftar_host",
            r("When someone gives you iftar", "جب کوئی افطار کرائے"),
            "أَفْطَرَ عِنْدَكُمُ الصَّائِمُونَ وَأَكَلَ طَعَامَكُمُ الْأَبْرَارُ وَصَلَّتْ عَلَيْكُمُ الْمَلَائِكَةُ",
            "Aftara 'indakumus-sa'imun, wa akala ta'amakumul-abrar, wa sallat 'alaykumul-mala'ikah",
            r(
                "May fasting people break their fast with you, may the righteous eat your food, and may the angels pray for you.",
                "روزہ دار تمہارے ہاں افطار کریں، نیک لوگ تمہارا کھانا کھائیں، اور فرشتے تمہارے لیے رحمت کی دعا کریں۔",
            ),
            r("Sunan Abi Dawud 3854", "سنن ابی داؤد 3854"),
        ),
        Dua(
            "new_moon",
            r("On seeing the new moon", "نیا چاند دیکھنے کی دعا"),
            "اللَّهُمَّ أَهْلِلْهُ عَلَيْنَا بِالْيُمْنِ وَالْإِيمَانِ وَالسَّلَامَةِ وَالْإِسْلَامِ رَبِّي وَرَبُّكَ اللَّهُ",
            "Allahumma ahlilhu 'alayna bil-yumni wal-iman, was-salamati wal-islam. Rabbi wa rabbuk-Allah",
            r(
                "O Allah, let this moon rise over us with blessing and faith, safety and Islam. My Lord and your Lord is Allah.",
                "اے اللہ! اس چاند کو ہم پر برکت، ایمان، سلامتی اور اسلام کے ساتھ طلوع فرما۔ (اے چاند) میرا اور تیرا رب اللہ ہے۔",
            ),
            r("Jami at-Tirmidhi 3451", "جامع ترمذی 3451"),
        ),
        Dua(
            "rabbana_atina",
            r("Good in this world and the next", "دنیا اور آخرت کی بھلائی"),
            "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
            "Rabbana atina fid-dunya hasanatan wa fil-akhirati hasanatan wa qina 'adhaban-nar",
            r(
                "Our Lord, give us good in this world and good in the Hereafter, and protect us from the punishment of the Fire.",
                "اے ہمارے رب! ہمیں دنیا میں بھی بھلائی دے اور آخرت میں بھی بھلائی دے، اور ہمیں آگ کے عذاب سے بچا۔",
            ),
            r("Quran 2:201", "القرآن 2:201"),
        ),
    )

    fun dua(id: String): Dua = duas.first { it.id == id }

    // ------------------------------------------------------------ Celebrations

    fun fastCelebration(count: Int, goal: Int): Tx {
        val left = (goal - count).coerceAtLeast(0)
        return when {
            count == 1 -> r(
                "MashaAllah! Your first fast is done. The journey has begun. 🌱",
                "ماشاءاللہ! آپ کا پہلا روزہ مکمل۔ سفر شروع ہو گیا۔ 🌱",
            )
            left == 0 -> r(
                "Allahu Akbar! You reached your goal of $goal fasts. What a Ramadan! 🏆",
                "اللہ اکبر! آپ نے $goal روزوں کا ہدف پورا کر لیا۔ کیا شاندار رمضان ہے! 🏆",
            )
            count % 5 == 0 -> r(
                "$count fasts! Your consistency is beautiful. Only $left to go. ✨",
                "$count روزے! آپ کا تسلسل خوبصورت ہے۔ صرف $left باقی۔ ✨",
            )
            else -> r(
                "Alhamdulillah! Fast #$count complete. $left to go. Keep rising! 🌙",
                "الحمدللہ! روزہ نمبر $count مکمل۔ $left باقی۔ بلند ہوتے رہیں! 🌙",
            )
        }
    }

    val excusedMessage = r(
        "No worries. Excused days never break your streak. Make it up later, in sha Allah. 🤍",
        "کوئی بات نہیں۔ عذر والے دن آپ کا تسلسل نہیں توڑتے۔ ان شاء اللہ بعد میں قضا کر لیں۔ 🤍",
    )

    val missedMessage = r(
        "Tomorrow is a new chance. Allah loves those who return to Him. 🌱",
        "کل ایک نیا موقع ہے۔ اللہ اپنی طرف لوٹ آنے والوں کو پسند کرتا ہے۔ 🌱",
    )
}
