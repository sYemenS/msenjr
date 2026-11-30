package com.example

import com.example.data.model.MarriageListingEntity
import com.example.data.model.hasDuplicateIn
import com.example.data.model.isDuplicateOf
import com.example.data.model.matchesArabicCountryFilter
import com.example.data.model.normalizeArabicText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun normalizeArabicText_unifiesHamzasAndTaaMarbuta() {
        // Alif variations
        assertEquals("امارات", normalizeArabicText("إمارات"))
        assertEquals("امارات", normalizeArabicText("أمارات"))
        assertEquals("امارات", normalizeArabicText("آمارات"))
        assertEquals("امارات", normalizeArabicText("الامارات").removePrefix("ال"))

        // Taa Marbuta & Haa
        assertEquals("اماراتيه", normalizeArabicText("إماراتية"))
        assertEquals("اماراتيه", normalizeArabicText("اماراتية"))
        assertEquals("سعوديه", normalizeArabicText("سعودية"))
    }

    @Test
    fun matchesArabicCountryFilter_matchesUAEVariations() {
        // Test UAE matching with "الإمارات"
        val filter1 = "الإمارات"
        assertTrue(
            matchesArabicCountryFilter(
                selectedFilter = filter1,
                countryField = "الامارات",
                cityField = "الفجيرة - الامارات",
                nationalityField = "اماراتية"
            )
        )

        assertTrue(
            matchesArabicCountryFilter(
                selectedFilter = filter1,
                countryField = "الإمارات العربية المتحدة",
                cityField = "دبي",
                nationalityField = "إماراتي"
            )
        )

        // Non-UAE should not match
        assertFalse(
            matchesArabicCountryFilter(
                selectedFilter = filter1,
                countryField = "المملكة العربية السعودية",
                cityField = "الرياض",
                nationalityField = "سعودية"
            )
        )

        // Test Saudi Arabia matching with "السعودية"
        val filter2 = "السعودية"
        assertTrue(
            matchesArabicCountryFilter(
                selectedFilter = filter2,
                countryField = "المملكة العربية السعودية",
                cityField = "الرياض",
                nationalityField = "سعودية"
            )
        )

        // "الكل" matches everything
        assertTrue(
            matchesArabicCountryFilter(
                selectedFilter = "الكل",
                countryField = "المملكة العربية السعودية",
                cityField = "الرياض"
            )
        )
    }

    @Test
    fun isDuplicateOf_detectsExactAndSimilarListingsForSameMatchmaker() {
        val existingListing = MarriageListingEntity(
            id = 10L,
            matchmakerId = 1L,
            title = "عروسة - طبيبة 26 سنة بالرياض",
            gender = "عروسة",
            age = 26,
            country = "السعودية",
            city = "الرياض",
            nationality = "سعودية",
            maritalStatus = "عزباء",
            education = "بكالوريوس طب",
            job = "طبيبة",
            specificationsSought = "شاب سعودي قبيلي ملتزم بالصلاة ويخاف الله ووظيفة مستقرة بالرياض"
        )

        // 1. Exact duplicate with extra whitespace and punctuation
        val duplicateWithSpaces = existingListing.copy(
            id = 0L,
            title = "  عروسة  -  طبيبة 26 سنة بالرياض!! ",
            specificationsSought = "شاب   سعودي قبيلي ملتزم بالصلاة   ويخاف الله ووظيفة مستقرة بالرياض..."
        )
        assertTrue(duplicateWithSpaces.isDuplicateOf(existingListing))
        assertTrue(duplicateWithSpaces.hasDuplicateIn(listOf(existingListing)))

        // 2. Very similar description (>85% similarity) even if title changed
        val similarSpecsListing = existingListing.copy(
            id = 0L,
            title = "عروسة مميزة للزواج",
            specificationsSought = "شاب سعودي قبيلي ملتزم بالصلاه ويخاف الله ووظيفه مستقره في الرياض"
        )
        assertTrue(similarSpecsListing.isDuplicateOf(existingListing))

        // 3. Editing the exact same listing (same ID = 10L) is NOT a duplicate of itself
        val editedSelf = existingListing.copy(
            id = 10L,
            notes = "تحديث الملاحظات"
        )
        assertFalse(editedSelf.isDuplicateOf(existingListing))

        // 4. Completely different listing for the same matchmaker is allowed
        val differentListing = MarriageListingEntity(
            id = 0L,
            matchmakerId = 1L,
            title = "عريس - مهندس برمجيات 31 سنة بجدة",
            gender = "عريس",
            age = 31,
            country = "السعودية",
            city = "جدة",
            nationality = "سعودي",
            maritalStatus = "أعزب",
            education = "ماجستير",
            job = "مهندس برمجيات",
            specificationsSought = "فتاة جامعية على خلق ودين من سكان مدينة جدة أو مكة المكرمة"
        )
        assertFalse(differentListing.isDuplicateOf(existingListing))
    }
}
