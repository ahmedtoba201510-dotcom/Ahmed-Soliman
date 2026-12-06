package com.example.data

enum class ContractorScope(
    val wireValue: String,
    val labelEn: String,
    val labelAr: String,
    val shortEn: String,
    val shortAr: String
) {
    COLD_ROOMS(
        wireValue = "cold_rooms",
        labelEn = "Cold Rooms Maintenance",
        labelAr = "صيانة غرف التبريد والتجميد",
        shortEn = "Cold Rooms",
        shortAr = "غرف التبريد"
    ),
    GENERAL_MAINTENANCE(
        wireValue = "general_maintenance",
        labelEn = "General Maintenance",
        labelAr = "الصيانة العامة",
        shortEn = "General Maint.",
        shortAr = "صيانة عامة"
    ),
    FIRE_MAINTENANCE(
        wireValue = "fire_maintenance",
        labelEn = "Fire Maintenance",
        labelAr = "صيانة أنظمة الحريق",
        shortEn = "Fire Maint.",
        shortAr = "أنظمة الحريق"
    ),
    SIGNAGE_MAINTENANCE(
        wireValue = "signage_maintenance",
        labelEn = "Signage & Signboards",
        labelAr = "صيانة اللوحات والإعلانات",
        shortEn = "Signage",
        shortAr = "اللوحات"
    );

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
    fun shortLabel(isArabic: Boolean): String = if (isArabic) shortAr else shortEn

    companion object {
        fun fromWire(raw: String?): ContractorScope? =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) }
    }
}

data class MaintenanceContractor(
    val id: String,
    val name: String,
    val nameAr: String,
    val scope: ContractorScope,
    val specialtyEn: String,
    val specialtyAr: String
) {
    fun displayName(isArabic: Boolean): String = if (isArabic) "$name ($nameAr)" else name
    fun specialty(isArabic: Boolean): String = if (isArabic) specialtyAr else specialtyEn
}

object ContractorCatalog {
    val contractors: List<MaintenanceContractor> = listOf(
        // 1. Cold Rooms
        MaintenanceContractor(
            id = "ftc",
            name = "FTC",
            nameAr = "إف تي سي",
            scope = ContractorScope.COLD_ROOMS,
            specialtyEn = "Cold Rooms, Chillers & Refrigeration",
            specialtyAr = "غرف التبريد والتجميد وأنظمة التبريد"
        ),
        MaintenanceContractor(
            id = "epta",
            name = "EPTA",
            nameAr = "إيبتا",
            scope = ContractorScope.COLD_ROOMS,
            specialtyEn = "Cold Rooms, Freezers & Condensing Units",
            specialtyAr = "غرف التجميد والضواغط ووحدات التبريد"
        ),
        // 2. General Maintenance
        MaintenanceContractor(
            id = "qanater",
            name = "Qanater",
            nameAr = "القناطر",
            scope = ContractorScope.GENERAL_MAINTENANCE,
            specialtyEn = "General Maintenance (MEP, HVAC, Electrical & Civil)",
            specialtyAr = "الصيانة العامة (كهروميكانيك وتكييف وأعمال مدنية)"
        ),
        MaintenanceContractor(
            id = "al_nahid",
            name = "Al Nahid",
            nameAr = "الناهد",
            scope = ContractorScope.GENERAL_MAINTENANCE,
            specialtyEn = "General Maintenance (Plumbing, Doors, Civil & MEP)",
            specialtyAr = "الصيانة العامة (سباكة وأبواب وأعمال مدنية وكهرباء)"
        ),
        // 3. Fire Maintenance
        MaintenanceContractor(
            id = "protection_plan",
            name = "Protection Plan",
            nameAr = "خطة الحماية",
            scope = ContractorScope.FIRE_MAINTENANCE,
            specialtyEn = "Fire Alarm Panels, Sprinklers, FM-200 & Extinguishers",
            specialtyAr = "لوحات إنذار الحريق والرشاشات والطفايات"
        ),
        // 4. Signage & Signboards
        MaintenanceContractor(
            id = "semat",
            name = "Semat",
            nameAr = "سمات",
            scope = ContractorScope.SIGNAGE_MAINTENANCE,
            specialtyEn = "Signage, Illuminated Signboards & Storefront Branding",
            specialtyAr = "اللوحات الإعلانية المضيئة وواجهات الفروع واللافتات"
        )
    )

    private val byName: Map<String, MaintenanceContractor> =
        contractors.associateBy { it.name.lowercase() }

    fun findByName(name: String?): MaintenanceContractor? {
        if (name.isNullOrBlank()) return null
        return byName[name.trim().lowercase()]
            ?: contractors.firstOrNull { it.id.equals(name.trim(), ignoreCase = true) }
    }

    fun contractorsForScope(scope: ContractorScope): List<MaintenanceContractor> =
        contractors.filter { it.scope == scope }

    /**
     * Smart-matches the required contractor trade scope based on the chosen
     * Main Category and checked multi-select fault IDs.
     */
    fun recommendedScopeFor(
        mainCategory: MainFaultCategory,
        selectedFaultIds: List<String>
    ): ContractorScope {
        return when (mainCategory) {
            MainFaultCategory.FIRE_PROTECTION -> ContractorScope.FIRE_MAINTENANCE
            MainFaultCategory.SIGNAGE -> ContractorScope.SIGNAGE_MAINTENANCE
            MainFaultCategory.CIVIL_WORK -> ContractorScope.GENERAL_MAINTENANCE
            MainFaultCategory.MEP -> {
                val hasColdRoomFault = selectedFaultIds.any { id ->
                    FaultCatalog.findById(id)?.legacyCategory == MaintenanceCategory.REFRIGERATION
                }
                if (hasColdRoomFault) ContractorScope.COLD_ROOMS
                else ContractorScope.GENERAL_MAINTENANCE
            }
        }
    }
}
