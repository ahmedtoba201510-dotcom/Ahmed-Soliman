package com.example.data

data class StoreBranch(
    val code: String,
    val region: String,
    val regionAr: String,
    val name: String
) {
    fun displayTitle(): String = "$code • $name"

    fun fullLabel(isArabic: Boolean): String {
        val reg = if (isArabic) regionAr else region
        return "$reg — $code ($name)"
    }
}

data class RegionInfo(
    val name: String,
    val nameAr: String,
    val branches: List<StoreBranch>
) {
    fun displayName(isArabic: Boolean): String = if (isArabic) nameAr else name
}

object RegionalBranchCatalog {
    val branches: List<StoreBranch> = listOf(
        // Jeddah (16 branches)
        StoreBranch("Jeddah001", "Jeddah", "جدة", "Rahmanyah"),
        StoreBranch("Jeddah002", "Jeddah", "جدة", "Bryman"),
        StoreBranch("Jeddah003", "Jeddah", "جدة", "Amwaj"),
        StoreBranch("Jeddah004", "Jeddah", "جدة", "Rehab"),
        StoreBranch("Jeddah005", "Jeddah", "جدة", "Mraykh"),
        StoreBranch("Jeddah006", "Jeddah", "جدة", "Jami"),
        StoreBranch("Jeddah007", "Jeddah", "جدة", "Manar"),
        StoreBranch("Jeddah008", "Jeddah", "جدة", "Ruwais"),
        StoreBranch("Jeddah009", "Jeddah", "جدة", "Faisaliyyah"),
        StoreBranch("Jeddah010", "Jeddah", "جدة", "Alajaweed"),
        StoreBranch("Jeddah011", "Jeddah", "جدة", "Hamara"),
        StoreBranch("Jeddah012", "Jeddah", "جدة", "Marwah"),
        StoreBranch("Jeddah013", "Jeddah", "جدة", "Muhammadiyah"),
        StoreBranch("Jeddah014", "Jeddah", "جدة", "Salamah"),
        StoreBranch("Jeddah015", "Jeddah", "جدة", "Sulaymaniyah"),
        StoreBranch("Jeddah016", "Jeddah", "جدة", "Alasalah"),

        // Makkah (5 branches)
        StoreBranch("Makkah001", "Makkah", "مكة المكرمة", "Khadra"),
        StoreBranch("Makkah002", "Makkah", "مكة المكرمة", "Shoqiyah"),
        StoreBranch("Makkah003", "Makkah", "مكة المكرمة", "Muqayti"),
        StoreBranch("Makkah004", "Makkah", "مكة المكرمة", "Naseem"),
        StoreBranch("Makkah005", "Makkah", "مكة المكرمة", "Shuhada"),

        // Medina (5 branches)
        StoreBranch("Medina001", "Medina", "المدينة المنورة", "Aridh"),
        StoreBranch("Medina002", "Medina", "المدينة المنورة", "Sultanah"),
        StoreBranch("Medina003", "Medina", "المدينة المنورة", "Ranuna"),
        StoreBranch("Medina004", "Medina", "المدينة المنورة", "Difa"),
        StoreBranch("Medina005", "Medina", "المدينة المنورة", "Ihn"),

        // Taif (3 branches)
        StoreBranch("Taif001", "Taif", "الطائف", "Qayam"),
        StoreBranch("Taif002", "Taif", "الطائف", "Hawiyah"),
        StoreBranch("Taif003", "Taif", "الطائف", "Shahar-Taif003"),

        // Yanbu (1 branch)
        StoreBranch("Yanbu001", "Yanbu", "ينبع", "Mishrifah"),

        // Jazan (1 branch)
        StoreBranch("Jazan001", "Jazan", "جازان", "JAZ01"),

        // Najran (1 branch)
        StoreBranch("Najran", "Najran", "نجران", "NAJ01"),

        // Abha (2 branches)
        StoreBranch("Abha001", "Abha", "أبها", "ABH01"),
        StoreBranch("Abha002", "Abha", "أبها", "ABH02"),

        // Khamis Mushait (1 branch)
        StoreBranch("KHM01", "Khamis Mushait", "خميس مشيط", "KHM01-Khamis Mushait"),

        // Tabuk (1 branch)
        StoreBranch("TUU01", "Tabuk", "تبوك", "TUU01-Tabuk")
    )

    val regions: List<RegionInfo> = branches
        .groupBy { it.region }
        .map { (regionName, list) ->
            RegionInfo(
                name = regionName,
                nameAr = list.first().regionAr,
                branches = list
            )
        }

    fun branchesForRegion(region: String?): List<StoreBranch> =
        if (region.isNullOrBlank()) branches else branches.filter { it.region.equals(region, ignoreCase = true) }

    fun findBranch(code: String?): StoreBranch? =
        if (code.isNullOrBlank()) null else branches.firstOrNull { it.code.equals(code, ignoreCase = true) }

    fun regionDisplayName(region: String?, isArabic: Boolean): String {
        if (region.isNullOrBlank()) return ""
        val match = regions.firstOrNull { it.name.equals(region, ignoreCase = true) }
        return match?.displayName(isArabic) ?: region
    }
}
