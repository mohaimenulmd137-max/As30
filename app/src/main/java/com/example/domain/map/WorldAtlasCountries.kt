package com.example.domain.map

/**
 * High-coverage global cartography dataset (~175 sovereign countries/territories +
 * all 8 Bangladesh Divisions + major historical empires & ancient civilizations).
 * Every region carries multi-vertex geographic rings (lat, lon) so highlighting, border drawing,
 * focus spotlighting, and territory expansion work anywhere on Earth.
 */
object WorldAtlasCountries {

    private fun box(
        minLat: Float,
        maxLat: Float,
        minLon: Float,
        maxLon: Float
    ): List<List<Pair<Float, Float>>> = listOf(
        listOf(
            maxLat to minLon,
            maxLat to (minLon + maxLon) * 0.5f,
            maxLat to maxLon,
            (minLat + maxLat) * 0.5f to maxLon,
            minLat to maxLon,
            minLat to (minLon + maxLon) * 0.5f,
            minLat to minLon,
            (minLat + maxLat) * 0.5f to minLon
        )
    )

    private fun poly(
        id: String,
        nameBn: String,
        nameEn: String,
        cLat: Float,
        cLon: Float,
        vararg pts: Pair<Float, Float>,
        isHistorical: Boolean = false
    ) = GeoRegionDefinition(
        id = id,
        nameBn = nameBn,
        nameEn = nameEn,
        isHistorical = isHistorical,
        centerLat = cLat,
        centerLon = cLon,
        rings = listOf(pts.toList())
    )

    private fun approxCountry(
        id: String,
        nameBn: String,
        nameEn: String,
        cLat: Float,
        cLon: Float,
        latSpan: Float,
        lonSpan: Float
    ) = GeoRegionDefinition(
        id = id,
        nameBn = nameBn,
        nameEn = nameEn,
        isHistorical = false,
        centerLat = cLat,
        centerLon = cLon,
        rings = box(
            cLat - latSpan * 0.5f,
            cLat + latSpan * 0.5f,
            cLon - lonSpan * 0.5f,
            cLon + lonSpan * 0.5f
        )
    )

    val allRegions: List<GeoRegionDefinition> by lazy {
        detailedMajorCountries + bangladeshDivisions + globalCountries + historicalEmpires
    }

    val bangladeshDivisions: List<GeoRegionDefinition> = listOf(
        poly(
            "div_dhaka", "ঢাকা বিভাগ", "Dhaka Division", 23.95f, 90.25f,
            24.65f to 89.65f, 24.55f to 90.85f, 23.60f to 91.02f, 23.02f to 90.42f,
            23.15f to 89.55f, 24.10f to 89.55f
        ),
        poly(
            "div_ctg", "চট্টগ্রাম বিভাগ", "Chattogram Division", 22.35f, 91.95f,
            24.15f to 91.15f, 24.05f to 92.25f, 23.15f to 92.45f, 21.30f to 92.60f,
            20.75f to 92.30f, 21.85f to 91.45f, 22.85f to 90.85f, 23.65f to 90.85f
        ),
        poly(
            "div_syl", "সিলেট বিভাগ", "Sylhet Division", 24.65f, 91.85f,
            25.18f to 91.05f, 25.15f to 92.45f, 24.30f to 92.40f, 24.05f to 91.20f, 24.55f to 91.00f
        ),
        poly(
            "div_khl", "খুলনা বিভাগ", "Khulna Division", 22.85f, 89.20f,
            24.05f to 88.62f, 23.85f to 89.65f, 22.40f to 89.90f, 21.65f to 89.65f,
            21.70f to 89.05f, 22.90f to 88.85f
        ),
        poly(
            "div_raj", "রাজশাহী বিভাগ", "Rajshahi Division", 24.55f, 88.95f,
            25.25f to 88.08f, 25.20f to 89.65f, 24.00f to 89.70f, 23.95f to 88.45f, 24.65f to 88.12f
        ),
        poly(
            "div_rng", "রংপুর বিভাগ", "Rangpur Division", 25.85f, 89.15f,
            26.63f to 88.28f, 26.28f to 89.88f, 25.25f to 89.75f, 25.22f to 88.25f
        ),
        poly(
            "div_bar", "বরিশাল বিভাগ", "Barishal Division", 22.45f, 90.35f,
            23.02f to 89.92f, 23.02f to 90.85f, 21.82f to 90.85f, 21.80f to 89.92f
        ),
        poly(
            "div_mym", "ময়মনসিংহ বিভাগ", "Mymensingh Division", 24.85f, 90.35f,
            25.25f to 89.72f, 25.20f to 91.10f, 24.35f to 90.95f, 24.45f to 89.75f
        )
    )

    val detailedMajorCountries: List<GeoRegionDefinition> = listOf(
        poly(
            "bgd", "বাংলাদেশ", "Bangladesh", 23.75f, 90.35f,
            26.62f to 88.35f, 26.25f to 89.85f, 25.18f to 92.35f, 24.15f to 91.45f,
            23.30f to 91.25f, 23.05f to 92.42f, 21.25f to 92.58f, 20.75f to 92.32f,
            21.85f to 91.85f, 22.40f to 91.45f, 21.82f to 90.45f, 21.65f to 89.10f,
            22.90f to 88.90f, 24.20f to 88.15f, 25.25f to 88.08f
        ),
        poly(
            "ind", "ভারত", "India", 21.5f, 78.9f,
            35.5f to 74.5f, 34.5f to 78.5f, 30.5f to 79.5f, 28.0f to 88.0f,
            28.5f to 96.5f, 24.5f to 94.5f, 22.0f to 88.2f, 19.5f to 85.0f,
            13.0f to 80.3f, 8.1f to 77.5f, 15.0f to 73.9f, 21.5f to 72.5f,
            23.5f to 68.5f, 28.0f to 70.5f, 32.5f to 74.5f
        ),
        poly(
            "pak", "পাকিস্তান", "Pakistan", 30.0f, 69.3f,
            36.8f to 73.0f, 35.0f to 76.0f, 31.0f to 74.5f, 25.0f to 68.0f,
            25.1f to 61.8f, 29.8f to 61.5f, 31.5f to 66.5f, 34.0f to 70.5f
        ),
        poly(
            "chn", "চীন", "China", 35.8f, 104.1f,
            53.0f to 122.0f, 48.0f to 134.0f, 40.0f to 124.0f, 35.0f to 119.5f,
            31.0f to 122.0f, 22.0f to 114.0f, 22.5f to 101.0f, 28.0f to 96.0f,
            32.0f to 79.0f, 39.0f to 74.0f, 48.0f to 87.0f, 43.0f to 96.0f, 49.0f to 116.0f
        ),
        poly(
            "rus", "রাশিয়া", "Russia", 61.5f, 95.0f,
            69.5f to 31.0f, 68.0f to 60.0f, 73.0f to 80.0f, 76.0f to 105.0f,
            71.0f to 135.0f, 67.0f to 176.0f, 60.0f to 164.0f, 52.0f to 140.0f,
            44.0f to 133.0f, 49.0f to 117.0f, 50.0f to 86.0f, 51.0f to 54.0f,
            44.0f to 40.0f, 52.0f to 33.0f, 60.0f to 29.0f
        ),
        poly(
            "ukr", "ইউক্রেন", "Ukraine", 49.0f, 31.4f,
            52.2f to 24.0f, 52.0f to 33.0f, 49.5f to 40.0f, 45.2f to 36.5f,
            44.4f to 33.5f, 46.5f to 30.5f, 48.2f to 22.5f
        ),
        poly(
            "usa", "যুক্তরাষ্ট্র (USA)", "United States", 39.0f, -98.5f,
            49.0f to -124.5f, 49.0f to -95.0f, 45.0f to -83.0f, 47.0f to -67.5f,
            39.0f to -74.5f, 25.5f to -80.2f, 29.5f to -85.5f, 26.0f to -97.2f,
            31.5f to -106.5f, 32.5f to -117.0f, 42.0f to -124.3f
        ),
        poly(
            "can", "কানাডা", "Canada", 56.1f, -106.3f,
            70.0f to -140.0f, 71.0f to -95.0f, 63.0f to -64.0f, 47.0f to -53.0f,
            45.0f to -75.0f, 42.0f to -83.0f, 49.0f to -95.0f, 49.0f to -124.5f, 59.0f to -138.0f
        ),
        poly(
            "mex", "মেক্সিকো", "Mexico", 23.6f, -102.5f,
            32.5f to -117.0f, 31.5f to -106.5f, 26.0f to -97.2f, 21.0f to -87.0f,
            15.0f to -92.5f, 18.0f to -103.5f, 24.0f to -110.5f
        ),
        poly(
            "bra", "ব্রাজিল", "Brazil", -14.2f, -51.9f,
            4.5f to -60.0f, 4.0f to -51.0f, -5.5f to -35.0f, -22.5f to -41.5f,
            -33.5f to -53.0f, -25.0f to -57.5f, -15.0f to -60.0f, -10.0f to -73.0f, 1.5f to -69.5f
        ),
        poly(
            "arg", "আর্জেন্টিনা", "Argentina", -38.4f, -63.6f,
            -22.0f to -65.0f, -25.5f to -54.5f, -34.5f to -57.0f, -42.0f to -64.0f,
            -54.8f to -66.5f, -51.0f to -73.0f, -35.0f to -70.5f, -24.0f to -68.0f
        ),
        poly(
            "tur", "তুরস্ক", "Turkey", 39.0f, 35.2f,
            42.0f to 27.0f, 41.8f to 41.5f, 37.0f to 44.5f, 36.2f to 36.0f, 36.5f to 27.5f, 40.5f to 26.2f
        ),
        poly(
            "irn", "ইরান", "Iran", 32.4f, 53.6f,
            39.5f to 44.5f, 38.0f to 58.0f, 35.5f to 61.2f, 25.3f to 61.4f, 27.0f to 56.0f, 30.0f to 48.5f, 35.5f to 45.5f
        ),
        poly(
            "sau", "সৌদি আরব", "Saudi Arabia", 23.8f, 45.0f,
            32.0f to 39.0f, 29.0f to 48.0f, 24.0f to 51.5f, 17.0f to 52.0f, 16.5f to 42.8f, 22.0f to 39.0f, 29.5f to 35.0f
        ),
        poly(
            "egy", "মিশর", "Egypt", 26.8f, 30.8f,
            31.5f to 25.0f, 31.2f to 34.2f, 28.0f to 34.5f, 22.0f to 36.8f, 22.0f to 25.0f
        ),
        poly(
            "gbr", "যুক্তরাজ্য (UK)", "United Kingdom", 54.0f, -2.0f,
            50.1f to -5.5f, 55.0f to -5.2f, 58.6f to -5.0f, 58.4f to -1.8f, 53.0f to 0.5f, 51.2f to 1.4f
        ),
        poly(
            "fra", "ফ্রান্স", "France", 46.5f, 2.2f,
            51.0f to 2.5f, 49.0f to 8.1f, 44.0f to 7.5f, 42.5f to 3.1f, 43.4f to -1.7f, 48.5f to -4.6f
        ),
        poly(
            "deu", "জার্মানি", "Germany", 51.1f, 10.4f,
            54.9f to 8.5f, 54.0f to 14.2f, 50.5f to 14.9f, 47.6f to 13.0f, 47.6f to 7.6f, 51.5f to 6.1f
        ),
        poly(
            "ita", "ইতালি", "Italy", 42.5f, 12.6f,
            46.8f to 10.5f, 46.4f to 13.8f, 44.0f to 12.6f, 40.2f to 18.4f, 37.9f to 15.6f, 40.8f to 14.0f, 44.3f to 8.9f
        ),
        poly(
            "esp", "স্পেন", "Spain", 40.4f, -3.7f,
            43.7f to -9.1f, 43.3f to -1.8f, 42.4f to 3.2f, 36.7f to -2.2f, 36.0f to -5.6f, 37.2f to -7.4f, 41.9f to -8.8f
        ),
        poly(
            "jpn", "জাপান", "Japan", 36.2f, 138.2f,
            31.2f to 130.5f, 35.5f to 136.5f, 40.5f to 141.5f, 45.2f to 144.5f, 42.0f to 140.0f, 34.0f to 131.0f
        ),
        poly(
            "aus", "অস্ট্রেলিয়া", "Australia", -25.2f, 133.7f,
            -12f to 131f, -15f to 136f, -11f to 142f, -19f to 148f, -27f to 153f,
            -37f to 150f, -38f to 141f, -33f to 134f, -35f to 116f, -26f to 113f, -15f to 125f
        ),
        poly(
            "zaf", "দক্ষিণ আফ্রিকা", "South Africa", -29.0f, 24.0f,
            -22.3f to 29.0f, -26.8f to 32.8f, -34.2f to 25.5f, -34.8f to 20.0f, -28.6f to 16.5f, -25.0f to 22.0f
        ),
        poly(
            "nga", "নাইজেরিয়া", "Nigeria", 9.0f, 8.6f,
            13.8f to 4.0f, 13.4f to 13.6f, 6.2f to 11.5f, 4.3f to 6.5f, 6.4f to 2.8f
        ),
        poly(
            "idn", "ইন্দোনেশিয়া", "Indonesia", -2.5f, 118.0f,
            5.5f to 95.5f, 1.5f to 118.5f, -1.5f to 140.5f, -8.8f to 139.0f, -8.5f to 106.0f, 1.5f to 98.5f
        ),
        poly(
            "mmr", "মিয়ানমার", "Myanmar", 21.9f, 95.9f,
            28.3f to 97.5f, 25.0f to 98.8f, 20.5f to 100.5f, 10.0f to 98.5f, 16.0f to 94.3f, 21.2f to 92.3f, 25.5f to 94.8f
        ),
        poly(
            "afg", "আফগানিস্তান", "Afghanistan", 33.9f, 67.7f,
            37.3f to 74.5f, 36.8f to 66.0f, 35.1f to 61.1f, 29.8f to 61.5f, 31.5f to 66.5f, 34.0f to 70.5f
        )
    )

    val globalCountries: List<GeoRegionDefinition> = listOf(
        // South & East Asia
        approxCountry("npl", "নেপাল", "Nepal", 28.4f, 84.1f, 3.2f, 7.2f),
        approxCountry("btn", "ভুটান", "Bhutan", 27.5f, 90.4f, 1.6f, 3.0f),
        approxCountry("lka", "শ্রীলঙ্কা", "Sri Lanka", 7.8f, 80.7f, 3.5f, 2.2f),
        approxCountry("mdv", "মালদ্বীপ", "Maldives", 3.2f, 73.2f, 4.0f, 2.0f),
        approxCountry("tha", "থাইল্যান্ড", "Thailand", 15.8f, 100.9f, 10.5f, 5.5f),
        approxCountry("vnm", "ভিয়েতনাম", "Vietnam", 14.0f, 108.2f, 12.0f, 4.5f),
        approxCountry("khm", "কম্বোডিয়া", "Cambodia", 12.5f, 104.9f, 4.0f, 4.5f),
        approxCountry("lao", "লাওস", "Laos", 19.8f, 102.5f, 6.5f, 4.0f),
        approxCountry("mys", "মালয়েশিয়া", "Malaysia", 4.2f, 102.0f, 5.0f, 12.0f),
        approxCountry("sgp", "সিঙ্গাপুর", "Singapore", 1.35f, 103.8f, 1.0f, 1.0f),
        approxCountry("phl", "ফিলিপাইন", "Philippines", 12.8f, 121.7f, 11.5f, 5.5f),
        approxCountry("brn", "ব্রুনাই", "Brunei", 4.5f, 114.7f, 1.2f, 1.4f),
        approxCountry("tls", "পূর্ব তিমুর", "Timor-Leste", -8.8f, 125.7f, 1.4f, 2.4f),
        approxCountry("kor", "দক্ষিণ কোরিয়া", "South Korea", 35.9f, 127.7f, 4.2f, 3.0f),
        approxCountry("prk", "উত্তর কোরিয়া", "North Korea", 40.3f, 127.5f, 4.8f, 4.2f),
        approxCountry("twn", "তাইওয়ান", "Taiwan", 23.7f, 121.0f, 3.2f, 1.8f),
        approxCountry("mng", "মঙ্গোলিয়া", "Mongolia", 46.8f, 103.8f, 9.0f, 26.0f),
        approxCountry("kaz", "কাজাখস্তান", "Kazakhstan", 48.0f, 66.9f, 13.0f, 32.0f),
        approxCountry("uzb", "উজবেকিস্তান", "Uzbekistan", 41.3f, 64.5f, 6.5f, 13.0f),
        approxCountry("tkm", "তুর্কমেনিস্তান", "Turkmenistan", 38.9f, 59.5f, 6.0f, 11.0f),
        approxCountry("kgz", "কিরগিজস্তান", "Kyrgyzstan", 41.2f, 74.7f, 3.5f, 9.0f),
        approxCountry("tjk", "তাজিকিস্তান", "Tajikistan", 38.8f, 71.2f, 3.2f, 6.0f),

        // Middle East & Caucasus
        approxCountry("irq", "ইরাক", "Iraq", 33.2f, 43.7f, 7.0f, 8.5f),
        approxCountry("syr", "সিরিয়া", "Syria", 34.8f, 38.9f, 4.2f, 6.0f),
        approxCountry("jor", "জর্ডান", "Jordan", 30.6f, 36.2f, 4.0f, 3.5f),
        approxCountry("lbn", "লেবানন", "Lebanon", 33.8f, 35.8f, 1.6f, 1.2f),
        approxCountry("pse", "ফিলিস্তিন", "Palestine", 31.9f, 35.2f, 2.0f, 1.4f),
        approxCountry("isr", "ইসরায়েল", "Israel", 31.0f, 34.8f, 3.2f, 1.4f),
        approxCountry("are", "সংযুক্ত আরব আমিরাত", "UAE", 24.0f, 54.0f, 2.8f, 4.0f),
        approxCountry("qat", "কাতার", "Qatar", 25.3f, 51.2f, 1.5f, 1.0f),
        approxCountry("kwt", "কুয়েত", "Kuwait", 29.3f, 47.5f, 1.5f, 1.8f),
        approxCountry("bhr", "বাহরাইন", "Bahrain", 26.0f, 50.5f, 1.0f, 1.0f),
        approxCountry("omn", "ওমান", "Oman", 21.4f, 55.9f, 6.5f, 6.5f),
        approxCountry("yem", "ইয়েমেন", "Yemen", 15.5f, 48.5f, 5.5f, 9.5f),
        approxCountry("geo", "জর্জিয়া", "Georgia", 42.3f, 43.3f, 2.2f, 5.5f),
        approxCountry("arm", "আর্মেনিয়া", "Armenia", 40.0f, 45.0f, 2.0f, 2.5f),
        approxCountry("aze", "আজারবাইজান", "Azerbaijan", 40.1f, 47.5f, 2.8f, 4.5f),
        approxCountry("cyp", "সাইপ্রাস", "Cyprus", 35.1f, 33.4f, 1.2f, 2.0f),

        // Europe
        approxCountry("irl", "আয়ারল্যান্ড", "Ireland", 53.4f, -8.2f, 3.5f, 3.8f),
        approxCountry("prt", "পর্তুগাল", "Portugal", 39.4f, -8.2f, 5.0f, 2.8f),
        approxCountry("nld", "নেদারল্যান্ডস", "Netherlands", 52.1f, 5.3f, 2.5f, 3.0f),
        approxCountry("bel", "বেলজিয়াম", "Belgium", 50.5f, 4.5f, 2.0f, 3.0f),
        approxCountry("lux", "লুক্সেমবার্গ", "Luxembourg", 49.8f, 6.1f, 1.0f, 1.0f),
        approxCountry("che", "সুইজারল্যান্ড", "Switzerland", 46.8f, 8.2f, 2.0f, 4.0f),
        approxCountry("aut", "অস্ট্রিয়া", "Austria", 47.5f, 14.5f, 2.5f, 6.5f),
        approxCountry("pol", "পোল্যান্ড", "Poland", 52.0f, 19.1f, 5.2f, 9.0f),
        approxCountry("cze", "চেক প্রজাতন্ত্র", "Czechia", 49.8f, 15.5f, 2.4f, 5.5f),
        approxCountry("svk", "স্লোভাকিয়া", "Slovakia", 48.7f, 19.7f, 1.8f, 4.5f),
        approxCountry("hun", "হাঙ্গেরি", "Hungary", 47.1f, 19.5f, 2.5f, 5.5f),
        approxCountry("rou", "রোমানিয়া", "Romania", 45.9f, 24.9f, 4.2f, 7.5f),
        approxCountry("bgr", "বুলগেরিয়া", "Bulgaria", 42.7f, 25.5f, 2.8f, 5.5f),
        approxCountry("grc", "গ্রিস", "Greece", 39.0f, 21.8f, 5.0f, 6.5f),
        approxCountry("dnk", "ডেনমার্ক", "Denmark", 56.2f, 9.5f, 2.8f, 4.0f),
        approxCountry("nor", "নরওয়ে", "Norway", 64.5f, 12.0f, 12.0f, 8.0f),
        approxCountry("swe", "সুইডেন", "Sweden", 62.0f, 15.0f, 12.0f, 8.0f),
        approxCountry("fin", "ফিনল্যান্ড", "Finland", 64.0f, 26.0f, 9.5f, 8.5f),
        approxCountry("isl", "আইসল্যান্ড", "Iceland", 64.9f, -19.0f, 3.0f, 8.0f),
        approxCountry("blr", "বেলারুশ", "Belarus", 53.7f, 27.9f, 4.8f, 8.0f),
        approxCountry("est", "এস্তোনিয়া", "Estonia", 58.6f, 25.0f, 1.8f, 4.5f),
        approxCountry("lva", "লাটভিয়া", "Latvia", 56.9f, 24.6f, 2.0f, 5.0f),
        approxCountry("ltu", "লিথুয়ানিয়া", "Lithuania", 55.2f, 23.9f, 2.4f, 4.8f),
        approxCountry("mda", "মলদোভা", "Moldova", 47.4f, 28.3f, 2.5f, 2.5f),
        approxCountry("srb", "সার্বিয়া", "Serbia", 44.0f, 21.0f, 3.2f, 3.5f),
        approxCountry("hrv", "ক্রোয়েশিয়া", "Croatia", 45.1f, 15.2f, 2.8f, 4.5f),
        approxCountry("bih", "বসনিয়া ও হার্জেগোভিনা", "Bosnia & Herzegovina", 43.9f, 17.6f, 2.4f, 3.2f),
        approxCountry("alb", "আলবেনিয়া", "Albania", 41.1f, 20.1f, 2.6f, 1.8f),
        approxCountry("mkd", "উত্তর মেসিডোনিয়া", "North Macedonia", 41.6f, 21.7f, 1.6f, 2.2f),
        approxCountry("svn", "স্লোভেনিয়া", "Slovenia", 46.1f, 14.9f, 1.5f, 2.5f),
        approxCountry("mne", "মন্টেনেগ্রো", "Montenegro", 42.7f, 19.3f, 1.5f, 1.6f),

        // Africa
        approxCountry("lby", "লিবিয়া", "Libya", 26.3f, 17.2f, 11.0f, 14.0f),
        approxCountry("tun", "তিউনিসিয়া", "Tunisia", 33.8f, 9.5f, 6.0f, 3.5f),
        approxCountry("dza", "আলজেরিয়া", "Algeria", 28.0f, 1.6f, 15.0f, 17.0f),
        approxCountry("mar", "মরক্কো", "Morocco", 31.8f, -7.1f, 7.5f, 9.0f),
        approxCountry("sdn", "সুদান", "Sudan", 15.5f, 30.2f, 11.0f, 13.0f),
        approxCountry("ssd", "দক্ষিণ সুদান", "South Sudan", 6.8f, 31.3f, 6.0f, 8.5f),
        approxCountry("eth", "ইথিওপিয়া", "Ethiopia", 9.1f, 40.5f, 10.0f, 13.0f),
        approxCountry("eri", "ইরিত্রিয়া", "Eritrea", 15.2f, 39.7f, 3.5f, 5.0f),
        approxCountry("som", "সোমালিয়া", "Somalia", 5.1f, 46.2f, 11.0f, 7.5f),
        approxCountry("dji", "জিবুতি", "Djibouti", 11.8f, 42.6f, 1.5f, 1.5f),
        approxCountry("ken", "কেনিয়া", "Kenya", 0.0f, 37.9f, 7.5f, 7.0f),
        approxCountry("uga", "উগান্ডা", "Uganda", 1.3f, 32.3f, 4.5f, 4.5f),
        approxCountry("tza", "তানজানিয়া", "Tanzania", -6.3f, 34.8f, 9.0f, 9.5f),
        approxCountry("rwa", "রুয়ান্ডা", "Rwanda", -1.9f, 29.8f, 1.5f, 1.6f),
        approxCountry("bdi", "বুরুন্ডি", "Burundi", -3.3f, 29.9f, 1.5f, 1.5f),
        approxCountry("cod", "কঙ্গো (DRC)", "DR Congo", -4.0f, 21.7f, 14.0f, 16.0f),
        approxCountry("cog", "কঙ্গো প্রজাতন্ত্র", "Republic of Congo", -0.2f, 15.8f, 7.0f, 6.0f),
        approxCountry("gab", "গ্যাবন", "Gabon", -0.8f, 11.6f, 4.5f, 4.5f),
        approxCountry("cmr", "ক্যামেরুন", "Cameroon", 7.3f, 12.3f, 9.0f, 6.5f),
        approxCountry("tcd", "চাদ", "Chad", 15.4f, 18.7f, 14.0f, 9.5f),
        approxCountry("ner", "নাইজার", "Niger", 17.6f, 8.0f, 10.5f, 13.0f),
        approxCountry("mli", "মালি", "Mali", 17.5f, -3.9f, 12.5f, 14.0f),
        approxCountry("mrt", "মৌরিতানিয়া", "Mauritania", 21.0f, -10.9f, 10.0f, 11.0f),
        approxCountry("sen", "সেনেগাল", "Senegal", 14.5f, -14.4f, 4.0f, 5.5f),
        approxCountry("gin", "গিনি", "Guinea", 9.9f, -9.7f, 4.5f, 6.5f),
        approxCountry("sle", "সিয়েরা লিওন", "Sierra Leone", 8.4f, -11.7f, 2.5f, 2.5f),
        approxCountry("lbr", "লাইবেরিয়া", "Liberia", 6.4f, -9.4f, 3.0f, 3.5f),
        approxCountry("civ", "আইভরি কোস্ট", "Ivory Coast", 7.5f, -5.5f, 5.0f, 5.5f),
        approxCountry("bfa", "বুরকিনা ফাসো", "Burkina Faso", 12.2f, -1.5f, 4.5f, 6.5f),
        approxCountry("gha", "ঘানা", "Ghana", 7.9f, -1.0f, 5.5f, 3.5f),
        approxCountry("tgo", "টোগো", "Togo", 8.6f, 0.8f, 4.5f, 1.6f),
        approxCountry("ben", "বেনিন", "Benin", 9.3f, 2.3f, 5.0f, 2.2f),
        approxCountry("ago", "অ্যাঙ্গোলা", "Angola", -11.2f, 17.8f, 11.0f, 11.0f),
        approxCountry("zmb", "জাম্বিয়া", "Zambia", -13.1f, 27.8f, 8.0f, 10.0f),
        approxCountry("zwe", "জিম্বাবুয়ে", "Zimbabwe", -19.0f, 29.1f, 5.5f, 6.5f),
        approxCountry("moz", "মোজাম্বিক", "Mozambique", -18.6f, 35.5f, 14.0f, 8.0f),
        approxCountry("mwi", "মালাউই", "Malawi", -13.2f, 34.3f, 6.5f, 2.5f),
        approxCountry("mdg", "মাদাগাস্কার", "Madagascar", -18.7f, 46.8f, 12.0f, 6.0f),
        approxCountry("bwa", "বতসোয়ানা", "Botswana", -22.3f, 24.6f, 7.5f, 8.5f),
        approxCountry("nam", "নামিবিয়া", "Namibia", -22.9f, 18.4f, 10.5f, 9.5f),

        // Americas & Caribbean
        approxCountry("gtm", "গুয়াতেমালা", "Guatemala", 15.7f, -90.2f, 3.5f, 3.5f),
        approxCountry("blz", "বেলিজ", "Belize", 17.1f, -88.5f, 2.0f, 1.4f),
        approxCountry("hnd", "হন্ডুরাস", "Honduras", 15.2f, -86.2f, 3.0f, 5.0f),
        approxCountry("slv", "এল সালভাদর", "El Salvador", 13.7f, -88.8f, 1.2f, 2.2f),
        approxCountry("nic", "নিকারাগুয়া", "Nicaragua", 12.8f, -85.2f, 3.5f, 4.0f),
        approxCountry("cri", "কোস্টারিকা", "Costa Rica", 9.7f, -83.7f, 2.5f, 2.8f),
        approxCountry("pan", "পানামা", "Panama", 8.5f, -80.7f, 2.0f, 5.0f),
        approxCountry("cub", "কিউবা", "Cuba", 21.5f, -77.7f, 3.2f, 10.0f),
        approxCountry("jam", "জ্যামাইকা", "Jamaica", 18.1f, -77.3f, 1.0f, 2.0f),
        approxCountry("hti", "হাইতি", "Haiti", 18.9f, -72.2f, 1.8f, 2.5f),
        approxCountry("dom", "ডোমিনিকান প্রজাতন্ত্র", "Dominican Republic", 18.7f, -70.1f, 2.0f, 3.2f),
        approxCountry("col", "কলম্বিয়া", "Colombia", 4.5f, -74.3f, 12.0f, 9.5f),
        approxCountry("ven", "ভেনেজুয়েলা", "Venezuela", 6.4f, -66.5f, 8.5f, 11.0f),
        approxCountry("guy", "গায়ানা", "Guyana", 4.8f, -58.9f, 5.5f, 3.8f),
        approxCountry("sur", "সুরিনাম", "Suriname", 3.9f, -56.0f, 3.8f, 3.5f),
        approxCountry("ecu", "ইকুয়েডর", "Ecuador", -1.8f, -78.1f, 5.5f, 5.0f),
        approxCountry("per", "পেরু", "Peru", -9.1f, -75.0f, 15.0f, 11.0f),
        approxCountry("bol", "বলিভিয়া", "Bolivia", -16.2f, -63.5f, 10.5f, 10.0f),
        approxCountry("pry", "প্যারাগুয়ে", "Paraguay", -23.4f, -58.4f, 6.5f, 7.0f),
        approxCountry("chl", "চিলি", "Chile", -35.6f, -71.5f, 28.0f, 4.0f),
        approxCountry("ury", "উরুগুয়ে", "Uruguay", -32.5f, -55.7f, 4.5f, 5.0f),

        // Oceania & Greenland
        approxCountry("nzl", "নিউজিল্যান্ড", "New Zealand", -40.9f, 174.8f, 11.0f, 8.0f),
        approxCountry("png", "পাপুয়া নিউ গিনি", "Papua New Guinea", -6.3f, 143.9f, 7.0f, 11.0f),
        approxCountry("fji", "ফিজি", "Fiji", -17.7f, 178.0f, 2.5f, 3.0f),
        approxCountry("grl", "গ্রিনল্যান্ড", "Greenland", 71.7f, -42.6f, 18.0f, 30.0f)
    )

    val historicalEmpires: List<GeoRegionDefinition> = listOf(
        poly(
            "emp_bengal", "বাংলা সালতানাত (ঐতিহাসিক)", "Bengal Sultanate", 24.3f, 89.2f,
            27.2f to 84.5f, 27.0f to 91.5f, 24.5f to 93.2f, 20.5f to 92.5f,
            19.5f to 85.2f, 23.0f to 84.0f, isHistorical = true
        ),
        poly(
            "emp_mughal", "মোঘল সাম্রাজ্য (১৭০০)", "Mughal Empire", 26.5f, 78.0f,
            36.0f to 67.0f, 35.5f to 77.5f, 27.5f to 89.5f, 22.0f to 92.2f,
            12.5f to 80.2f, 13.0f to 74.5f, 23.5f to 68.5f, 30.0f to 62.0f, isHistorical = true
        ),
        poly(
            "emp_maurya", "মৌর্য সাম্রাজ্য (প্রাচীন ভারত)", "Maurya Empire", 24.5f, 79.0f,
            35.0f to 66.0f, 32.0f to 78.0f, 27.0f to 90.0f, 13.0f to 80.5f,
            13.5f to 74.5f, 24.0f to 67.5f, 31.0f to 62.0f, isHistorical = true
        ),
        poly(
            "emp_ottoman", "উসমানীয় সাম্রাজ্য (১৬৮৩)", "Ottoman Empire", 39.5f, 31.0f,
            47.5f to 16.5f, 48.0f to 29.0f, 45.0f to 39.0f, 38.0f to 44.5f,
            30.0f to 48.0f, 16.0f to 43.0f, 22.0f to 36.0f, 32.0f to 13.0f,
            36.5f to 1.0f, 37.0f to 22.0f, 43.0f to 16.0f, isHistorical = true
        ),
        poly(
            "emp_roman", "রোমান সাম্রাজ্য (১১৭ খ্রি.)", "Roman Empire", 41.9f, 12.5f,
            55.0f to -4.0f, 51.0f to 7.0f, 48.0f to 16.0f, 45.0f to 29.0f,
            38.0f to 42.0f, 30.0f to 36.0f, 26.0f to 32.0f, 35.5f to -6.0f,
            43.0f to -9.0f, isHistorical = true
        ),
        poly(
            "emp_persian", "পারস্য সাম্রাজ্য", "Persian Empire", 32.0f, 52.0f,
            41.0f to 26.0f, 42.5f to 45.0f, 41.0f to 68.0f, 33.0f to 72.0f,
            25.0f to 66.0f, 26.0f to 48.0f, 30.5f to 31.0f, 37.0f to 27.0f, isHistorical = true
        ),
        poly(
            "emp_abbasid", "আব্বাসীয় খিলাফত (৮৫০ খ্রি.)", "Abbasid Caliphate", 33.0f, 44.0f,
            40.5f to 35.0f, 42.0f to 65.0f, 33.5f to 71.0f, 14.0f to 45.0f,
            24.0f to 32.0f, 36.5f to 8.0f, 37.0f to 30.0f, isHistorical = true
        ),
        poly(
            "emp_mongol", "মঙ্গোল সাম্রাজ্য (১২৭৯)", "Mongol Empire", 46.0f, 88.0f,
            58.0f to 30.0f, 58.0f to 95.0f, 53.0f to 132.0f, 22.0f to 114.0f,
            28.0f to 95.0f, 27.0f to 52.0f, 38.0f to 35.0f, 48.0f to 22.0f, isHistorical = true
        ),
        poly(
            "civ_indus", "সিন্ধু সভ্যতা (প্রাচীন)", "Indus Valley Civ", 28.5f, 69.5f,
            33.5f to 70.5f, 32.5f to 76.0f, 27.5f to 74.5f, 22.5f to 70.5f,
            25.0f to 64.5f, 30.5f to 66.0f, isHistorical = true
        ),
        poly(
            "civ_mesopotamia", "মেসোপটেমিয়া সভ্যতা", "Mesopotamia Civ", 33.2f, 44.0f,
            37.5f to 38.5f, 36.5f to 45.5f, 30.0f to 48.5f, 30.5f to 43.0f, 35.0f to 38.0f, isHistorical = true
        ),
        poly(
            "civ_egypt", "প্রাচীন মিশরীয় সভ্যতা", "Ancient Egypt Civ", 26.5f, 31.2f,
            31.4f to 29.5f, 31.4f to 32.8f, 22.0f to 33.0f, 22.0f to 29.8f, isHistorical = true
        ),
        poly(
            "civ_inca", "ইনকা সাম্রাজ্য (পেরু)", "Inca Empire", -13.5f, -72.0f,
            1.0f to -78.0f, -13.5f to -68.0f, -33.0f to -71.5f, -15.0f to -75.5f, isHistorical = true
        )
    )
}
