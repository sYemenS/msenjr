package com.example.data.model

data class CountryRegion(
    val countryName: String,
    val flag: String,
    val cities: List<String>,
    val displayName: String = when (countryName) {
        "المملكة العربية السعودية" -> "السعودية"
        "الإمارات العربية المتحدة" -> "الإمارات"
        "دولة الكويت" -> "الكويت"
        "دولة قطر" -> "قطر"
        "مملكة البحرين" -> "البحرين"
        "سلطنة عُمان" -> "عُمان"
        "جمهورية مصر العربية" -> "مصر"
        "المملكة الأردنية الهاشمية" -> "الأردن"
        "المملكة المغربية" -> "المغرب"
        else -> countryName
    }
)

object ArabCountriesData {
    val countries: List<CountryRegion> = listOf(
        CountryRegion(
            countryName = "المملكة العربية السعودية",
            flag = "🇸🇦",
            cities = listOf("الكل", "الرياض", "جدة", "مكة المكرمة", "المدينة المنورة", "الدمام", "الخبر", "القصيم", "الطائف", "أبها", "تبوك", "حائل")
        ),
        CountryRegion(
            countryName = "الإمارات العربية المتحدة",
            flag = "🇦🇪",
            cities = listOf("الكل", "دبي", "أبوظبي", "الشارقة", "عجمان", "العين", "رأس الخيمة", "الفجيرة")
        ),
        CountryRegion(
            countryName = "دولة الكويت",
            flag = "🇰🇼",
            cities = listOf("الكل", "العاصمة", "حولي", "الفروانية", "الأحمدي", "مبارك الكبير", "الجهراء")
        ),
        CountryRegion(
            countryName = "دولة قطر",
            flag = "🇶🇦",
            cities = listOf("الكل", "الدوحة", "الريان", "الوكرة", "الخور")
        ),
        CountryRegion(
            countryName = "مملكة البحرين",
            flag = "🇧🇭",
            cities = listOf("الكل", "المنامة", "المحرق", "الرفاع", "مدينة حمد")
        ),
        CountryRegion(
            countryName = "سلطنة عُمان",
            flag = "🇴🇲",
            cities = listOf("الكل", "مسقط", "صلالة", "صحار", "نزوى")
        ),
        CountryRegion(
            countryName = "جمهورية مصر العربية",
            flag = "🇪🇬",
            cities = listOf("الكل", "القاهرة", "الإسكندرية", "الجيزة", "المنصورة", "طنطا")
        ),
        CountryRegion(
            countryName = "المملكة الأردنية الهاشمية",
            flag = "🇯🇴",
            cities = listOf("الكل", "عمان", "إربد", "الزرقاء", "العقبة")
        ),
        CountryRegion(
            countryName = "المملكة المغربية",
            flag = "🇲🇦",
            cities = listOf("الكل", "الدار البيضاء", "الرباط", "مراكش", "فاس", "طنجة")
        )
    )

    fun getCitiesForCountry(countryQuery: String): List<String> {
        if (countryQuery == "الكل" || countryQuery.isBlank()) {
            return listOf("الكل")
        }
        val normQuery = normalizeArabicText(countryQuery)
            .replace("المتحده", "")
            .replace("المملكه", "")
            .replace("العربيه", "")
            .replace("دوله", "")
            .replace("جمهوريه", "")
            .replace("سلطنه", "")
            .removePrefix("ال")
            .trim()

        return countries.firstOrNull { c ->
            val normName = normalizeArabicText(c.countryName)
            val normDisplay = normalizeArabicText(c.displayName)
            normName.contains(normQuery) ||
                normDisplay.contains(normQuery) ||
                normQuery.contains(normDisplay.removePrefix("ال"))
        }?.cities ?: listOf("الكل", "المركز الرئيسي")
    }
}

/**
 * دالة لتوحيد النصوص العربية (Normalize Arabic Text)
 * تتجاهل الفروق بين أشكال الهمزات (أ، إ، آ، ٱ، ا)، والتاء المربوطة والهاء (ة، ه)،
 * والألف المقصورة والياء (ى، ي)، وتحذف علامات التشكيل والتطويل.
 */
fun normalizeArabicText(text: String): String {
    if (text.isBlank()) return ""
    return text
        .trim()
        .lowercase()
        // 1. توحيد جميع الهمزات إلى ألف مجردة (ا)
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ٱ', 'ا')
        // 2. توحيد التاء المربوطة (ة) والهاء (ه)
        .replace('ة', 'ه')
        // 3. توحيد الألف المقصورة (ى) والياء (ي)
        .replace('ى', 'ي')
        // 4. حذف حركات التشكيل والتنوين
        .replace(Regex("[\u064B-\u065F\u0670]"), "")
        // 5. حذف التطويل (الكشيدة)
        .replace("ـ", "")
}

/**
 * فحص مطابقة الدولة بنظام التضمين الجزئي (Includes) بعد توحيد النصوص العربية
 * بحيث يفحص حقل الدولة، وحقل المدينة/المنطقة (مثل "الفجيرة - الامارات")، وحقل الجنسية (مثل "اماراتية")،
 * مع إزالة كلمة "المتحدة" تلقائياً عند المقارنة.
 */
fun matchesArabicCountryFilter(
    selectedFilter: String,
    countryField: String,
    cityField: String,
    nationalityField: String = "",
    titleField: String = "",
    notesField: String = ""
): Boolean {
    if (selectedFilter == "الكل" || selectedFilter.isBlank()) {
        return true
    }

    // تجهيز وتوحيد نص الفلتر وإزالة الكلمات الزائدة
    val normFilter = normalizeArabicText(selectedFilter)
        .replace("المتحده", "")
        .replace("المملكه", "")
        .replace("العربيه", "")
        .replace("دوله", "")
        .replace("جمهوريه", "")
        .replace("سلطنه", "")
        .replace("الهاشميه", "")
        .replace("المغربيه", "")
        .trim()

    // استخراج الكلمة المفتاحية الجوهرية بدون "ال" التعريف (مثل: "امارات"، "سعود"، "كويت"، "بحرين"، "قطر"، "مصر"، "اردن"، "مغرب")
    val filterCore = normFilter.removePrefix("ال").trim()

    // توحيد نصوص الحقول التابعة للطلب بعد إزالة "المتحدة"
    val normCountry = normalizeArabicText(countryField).replace("المتحده", "").trim()
    val normCity = normalizeArabicText(cityField).replace("المتحده", "").trim()
    val normNationality = normalizeArabicText(nationalityField).trim()
    val normTitle = normalizeArabicText(titleField).trim()
    val normNotes = normalizeArabicText(notesField).trim()

    // تجميع الحقول لفحص التضمين الشامل
    val combinedListingInfo = "$normCountry | $normCity | $normNationality | $normTitle | $normNotes"

    // 1. فحص التضمين الجزئي للفترة الكاملة (مثلاً "الامارات")
    if (normFilter.isNotBlank()) {
        if (normCountry.contains(normFilter) ||
            normCity.contains(normFilter) ||
            normNationality.contains(normFilter) ||
            combinedListingInfo.contains(normFilter)
        ) {
            return true
        }
    }

    // 2. فحص التضمين الجزئي للجذر الجوهري (مثلاً "امارات" تطابق "اماراتية"، "الفجيرة - الامارات"، "الامارات")
    if (filterCore.isNotBlank() && filterCore.length >= 3) {
        if (combinedListingInfo.contains(filterCore)) {
            return true
        }
    }

    // 3. فحص عكسي: إذا كانت دولة الطلب مذكورة في الفلتر المختار
    val countryCore = normCountry.removePrefix("ال").trim()
    if (countryCore.isNotBlank() && countryCore.length >= 3 && normFilter.contains(countryCore)) {
        return true
    }

    return false
}

/**
 * دالة مساعدة لتنسيق اسم الدولة للعرض المختصر الأنيق في البطاقات والشارات
 */
fun formatShortCountryName(country: String): String {
    val norm = normalizeArabicText(country)
    return when {
        norm.contains("امارات") -> "الإمارات"
        norm.contains("سعود") -> "السعودية"
        norm.contains("كويت") -> "الكويت"
        norm.contains("قطر") -> "قطر"
        norm.contains("بحرين") -> "البحرين"
        norm.contains("عمان") -> "عُمان"
        norm.contains("مصر") -> "مصر"
        norm.contains("اردن") -> "الأردن"
        norm.contains("مغرب") -> "المغرب"
        else -> country
            .replace("المملكة العربية ", "")
            .replace("الإمارات العربية المتحدة", "الإمارات")
            .replace("الإمارات العربية ", "الإمارات ")
            .replace("دولة ", "")
            .replace("جمهورية ", "")
            .replace("سلطنة ", "")
            .trim()
    }
}
