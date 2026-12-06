package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class MaintenanceCategory(val wireValue: String, val codePrefix: String) {
    REFRIGERATION("refrigeration", "COLD"),
    HVAC("hvac", "HVAC"),
    ELECTRICAL("electrical", "ELEC"),
    IT_SYSTEMS("it_systems", "IT"),
    RACKING_DOORS("racking_doors", "RACK"),
    PLUMBING("plumbing", "PLMB"),
    FIRE_SAFETY("fire_safety", "FIRE"),
    GENERAL("general", "GEN");

    companion object {
        fun fromWire(raw: String?): MaintenanceCategory =
            entries.firstOrNull { it.wireValue == raw } ?: GENERAL
    }
}

enum class WorkOrderPriority(val wireValue: String, val sortWeight: Int) {
    EMERGENCY("emergency", 0),
    HIGH("high", 1),
    MEDIUM("medium", 2),
    LOW("low", 3);

    companion object {
        fun fromWire(raw: String?): WorkOrderPriority =
            entries.firstOrNull { it.wireValue == raw } ?: MEDIUM
    }
}

enum class WorkOrderStatus(val wireValue: String) {
    OPEN("open"),
    IN_PROGRESS("in_progress"),
    RESOLVED("resolved"),
    CLOSED("closed");

    companion object {
        fun fromWire(raw: String?): WorkOrderStatus =
            entries.firstOrNull { it.wireValue == raw } ?: OPEN
    }
}

enum class PmFrequency(val wireValue: String, val intervalDays: Long) {
    DAILY("daily", 1L),
    WEEKLY("weekly", 7L),
    MONTHLY("monthly", 30L),
    QUARTERLY("quarterly", 90L);

    companion object {
        fun fromWire(raw: String?): PmFrequency =
            entries.firstOrNull { it.wireValue == raw } ?: MONTHLY
    }
}

enum class AssetCondition(val wireValue: String) {
    OPERATIONAL("operational"),
    NEEDS_SERVICE("needs_service"),
    OUT_OF_ORDER("out_of_order");

    companion object {
        fun fromWire(raw: String?): AssetCondition =
            entries.firstOrNull { it.wireValue == raw } ?: OPERATIONAL
    }
}

enum class PhotoStage(val wireValue: String) {
    BEFORE("before"),
    AFTER("after");

    companion object {
        fun fromWire(raw: String?): PhotoStage =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: BEFORE
    }
}

@Keep
@IgnoreExtraProperties
data class Workspace(
    @DocumentId val id: String = "",
    val name: String = "",
    val location: String? = null,
    val inviteCode: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkOrder(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val ticketNumber: String = "",
    val title: String = "",
    val description: String? = null,
    val category: String = MaintenanceCategory.GENERAL.wireValue,
    val mainCategory: String? = null,
    val selectedFaults: List<String> = emptyList(),
    val priority: String = WorkOrderPriority.MEDIUM.wireValue,
    val status: String = WorkOrderStatus.OPEN.wireValue,
    val region: String? = null,
    val branchCode: String? = null,
    val branchName: String? = null,
    val location: String = "",
    val assetId: String? = null,
    val assetName: String? = null,
    val reporterId: String = "",
    val reporterName: String = "",
    val contractorName: String? = null,
    val contractorScope: String? = null,
    val assigneeName: String? = null,
    val resolutionNotes: String? = null,
    val beforePhotoCount: Int = 0,
    val afterPhotoCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): MaintenanceCategory = MaintenanceCategory.fromWire(category)
    fun mainCategoryEnum(): MainFaultCategory =
        MainFaultCategory.fromWire(mainCategory) ?: MainFaultCategory.fromLegacyCategory(categoryEnum())
    fun priorityEnum(): WorkOrderPriority = WorkOrderPriority.fromWire(priority)
    fun statusEnum(): WorkOrderStatus = WorkOrderStatus.fromWire(status)
    fun contractorScopeEnum(): ContractorScope? =
        ContractorScope.fromWire(contractorScope)
            ?: ContractorCatalog.findByName(contractorName)?.scope

    fun branchDisplayLabel(isArabic: Boolean): String {
        val code = branchCode?.takeIf { it.isNotBlank() }
        val name = branchName?.takeIf { it.isNotBlank() }
        val reg = RegionalBranchCatalog.regionDisplayName(region, isArabic).takeIf { it.isNotBlank() }
        return when {
            code != null && name != null && reg != null -> "$reg • $code ($name)"
            code != null && name != null -> "$code ($name)"
            code != null -> code
            else -> location
        }
    }
}

@Keep
@IgnoreExtraProperties
data class TicketPhoto(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val workOrderId: String = "",
    val memberUids: List<String> = emptyList(),
    val stage: String = PhotoStage.BEFORE.wireValue,
    val imageBase64: String = "",
    val uploadedBy: String = "",
    val uploadedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun stageEnum(): PhotoStage = PhotoStage.fromWire(stage)
}

@Keep
@IgnoreExtraProperties
data class PreventiveSchedule(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val category: String = MaintenanceCategory.GENERAL.wireValue,
    val region: String? = null,
    val branchCode: String? = null,
    val branchName: String? = null,
    val location: String = "",
    val assetId: String? = null,
    val assetName: String? = null,
    val frequency: String = PmFrequency.MONTHLY.wireValue,
    val nextDueEpochMs: Long = 0L,
    val checklistItems: List<String> = emptyList(),
    val checkedIndices: List<Int> = emptyList(),
    @ServerTimestamp val lastCompletedAt: Timestamp? = null,
    val lastCompletedBy: String? = null,
    val lastNotes: String? = null,
    val completionCount: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): MaintenanceCategory = MaintenanceCategory.fromWire(category)
    fun frequencyEnum(): PmFrequency = PmFrequency.fromWire(frequency)
}

@Keep
@IgnoreExtraProperties
data class Asset(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUids: List<String> = emptyList(),
    val assetCode: String = "",
    val name: String = "",
    val category: String = MaintenanceCategory.GENERAL.wireValue,
    val region: String? = null,
    val branchCode: String? = null,
    val branchName: String? = null,
    val location: String = "",
    val manufacturer: String? = null,
    val modelNumber: String? = null,
    val condition: String = AssetCondition.OPERATIONAL.wireValue,
    val notes: String? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): MaintenanceCategory = MaintenanceCategory.fromWire(category)
    fun conditionEnum(): AssetCondition = AssetCondition.fromWire(condition)
}

object PmChecklistTemplates {
    fun stepsFor(category: MaintenanceCategory, isArabic: Boolean): List<String> {
        return when (category) {
            MaintenanceCategory.REFRIGERATION -> if (isArabic) {
                listOf(
                    "تسجيل درجة حرارة غرف التبريد (2-4°م) والتجميد (-18°م)",
                    "فحص جوانات الأبواب والستائر البلاستيكية ومزلاج الأمان الداخلي",
                    "التأكد من خلو المبخرات من تراكم الثلج وسلامة دورة إذابة الصقيع",
                    "تنظيف مكثفات الوحدات الخارجية وفحص تصريف مياه التبريد"
                )
            } else {
                listOf(
                    "Log walk-in chiller (2-4°C) and freezer (-18°C) temperatures",
                    "Inspect door gaskets, strip curtains, and internal safety release",
                    "Check evaporator coils for frost build-up and defrost cycle",
                    "Clean condenser fins and verify condensate drain line flow"
                )
            }
            MaintenanceCategory.HVAC -> if (isArabic) {
                listOf(
                    "تنظيف فلاتر وحدات التكييف بمناطق التخزين الجاف والتجهيز",
                    "اختبار تشغيل ستائر الهواء على أبواب الاستلام والتسليم",
                    "فحص مراوح الشفط والتهوية خلف وحدات التبريد",
                    "التحقق من ثبات حرارة منطقة التخزين الجاف تحت 24°م"
                )
            } else {
                listOf(
                    "Clean air filters on ambient picking and packing zone AC units",
                    "Test dispatch and receiving dock air curtains for full airflow",
                    "Inspect heat-rejection exhaust fans behind refrigeration racks",
                    "Verify dry grocery storage stays below 24°C"
                )
            }
            MaintenanceCategory.ELECTRICAL -> if (isArabic) {
                listOf(
                    "فحص حالة بطاريات الـ UPS المغذية لأجهزة التجهيز والراوتر",
                    "فحص قواطع اللوحة الرئيسية ودرجة حرارة كابلات غرف التبريد",
                    "اختبار المولد الاحتياطي ومفتاح التحويل التلقائي (ATS)",
                    "فحص كشافات LED في ممرات التقاط الطلبات وإضاءة الطوارئ"
                )
            } else {
                listOf(
                    "Verify UPS battery health backing up packing stations and router",
                    "Inspect main panel breakers and cold-room feeder temperatures",
                    "Test standby generator start-up and ATS transfer switch",
                    "Check LED aisle lighting across picking racks and emergency lights"
                )
            }
            MaintenanceCategory.IT_SYSTEMS -> if (isArabic) {
                listOf(
                    "فحص تغطية نقاط الـ Wi-Fi في ممرات التجهيز وغرف التبريد",
                    "اختبار أجهزة مسح الباركود اليدوية وقواعد الشحن",
                    "تنظيف رؤوس طابعات الملصقات والفواتير واختبار جودتها",
                    "التحقق من تسجيل كاميرات المراقبة وحساسات الحرارة الذكية"
                )
            } else {
                listOf(
                    "Verify Wi-Fi AP coverage across picking aisles and cold zones",
                    "Test handheld barcode scanners and charging cradles",
                    "Clean thermal label printer heads and check print alignment",
                    "Confirm CCTV recording health and IoT temperature sensors"
                )
            }
            MaintenanceCategory.RACKING_DOORS -> if (isArabic) {
                listOf(
                    "فحص مسامير التثبيت وتوازن أرفف التخزين والتقاط الطلبات",
                    "اختبار سلاسة أبواب الرولر شتر الكهربائية ومستشعر الأمان",
                    "فحص عربات اليد والـ Pallet Jack وحالة العجلات والفرامل",
                    "فحص أرضية الإيبوكسي ومصدات الحماية برصيف التحميل"
                )
            } else {
                listOf(
                    "Inspect picking rack anchor bolts, beams, and load signage",
                    "Test motorized roller shutter doors and safety photo-eye sensors",
                    "Inspect manual pallet jacks, picking trolleys, and caster wheels",
                    "Check epoxy floor condition and dock corner bumpers"
                )
            }
            MaintenanceCategory.PLUMBING -> if (isArabic) {
                listOf(
                    "تنظيف مصارف تكثيف غرف التبريد ومنع انسدادها",
                    "فحص بالوعات الأرضية والأحواض بمناطق الخضار والفاكهة",
                    "التحقق من عدم وجود تسريب في مواسير المياه والمحابس",
                    "فحص ضغط المياه وسخان المياه في منطقة الموظفين"
                )
            } else {
                listOf(
                    "Flush cold-room condensate drain lines and check traps",
                    "Inspect floor drains and prep sinks in fresh produce zone",
                    "Check water supply lines and shut-off valves for leaks",
                    "Verify water pressure and staff area water heater"
                )
            }
            MaintenanceCategory.FIRE_SAFETY -> if (isArabic) {
                listOf(
                    "فحص لوحة إنذار الحريق والتأكد من خلوها من أي أعطال",
                    "فحص ضغط طفايات الحريق وتاريخ الصلاحية في جميع الممرات",
                    "التأكد من خلو مخارج الطوارئ ولوحات الكهرباء من الكراتين",
                    "اختبار كواشف الدخان وعلامات مخارج الطوارئ المضيئة"
                )
            } else {
                listOf(
                    "Inspect fire alarm panel for trouble or fault alerts",
                    "Check fire extinguisher pressure gauges across all aisles",
                    "Confirm emergency exits and electrical panels are clear of pallets",
                    "Test smoke detectors and illuminated exit signage"
                )
            }
            MaintenanceCategory.GENERAL -> if (isArabic) {
                listOf(
                    "جولة تفقدية شاملة لممرات التجهيز ومحطات التعبئة",
                    "فحص نظافة وسلامة طاولات التغليف والموازين",
                    "فحص أقفال الأبواب الخارجية وبوابات تسليم المناديب",
                    "تسجيل أي أعطال أو نواقص تحتاج أمر عمل فوري"
                )
            } else {
                listOf(
                    "Full walkthrough of picking aisles and packing stations",
                    "Inspect packing tables, scales, and staging racks",
                    "Verify rider handover window locks and exterior access doors",
                    "Log any defects requiring immediate corrective work orders"
                )
            }
        }
    }
}
