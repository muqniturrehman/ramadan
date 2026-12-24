package com.ramadanrise.app.core

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class City(
    val id: String,
    val name: Tx,
    val country: Tx,
    val lat: Double,
    val lng: Double,
    val zone: String,
    val method: CalcMethod,
    val region: Region,
    /** Minutes added to the Hanafi Sehri time for Fiqh-e-Jafaria (negative = earlier). */
    val jafariaSehriOffset: Int = -10,
    /** Minutes added to the Hanafi Iftar time for Fiqh-e-Jafaria. */
    val jafariaIftarOffset: Int = 10,
)

/**
 * Offline city list. Coordinates are city centres (two decimals is ~1 km, which moves
 * prayer times by seconds). Jafaria offsets for Karachi and Quetta come from Dawn's
 * published Ramazan 2026 tables; elsewhere the common 10-minute difference is used.
 */
object Cities {
    const val GPS_ID = "gps"

    private val PK = Tx("Pakistan", "پاکستان")

    private fun pk(id: String, en: String, ur: String, lat: Double, lng: Double, jIftar: Int = 10) =
        City(id, Tx(en, ur), PK, lat, lng, "Asia/Karachi", CalcMethod.KARACHI, Region.SOUTH_ASIA, -10, jIftar)

    private fun w(
        id: String, en: String, ur: String, cEn: String, cUr: String,
        lat: Double, lng: Double, zone: String, method: CalcMethod, region: Region,
    ) = City(id, Tx(en, ur), Tx(cEn, cUr), lat, lng, zone, method, region)

    val pakistan: List<City> = listOf(
        // Federal capital & Punjab
        pk("islamabad", "Islamabad", "اسلام آباد", 33.6844, 73.0479),
        pk("lahore", "Lahore", "لاہور", 31.5204, 74.3587),
        pk("rawalpindi", "Rawalpindi", "راولپنڈی", 33.5651, 73.0169),
        pk("faisalabad", "Faisalabad", "فیصل آباد", 31.4504, 73.1350),
        pk("gujranwala", "Gujranwala", "گوجرانوالہ", 32.1877, 74.1945),
        pk("multan", "Multan", "ملتان", 30.1575, 71.5249),
        pk("sialkot", "Sialkot", "سیالکوٹ", 32.4945, 74.5229),
        pk("bahawalpur", "Bahawalpur", "بہاولپور", 29.3956, 71.6836),
        pk("sargodha", "Sargodha", "سرگودھا", 32.0740, 72.6861),
        pk("sheikhupura", "Sheikhupura", "شیخوپورہ", 31.7167, 73.9850),
        pk("jhang", "Jhang", "جھنگ", 31.2681, 72.3181),
        pk("rahimyarkhan", "Rahim Yar Khan", "رحیم یار خان", 28.4202, 70.2952),
        pk("gujrat", "Gujrat", "گجرات", 32.5742, 74.0754),
        pk("kasur", "Kasur", "قصور", 31.1167, 74.4500),
        pk("sahiwal", "Sahiwal", "ساہیوال", 30.6706, 73.1064),
        pk("okara", "Okara", "اوکاڑہ", 30.8081, 73.4458),
        pk("dgkhan", "Dera Ghazi Khan", "ڈیرہ غازی خان", 30.0561, 70.6344),
        pk("chiniot", "Chiniot", "چنیوٹ", 31.7200, 72.9789),
        pk("hafizabad", "Hafizabad", "حافظ آباد", 32.0709, 73.6880),
        pk("mianwali", "Mianwali", "میانوالی", 32.5839, 71.5370),
        pk("attock", "Attock", "اٹک", 33.7667, 72.3667),
        pk("jhelum", "Jhelum", "جہلم", 32.9405, 73.7276),
        pk("khanewal", "Khanewal", "خانیوال", 30.3017, 71.9321),
        pk("vehari", "Vehari", "وہاڑی", 30.0445, 72.3556),
        pk("muzaffargarh", "Muzaffargarh", "مظفر گڑھ", 30.0736, 71.1806),
        pk("bahawalnagar", "Bahawalnagar", "بہاولنگر", 29.9987, 73.2536),
        pk("pakpattan", "Pakpattan", "پاکپتن", 30.3500, 73.3833),
        pk("narowal", "Narowal", "نارووال", 32.1020, 74.8730),
        pk("tobateksingh", "Toba Tek Singh", "ٹوبہ ٹیک سنگھ", 30.9709, 72.4827),
        pk("layyah", "Layyah", "لیہ", 30.9693, 70.9428),
        pk("lodhran", "Lodhran", "لودھراں", 29.5339, 71.6324),
        pk("chakwal", "Chakwal", "چکوال", 32.9328, 72.8630),
        pk("khushab", "Khushab", "خوشاب", 32.2967, 72.3520),
        pk("bhakkar", "Bhakkar", "بھکر", 31.6333, 71.0667),
        pk("mandibahauddin", "Mandi Bahauddin", "منڈی بہاؤالدین", 32.5861, 73.4917),
        pk("nankana", "Nankana Sahib", "ننکانہ صاحب", 31.4500, 73.7000),
        pk("murree", "Murree", "مری", 33.9070, 73.3943),
        pk("rajanpur", "Rajanpur", "راجن پور", 29.1044, 70.3301),
        // Sindh
        pk("karachi", "Karachi", "کراچی", 24.8607, 67.0011, jIftar = 13),
        pk("hyderabad", "Hyderabad", "حیدرآباد", 25.3960, 68.3578),
        pk("sukkur", "Sukkur", "سکھر", 27.7052, 68.8574),
        pk("larkana", "Larkana", "لاڑکانہ", 27.5600, 68.2264),
        pk("nawabshah", "Nawabshah", "نوابشاہ", 26.2442, 68.4100),
        pk("mirpurkhas", "Mirpur Khas", "میرپور خاص", 25.5251, 69.0159),
        pk("jacobabad", "Jacobabad", "جیکب آباد", 28.2810, 68.4380),
        pk("shikarpur", "Shikarpur", "شکارپور", 27.9556, 68.6382),
        pk("khairpur", "Khairpur", "خیرپور", 27.5295, 68.7592),
        pk("dadu", "Dadu", "دادو", 26.7319, 67.7750),
        pk("thatta", "Thatta", "ٹھٹھہ", 24.7475, 67.9233),
        pk("badin", "Badin", "بدین", 24.6558, 68.8370),
        pk("umerkot", "Umerkot", "عمرکوٹ", 25.3616, 69.7361),
        pk("mithi", "Mithi", "مٹھی", 24.7333, 69.8000),
        pk("ghotki", "Ghotki", "گھوٹکی", 28.0064, 69.3153),
        pk("sanghar", "Sanghar", "سانگھڑ", 26.0464, 68.9481),
        // Khyber Pakhtunkhwa
        pk("peshawar", "Peshawar", "پشاور", 34.0151, 71.5249),
        pk("mardan", "Mardan", "مردان", 34.1986, 72.0404),
        pk("abbottabad", "Abbottabad", "ایبٹ آباد", 34.1500, 73.2167),
        pk("mingora", "Mingora (Swat)", "مینگورہ (سوات)", 34.7795, 72.3625),
        pk("kohat", "Kohat", "کوہاٹ", 33.5869, 71.4429),
        pk("dikhan", "Dera Ismail Khan", "ڈیرہ اسماعیل خان", 31.8313, 70.9017),
        pk("bannu", "Bannu", "بنوں", 32.9861, 70.6044),
        pk("mansehra", "Mansehra", "مانسہرہ", 34.3302, 73.1968),
        pk("nowshera", "Nowshera", "نوشہرہ", 34.0153, 71.9747),
        pk("charsadda", "Charsadda", "چارسدہ", 34.1482, 71.7406),
        pk("swabi", "Swabi", "صوابی", 34.1167, 72.4667),
        pk("chitral", "Chitral", "چترال", 35.8511, 71.7889),
        pk("haripur", "Haripur", "ہری پور", 33.9946, 72.9349),
        pk("timergara", "Timergara", "تیمرگرہ", 34.8281, 71.8414),
        pk("parachinar", "Parachinar", "پاراچنار", 33.8992, 70.1008),
        // Balochistan
        pk("quetta", "Quetta", "کوئٹہ", 30.1798, 66.9750, jIftar = 18),
        pk("gwadar", "Gwadar", "گوادر", 25.1264, 62.3225),
        pk("turbat", "Turbat", "تربت", 26.0031, 63.0544),
        pk("khuzdar", "Khuzdar", "خضدار", 27.8119, 66.6100),
        pk("sibi", "Sibi", "سبی", 29.5448, 67.8764),
        pk("zhob", "Zhob", "ژوب", 31.3417, 69.4486),
        pk("loralai", "Loralai", "لورالائی", 30.3705, 68.5980),
        pk("chaman", "Chaman", "چمن", 30.9210, 66.4597),
        pk("hub", "Hub", "حب", 25.0490, 66.8810),
        pk("panjgur", "Panjgur", "پنجگور", 26.9700, 64.1000),
        // Gilgit-Baltistan & Azad Kashmir
        pk("gilgit", "Gilgit", "گلگت", 35.9221, 74.3087),
        pk("skardu", "Skardu", "سکردو", 35.2972, 75.6333),
        pk("hunza", "Karimabad (Hunza)", "کریم آباد (ہنزہ)", 36.3236, 74.6614),
        pk("muzaffarabad", "Muzaffarabad", "مظفرآباد", 34.3700, 73.4711),
        pk("mirpurajk", "Mirpur (AJK)", "میرپور (آزاد کشمیر)", 33.1478, 73.7517),
        pk("kotli", "Kotli", "کوٹلی", 33.5181, 73.9022),
        pk("rawalakot", "Rawalakot", "راولاکوٹ", 33.8578, 73.7604),
    )

    val world: List<City> = listOf(
        w("london", "London", "لندن", "United Kingdom", "برطانیہ", 51.5074, -0.1278, "Europe/London", CalcMethod.MOONSIGHTING, Region.ARABIA_AND_WEST),
        w("birmingham", "Birmingham", "برمنگھم", "United Kingdom", "برطانیہ", 52.4862, -1.8904, "Europe/London", CalcMethod.MOONSIGHTING, Region.ARABIA_AND_WEST),
        w("manchester", "Manchester", "مانچسٹر", "United Kingdom", "برطانیہ", 53.4808, -2.2426, "Europe/London", CalcMethod.MOONSIGHTING, Region.ARABIA_AND_WEST),
        w("bradford", "Bradford", "بریڈفورڈ", "United Kingdom", "برطانیہ", 53.7950, -1.7594, "Europe/London", CalcMethod.MOONSIGHTING, Region.ARABIA_AND_WEST),
        w("glasgow", "Glasgow", "گلاسگو", "United Kingdom", "برطانیہ", 55.8642, -4.2518, "Europe/London", CalcMethod.MOONSIGHTING, Region.ARABIA_AND_WEST),
        w("dubai", "Dubai", "دبئی", "UAE", "متحدہ عرب امارات", 25.2048, 55.2708, "Asia/Dubai", CalcMethod.DUBAI, Region.ARABIA_AND_WEST),
        w("abudhabi", "Abu Dhabi", "ابوظہبی", "UAE", "متحدہ عرب امارات", 24.4539, 54.3773, "Asia/Dubai", CalcMethod.DUBAI, Region.ARABIA_AND_WEST),
        w("sharjah", "Sharjah", "شارجہ", "UAE", "متحدہ عرب امارات", 25.3463, 55.4209, "Asia/Dubai", CalcMethod.DUBAI, Region.ARABIA_AND_WEST),
        w("riyadh", "Riyadh", "ریاض", "Saudi Arabia", "سعودی عرب", 24.7136, 46.6753, "Asia/Riyadh", CalcMethod.UMM_AL_QURA, Region.ARABIA_AND_WEST),
        w("jeddah", "Jeddah", "جدہ", "Saudi Arabia", "سعودی عرب", 21.4858, 39.1925, "Asia/Riyadh", CalcMethod.UMM_AL_QURA, Region.ARABIA_AND_WEST),
        w("makkah", "Makkah", "مکہ مکرمہ", "Saudi Arabia", "سعودی عرب", 21.3891, 39.8579, "Asia/Riyadh", CalcMethod.UMM_AL_QURA, Region.ARABIA_AND_WEST),
        w("madinah", "Madinah", "مدینہ منورہ", "Saudi Arabia", "سعودی عرب", 24.5247, 39.5692, "Asia/Riyadh", CalcMethod.UMM_AL_QURA, Region.ARABIA_AND_WEST),
        w("dammam", "Dammam", "دمام", "Saudi Arabia", "سعودی عرب", 26.4207, 50.0888, "Asia/Riyadh", CalcMethod.UMM_AL_QURA, Region.ARABIA_AND_WEST),
        w("doha", "Doha", "دوحہ", "Qatar", "قطر", 25.2854, 51.5310, "Asia/Qatar", CalcMethod.QATAR, Region.ARABIA_AND_WEST),
        w("kuwait", "Kuwait City", "کویت سٹی", "Kuwait", "کویت", 29.3759, 47.9774, "Asia/Kuwait", CalcMethod.KUWAIT, Region.ARABIA_AND_WEST),
        w("muscat", "Muscat", "مسقط", "Oman", "عمان", 23.5880, 58.3829, "Asia/Muscat", CalcMethod.MWL, Region.ARABIA_AND_WEST),
        w("manama", "Manama", "منامہ", "Bahrain", "بحرین", 26.2285, 50.5860, "Asia/Bahrain", CalcMethod.MWL, Region.ARABIA_AND_WEST),
        w("toronto", "Toronto", "ٹورنٹو", "Canada", "کینیڈا", 43.6532, -79.3832, "America/Toronto", CalcMethod.ISNA, Region.ARABIA_AND_WEST),
        w("newyork", "New York", "نیویارک", "USA", "امریکہ", 40.7128, -74.0060, "America/New_York", CalcMethod.ISNA, Region.ARABIA_AND_WEST),
        w("chicago", "Chicago", "شکاگو", "USA", "امریکہ", 41.8781, -87.6298, "America/Chicago", CalcMethod.ISNA, Region.ARABIA_AND_WEST),
        w("houston", "Houston", "ہیوسٹن", "USA", "امریکہ", 29.7604, -95.3698, "America/Chicago", CalcMethod.ISNA, Region.ARABIA_AND_WEST),
        w("sydney", "Sydney", "سڈنی", "Australia", "آسٹریلیا", -33.8688, 151.2093, "Australia/Sydney", CalcMethod.MWL, Region.ARABIA_AND_WEST),
        w("kualalumpur", "Kuala Lumpur", "کوالالمپور", "Malaysia", "ملائیشیا", 3.1390, 101.6869, "Asia/Kuala_Lumpur", CalcMethod.SINGAPORE, Region.ARABIA_AND_WEST),
        w("istanbul", "Istanbul", "استنبول", "Turkey", "ترکی", 41.0082, 28.9784, "Europe/Istanbul", CalcMethod.MWL, Region.ARABIA_AND_WEST),
        w("delhi", "Delhi", "دہلی", "India", "بھارت", 28.6139, 77.2090, "Asia/Kolkata", CalcMethod.KARACHI, Region.SOUTH_ASIA),
        w("mumbai", "Mumbai", "ممبئی", "India", "بھارت", 19.0760, 72.8777, "Asia/Kolkata", CalcMethod.KARACHI, Region.SOUTH_ASIA),
        w("hyderabadin", "Hyderabad (Deccan)", "حیدرآباد دکن", "India", "بھارت", 17.3850, 78.4867, "Asia/Kolkata", CalcMethod.KARACHI, Region.SOUTH_ASIA),
        w("dhaka", "Dhaka", "ڈھاکہ", "Bangladesh", "بنگلہ دیش", 23.8103, 90.4125, "Asia/Dhaka", CalcMethod.KARACHI, Region.SOUTH_ASIA),
        w("kabul", "Kabul", "کابل", "Afghanistan", "افغانستان", 34.5553, 69.2075, "Asia/Kabul", CalcMethod.KARACHI, Region.SOUTH_ASIA),
    )

    val all: List<City> = pakistan + world

    val default: City get() = byId("lahore")!!

    fun byId(id: String): City? = all.firstOrNull { it.id == id }

    /** Great-circle distance in kilometres. */
    fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        return 2 * r * asin(sqrt(a))
    }

    fun nearest(lat: Double, lng: Double): City = all.minBy { distanceKm(lat, lng, it.lat, it.lng) }

    /**
     * A city built from the phone's location. It borrows the calculation method,
     * region and time zone of the nearest known city (time zone only when close by).
     */
    fun custom(lat: Double, lng: Double, deviceZone: String?): City {
        val near = nearest(lat, lng)
        val close = distanceKm(lat, lng, near.lat, near.lng) < 400
        return near.copy(
            id = GPS_ID,
            name = Tx("Near ${near.name.en}", "${near.name.ur} کے قریب"),
            lat = lat,
            lng = lng,
            zone = if (close || deviceZone == null) near.zone else deviceZone,
        )
    }

    fun search(query: String): List<City> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return all
        return all.filter {
            it.name.en.lowercase().contains(q) || it.name.ur.contains(query.trim()) ||
                it.country.en.lowercase().contains(q) || it.country.ur.contains(query.trim())
        }
    }
}
