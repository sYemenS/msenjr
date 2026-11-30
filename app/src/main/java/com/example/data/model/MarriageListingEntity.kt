package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "marriage_listings",
    foreignKeys = [
        ForeignKey(
            entity = MatchmakerEntity::class,
            parentColumns = ["id"],
            childColumns = ["matchmakerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["matchmakerId"]),
        Index(value = ["country", "city"]),
        Index(value = ["gender"])
    ]
)
data class MarriageListingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val matchmakerId: Long, // Relational link to the Matchmaker who published this listing
    val title: String, // Short summary headline
    val gender: String, // "طلب عروس" (for a groom) or "طلب عريس" (for a bride)
    val age: Int,
    val country: String,
    val city: String,
    val nationality: String,
    val tribeFamily: String = "غير محدد", // قبيلي / خضيري / غير ذلك
    val maritalStatus: String, // أعزب/عزباء، مطلق/مطلقة، أرمل/أرملة
    val education: String, // ثانوي، بكالوريوس، ماجستير، دكتوراه
    val job: String, // موظف حكومي، قطاع خاص، أعمال حرة، رائد أعمال، إلخ
    val height: Int = 170, // in cm
    val weight: Int = 70, // in kg
    val religiousStatus: String = "ملتزم ومحافظ",
    val housingStatus: String = "سكن مستقل جاهز",
    val mahrConditions: String = "مهر ميسر حسب العرف والشرع",
    val specificationsSought: String, // المواصفات والشروط المطلوبة في الطرف الآخر
    val notes: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isBrideListing: Boolean
        get() = when {
            gender == "عروسة" || gender == "عروس" || gender.contains("أنثى") || gender.contains("عروسة") -> true
            gender == "عريس" || gender.contains("ذكر") -> false
            maritalStatus in listOf("عزباء", "مطلقة", "أرملة") ||
                title.contains("فتاة") || title.contains("طبيبة") || title.contains("معلمة") ||
                title.contains("مهندسة") || title.contains("سيدة") || title.contains("عروسة") -> true
            else -> false
        }

    val personGenderLabel: String
        get() = if (isBrideListing) "أنثى" else "ذكر"

    val requestTypeLabel: String
        get() = if (isBrideListing) "عروسة" else "عريس"

    val badgeDisplayText: String
        get() = if (isBrideListing) "عروسة (أنثى)" else "عريس (ذكر)"
}

const val DUPLICATE_LISTING_ERROR_MESSAGE =
    "عذراً، لا يمكن نشر هذا الطلب لأنه مطابق لطلب آخر قمتِ بنشره مسبقاً. يرجى كتابة مواصفات طلب جديد ومختلف."

/**
 * تنظيف النصوص من المسافات الزائدة وعلامات الترقيم وتوحيد الحروف العربية للمقارنة الدقيقة
 */
fun cleanTextForDuplicateCheck(text: String): String {
    if (text.isBlank()) return ""
    return normalizeArabicText(text)
        .replace(Regex("[\\p{Punct}،؛؟!ـ\\-_•|/\\\\]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
}

/**
 * حساب نسبة التشابه بين نصين بعد التنظيف (بين 0.0 و 1.0)
 */
fun calculateTextSimilarity(rawText1: String, rawText2: String): Double {
    val s1 = cleanTextForDuplicateCheck(rawText1)
    val s2 = cleanTextForDuplicateCheck(rawText2)

    if (s1.isEmpty() && s2.isEmpty()) return 1.0
    if (s1.isEmpty() || s2.isEmpty()) return 0.0
    if (s1 == s2) return 1.0

    // 1. تشابه الأحرف عبر مسافة Levenshtein
    val maxLen = maxOf(s1.length, s2.length)
    val editDist = levenshteinDistance(s1, s2)
    val charSimilarity = 1.0 - (editDist.toDouble() / maxLen.toDouble())

    // 2. تشابه الكلمات (Dice Coefficient على الكلمات)
    val words1 = s1.split(" ").filter { it.isNotBlank() }
    val words2 = s2.split(" ").filter { it.isNotBlank() }
    val wordSimilarity = if (words1.isNotEmpty() && words2.isNotEmpty()) {
        val set1 = words1.toSet()
        val set2 = words2.toSet()
        val intersectionCount = set1.intersect(set2).size
        (2.0 * intersectionCount) / (set1.size + set2.size).toDouble()
    } else {
        0.0
    }

    return maxOf(charSimilarity, wordSimilarity)
}

private fun levenshteinDistance(lhs: CharSequence, rhs: CharSequence): Int {
    val lhsLength = lhs.length
    val rhsLength = rhs.length

    var cost = IntArray(lhsLength + 1) { it }
    var newCost = IntArray(lhsLength + 1)

    for (i in 1..rhsLength) {
        newCost[0] = i
        for (j in 1..lhsLength) {
            val match = if (lhs[j - 1] == rhs[i - 1]) 0 else 1
            val costReplace = cost[j - 1] + match
            val costInsert = cost[j] + 1
            val costDelete = newCost[j - 1] + 1
            newCost[j] = minOf(costInsert, costDelete, costReplace)
        }
        val swap = cost
        cost = newCost
        newCost = swap
    }
    return cost[lhsLength]
}

/**
 * فحص ما إذا كان الطلب الجديد مطابقاً أو مشابهاً جداً لطلب سابق لنفس الخطابة:
 * أ) تطابق نص "المواصفات المطلوبة / الوصف" أو "العنوان" بنسبة كبيرة أو بشكل حرفي.
 * ب) أو تطابق جميع المواصفات الأساسية معاً لنفس الخطابة (النوع، المدينة، العمر، الحالة الاجتماعية، الجنسية، والمؤهل) مع نفس الوصف.
 */
fun MarriageListingEntity.isDuplicateOf(existing: MarriageListingEntity): Boolean {
    // تجاهل مقارنة الطلب بنفسه عند التعديل
    if (this.id != 0L && this.id == existing.id) return false
    // المقارنة تكون ضمن طلبات نفس الخطابة النشطة
    if (this.matchmakerId != existing.matchmakerId) return false
    if (!existing.isActive) return false

    val newSpecsClean = cleanTextForDuplicateCheck(this.specificationsSought)
    val existingSpecsClean = cleanTextForDuplicateCheck(existing.specificationsSought)

    val newTitleClean = cleanTextForDuplicateCheck(this.title)
    val existingTitleClean = cleanTextForDuplicateCheck(existing.title)

    // أ-1) تطابق نص "المواصفات المطلوبة / الوصف" بشكل حرفي أو بنسبة كبيرة (>= 85%)
    val specsSimilarity = calculateTextSimilarity(newSpecsClean, existingSpecsClean)
    if (newSpecsClean.isNotBlank() && existingSpecsClean.isNotBlank()) {
        if (newSpecsClean == existingSpecsClean || specsSimilarity >= 0.85) {
            return true
        }
    }

    // أ-2) تطابق "العنوان" بشكل حرفي أو بنسبة كبيرة جداً (>= 90%)
    val titleSimilarity = calculateTextSimilarity(newTitleClean, existingTitleClean)
    if (newTitleClean.isNotBlank() && existingTitleClean.isNotBlank()) {
        if (newTitleClean == existingTitleClean || titleSimilarity >= 0.90) {
            return true
        }
    }

    // ب) تطابق جميع المواصفات الأساسية معاً لنفس الخطابة (النوع، المدينة، العمر، الحالة الاجتماعية، الجنسية، والمؤهل) مع نفس الوصف
    val sameCoreSpecs =
        this.isBrideListing == existing.isBrideListing &&
            cleanTextForDuplicateCheck(this.city) == cleanTextForDuplicateCheck(existing.city) &&
            this.age == existing.age &&
            cleanTextForDuplicateCheck(this.maritalStatus) == cleanTextForDuplicateCheck(existing.maritalStatus) &&
            cleanTextForDuplicateCheck(this.nationality) == cleanTextForDuplicateCheck(existing.nationality) &&
            cleanTextForDuplicateCheck(this.education) == cleanTextForDuplicateCheck(existing.education)

    if (sameCoreSpecs && (newSpecsClean == existingSpecsClean || specsSimilarity >= 0.75)) {
        return true
    }

    return false
}

fun MarriageListingEntity.hasDuplicateIn(existingListings: List<MarriageListingEntity>): Boolean {
    return existingListings.any { existing -> this.isDuplicateOf(existing) }
}


