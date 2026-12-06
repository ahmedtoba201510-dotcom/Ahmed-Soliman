package com.example.data

enum class MainFaultCategory(
    val wireValue: String,
    val labelEn: String,
    val labelAr: String,
    val shortEn: String,
    val shortAr: String
) {
    MEP(
        wireValue = "mep",
        labelEn = "MEP (Mechanical, Electrical & Plumbing)",
        labelAr = "الأعمال الكهروميكانيكية (MEP)",
        shortEn = "MEP",
        shortAr = "MEP كهروميكانيك"
    ),
    CIVIL_WORK(
        wireValue = "civil_work",
        labelEn = "Civil Work",
        labelAr = "الأعمال المدنية (Civil Work)",
        shortEn = "Civil Work",
        shortAr = "أعمال مدنية"
    ),
    FIRE_PROTECTION(
        wireValue = "fire_protection",
        labelEn = "Fire Protection",
        labelAr = "أنظمة مكافحة الحريق (Fire Protection)",
        shortEn = "Fire Protection",
        shortAr = "أنظمة الحريق"
    ),
    SIGNAGE(
        wireValue = "signage",
        labelEn = "Signage & Signboards",
        labelAr = "اللوحات الإعلانية والإرشادية (Signage)",
        shortEn = "Signage",
        shortAr = "اللوحات"
    );

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
    fun shortLabel(isArabic: Boolean): String = if (isArabic) shortAr else shortEn

    companion object {
        fun fromWire(raw: String?): MainFaultCategory? =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) }

        fun fromLegacyCategory(category: MaintenanceCategory): MainFaultCategory = when (category) {
            MaintenanceCategory.REFRIGERATION,
            MaintenanceCategory.HVAC,
            MaintenanceCategory.ELECTRICAL,
            MaintenanceCategory.PLUMBING,
            MaintenanceCategory.IT_SYSTEMS -> MEP
            MaintenanceCategory.RACKING_DOORS,
            MaintenanceCategory.GENERAL -> CIVIL_WORK
            MaintenanceCategory.FIRE_SAFETY -> FIRE_PROTECTION
        }
    }
}

data class FaultOption(
    val id: String,
    val mainCategory: MainFaultCategory,
    val subGroupEn: String,
    val subGroupAr: String,
    val labelEn: String,
    val labelAr: String,
    val legacyCategory: MaintenanceCategory
) {
    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
    fun subGroup(isArabic: Boolean): String = if (isArabic) subGroupAr else subGroupEn
}

data class FaultSubGroup(
    val titleEn: String,
    val titleAr: String,
    val options: List<FaultOption>
) {
    fun title(isArabic: Boolean): String = if (isArabic) titleAr else titleEn
}

object FaultCatalog {
    val allOptions: List<FaultOption> = listOf(
        // ==================== MEP: Cold Chain & Refrigeration ====================
        FaultOption(
            id = "mep_chiller_high_temp",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "Cold Chain & Refrigeration",
            subGroupAr = "غرف التبريد والتجميد",
            labelEn = "Walk-in Chiller High Temperature",
            labelAr = "ارتفاع حرارة غرفة التبريد (Chiller)",
            legacyCategory = MaintenanceCategory.REFRIGERATION
        ),
        FaultOption(
            id = "mep_freezer_high_temp",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "Cold Chain & Refrigeration",
            subGroupAr = "غرف التبريد والتجميد",
            labelEn = "Walk-in Freezer High Temperature",
            labelAr = "ارتفاع حرارة غرفة التجميد (Freezer)",
            legacyCategory = MaintenanceCategory.REFRIGERATION
        ),
        FaultOption(
            id = "mep_evaporator_ice",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "Cold Chain & Refrigeration",
            subGroupAr = "غرف التبريد والتجميد",
            labelEn = "Evaporator Ice Build-up / Defrost Fault",
            labelAr = "تراكم ثلج بالمبخر / عطل إذابة الصقيع",
            legacyCategory = MaintenanceCategory.REFRIGERATION
        ),
        FaultOption(
            id = "mep_compressor_condenser",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "Cold Chain & Refrigeration",
            subGroupAr = "غرف التبريد والتجميد",
            labelEn = "Compressor / Condenser Unit Failure",
            labelAr = "عطل الضاغط أو الوحدة الخارجية للتبريد",
            legacyCategory = MaintenanceCategory.REFRIGERATION
        ),
        FaultOption(
            id = "mep_refrigerant_leak",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "Cold Chain & Refrigeration",
            subGroupAr = "غرف التبريد والتجميد",
            labelEn = "Refrigerant Gas Leak / Low Pressure",
            labelAr = "تسريب فريون / ضعف ضغط التبريد",
            legacyCategory = MaintenanceCategory.REFRIGERATION
        ),
        FaultOption(
            id = "mep_coldroom_drain_clog",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "Cold Chain & Refrigeration",
            subGroupAr = "غرف التبريد والتجميد",
            labelEn = "Cold Room Condensate Drain Blockage",
            labelAr = "انسداد تصريف مياه تكثيف غرفة التبريد",
            legacyCategory = MaintenanceCategory.REFRIGERATION
        ),

        // ==================== MEP: HVAC & Air Curtains ====================
        FaultOption(
            id = "mep_ac_no_cooling",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "HVAC & Air Curtains",
            subGroupAr = "التكييف والتهوية وستائر الهواء",
            labelEn = "AC Unit Not Cooling / Warm Air",
            labelAr = "التكييف لا يبرد / هواء ساخن",
            legacyCategory = MaintenanceCategory.HVAC
        ),
        FaultOption(
            id = "mep_ac_water_leak",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "HVAC & Air Curtains",
            subGroupAr = "التكييف والتهوية وستائر الهواء",
            labelEn = "AC Indoor Unit Water Dripping",
            labelAr = "تسريب مياه من الوحدة الداخلية للتكييف",
            legacyCategory = MaintenanceCategory.HVAC
        ),
        FaultOption(
            id = "mep_ac_thermostat_pcb",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "HVAC & Air Curtains",
            subGroupAr = "التكييف والتهوية وستائر الهواء",
            labelEn = "AC Thermostat / Control PCB Fault",
            labelAr = "عطل ثرموستات أو لوحة تحكم التكييف",
            legacyCategory = MaintenanceCategory.HVAC
        ),
        FaultOption(
            id = "mep_air_curtain_fault",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "HVAC & Air Curtains",
            subGroupAr = "التكييف والتهوية وستائر الهواء",
            labelEn = "Air Curtain Not Working / Weak Airflow",
            labelAr = "ستارة الهواء لا تعمل أو دفعها ضعيف",
            legacyCategory = MaintenanceCategory.HVAC
        ),
        FaultOption(
            id = "mep_exhaust_fan_fault",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "HVAC & Air Curtains",
            subGroupAr = "التكييف والتهوية وستائر الهواء",
            labelEn = "Exhaust / Ventilation Fan Failure",
            labelAr = "عطل مروحة الشفط أو التهوية",
            legacyCategory = MaintenanceCategory.HVAC
        ),

        // ==================== MEP: Electrical & Power ====================
        FaultOption(
            id = "mep_breaker_tripping",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "Electrical & Power",
            subGroupAr = "الكهرباء واللوحات والطاقة",
            labelEn = "Main DB / Circuit Breaker Tripping",
            labelAr = "فصل متكرر للقاطع أو اللوحة الكهربائية",
            legacyCategory = MaintenanceCategory.ELECTRICAL
        ),
        FaultOption(
            id = "mep_led_lighting_out",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "Electrical & Power",
            subGroupAr = "الكهرباء واللوحات والطاقة",
            labelEn = "Aisle / Cold Room LED Lighting Outage",
            labelAr = "تلف كشافات LED بالممرات أو غرف التبريد",
            legacyCategory = MaintenanceCategory.ELECTRICAL
        ),
        FaultOption(
            id = "mep_socket_pdu_fault",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "Electrical & Power",
            subGroupAr = "الكهرباء واللوحات والطاقة",
            labelEn = "Power Socket / Packing Station PDU Fault",
            labelAr = "عطل مأخذ كهرباء أو مشترك محطة التغليف",
            legacyCategory = MaintenanceCategory.ELECTRICAL
        ),
        FaultOption(
            id = "mep_ups_battery_fault",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "Electrical & Power",
            subGroupAr = "الكهرباء واللوحات والطاقة",
            labelEn = "UPS Battery Alarm / Backup Failure",
            labelAr = "عطل أو إنذار بطارية جهاز الـ UPS",
            legacyCategory = MaintenanceCategory.ELECTRICAL
        ),
        FaultOption(
            id = "mep_generator_ats",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "Electrical & Power",
            subGroupAr = "الكهرباء واللوحات والطاقة",
            labelEn = "Standby Generator / ATS Transfer Fault",
            labelAr = "عطل المولد الاحتياطي أو لوحة ATS",
            legacyCategory = MaintenanceCategory.ELECTRICAL
        ),
        FaultOption(
            id = "mep_wiring_overheat",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "Electrical & Power",
            subGroupAr = "الكهرباء واللوحات والطاقة",
            labelEn = "Exposed Wiring / Burning Smell / Cable Heat",
            labelAr = "سخونة كابلات أو رائحة احتراق / أسلاك مكشوفة",
            legacyCategory = MaintenanceCategory.ELECTRICAL
        ),

        // ==================== MEP: Plumbing & Water ====================
        FaultOption(
            id = "mep_pipe_valve_leak",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "Plumbing & Water",
            subGroupAr = "السباكة والمياه والصرف",
            labelEn = "Water Pipe / Shut-off Valve Leak",
            labelAr = "تسريب مياه من المواسير أو المحابس",
            legacyCategory = MaintenanceCategory.PLUMBING
        ),
        FaultOption(
            id = "mep_floor_drain_clog",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "Plumbing & Water",
            subGroupAr = "السباكة والمياه والصرف",
            labelEn = "Floor Drain / Sewage Blockage",
            labelAr = "انسداد بالوعة الأرضية أو خط الصرف",
            legacyCategory = MaintenanceCategory.PLUMBING
        ),
        FaultOption(
            id = "mep_sink_faucet_fault",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "Plumbing & Water",
            subGroupAr = "السباكة والمياه والصرف",
            labelEn = "Sink / Faucet / Toilet Flush Fault",
            labelAr = "عطل خلاط مياه أو حوض أو سيفون",
            legacyCategory = MaintenanceCategory.PLUMBING
        ),
        FaultOption(
            id = "mep_water_heater_fault",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "Plumbing & Water",
            subGroupAr = "السباكة والمياه والصرف",
            labelEn = "Electric Water Heater Not Working / Leaking",
            labelAr = "عطل أو تسريب سخان المياه الكهربائي",
            legacyCategory = MaintenanceCategory.PLUMBING
        ),
        FaultOption(
            id = "mep_booster_pump_low_pressure",
            mainCategory = MainFaultCategory.MEP,
            subGroupEn = "Plumbing & Water",
            subGroupAr = "السباكة والمياه والصرف",
            labelEn = "Low Water Pressure / Booster Pump Fault",
            labelAr = "ضعف ضغط المياه أو عطل مضخة الرفع",
            legacyCategory = MaintenanceCategory.PLUMBING
        ),

        // ==================== CIVIL WORK: Flooring & Loading Dock ====================
        FaultOption(
            id = "civil_epoxy_crack",
            mainCategory = MainFaultCategory.CIVIL_WORK,
            subGroupEn = "Flooring & Loading Dock",
            subGroupAr = "الأرضيات ورصيف التحميل",
            labelEn = "Epoxy Floor Peeling / Deep Cracks",
            labelAr = "تقشر أو تشقق أرضية الإيبوكسي",
            legacyCategory = MaintenanceCategory.RACKING_DOORS
        ),
        FaultOption(
            id = "civil_tiles_broken",
            mainCategory = MainFaultCategory.CIVIL_WORK,
            subGroupEn = "Flooring & Loading Dock",
            subGroupAr = "الأرضيات ورصيف التحميل",
            labelEn = "Floor Tiles Loose / Cracked / Broken",
            labelAr = "تكسر أو هبوط بلاط الأرضيات",
            legacyCategory = MaintenanceCategory.RACKING_DOORS
        ),
        FaultOption(
            id = "civil_dock_ramp_bumper",
            mainCategory = MainFaultCategory.CIVIL_WORK,
            subGroupEn = "Flooring & Loading Dock",
            subGroupAr = "الأرضيات ورصيف التحميل",
            labelEn = "Loading Dock Ramp / Corner Bumper Damaged",
            labelAr = "تلف منحدر رصيف التحميل أو مصدات الحماية",
            legacyCategory = MaintenanceCategory.RACKING_DOORS
        ),
        FaultOption(
            id = "civil_drain_grating",
            mainCategory = MainFaultCategory.CIVIL_WORK,
            subGroupEn = "Flooring & Loading Dock",
            subGroupAr = "الأرضيات ورصيف التحميل",
            labelEn = "Floor Drain Cover / Grating Broken",
            labelAr = "كسر غطاء أو شبكة صرف الأرضية",
            legacyCategory = MaintenanceCategory.RACKING_DOORS
        ),

        // ==================== CIVIL WORK: Doors, Shutters & Racking ====================
        FaultOption(
            id = "civil_roller_shutter",
            mainCategory = MainFaultCategory.CIVIL_WORK,
            subGroupEn = "Doors, Shutters & Racking",
            subGroupAr = "الأبواب والرولر شتر والأرفف",
            labelEn = "Motorized Roller Shutter Stuck / Motor Fault",
            labelAr = "تعطل باب الرولر شتر أو الموتور",
            legacyCategory = MaintenanceCategory.RACKING_DOORS
        ),
        FaultOption(
            id = "civil_coldroom_door_gasket",
            mainCategory = MainFaultCategory.CIVIL_WORK,
            subGroupEn = "Doors, Shutters & Racking",
            subGroupAr = "الأبواب والرولر شتر والأرفف",
            labelEn = "Cold Room Door Hinges / Gasket / Safety Lock",
            labelAr = "تلف مفصلات أو جوان أو قفل باب غرفة التبريد",
            legacyCategory = MaintenanceCategory.RACKING_DOORS
        ),
        FaultOption(
            id = "civil_strip_curtain",
            mainCategory = MainFaultCategory.CIVIL_WORK,
            subGroupEn = "Doors, Shutters & Racking",
            subGroupAr = "الأبواب والرولر شتر والأرفف",
            labelEn = "PVC Strip Curtain Torn / Missing Strips",
            labelAr = "تمزق أو نقص الستائر البلاستيكية (PVC)",
            legacyCategory = MaintenanceCategory.RACKING_DOORS
        ),
        FaultOption(
            id = "civil_door_lock_closer",
            mainCategory = MainFaultCategory.CIVIL_WORK,
            subGroupEn = "Doors, Shutters & Racking",
            subGroupAr = "الأبواب والرولر شتر والأرفف",
            labelEn = "Exterior / Rider Window Door Lock or Closer",
            labelAr = "تلف كالون أو دفاش باب الفرع أو شباك المناديب",
            legacyCategory = MaintenanceCategory.RACKING_DOORS
        ),
        FaultOption(
            id = "civil_racking_damage",
            mainCategory = MainFaultCategory.CIVIL_WORK,
            subGroupEn = "Doors, Shutters & Racking",
            subGroupAr = "الأبواب والرولر شتر والأرفف",
            labelEn = "Storage Rack Bent / Loose Floor Anchors",
            labelAr = "اعوجاج أرفف التخزين أو ارتخاء مسامير التثبيت",
            legacyCategory = MaintenanceCategory.RACKING_DOORS
        ),

        // ==================== CIVIL WORK: Walls, Ceilings & Waterproofing ====================
        FaultOption(
            id = "civil_ceiling_gypsum",
            mainCategory = MainFaultCategory.CIVIL_WORK,
            subGroupEn = "Walls, Ceilings & Waterproofing",
            subGroupAr = "الجدران والأسقف والعزل",
            labelEn = "Ceiling Tiles / Gypsum Board Damaged",
            labelAr = "تلف أو سقوط بلاطات السقف المستعار / الجبس",
            legacyCategory = MaintenanceCategory.GENERAL
        ),
        FaultOption(
            id = "civil_wall_paint_damp",
            mainCategory = MainFaultCategory.CIVIL_WORK,
            subGroupEn = "Walls, Ceilings & Waterproofing",
            subGroupAr = "الجدران والأسقف والعزل",
            labelEn = "Wall Paint Peeling / Moisture & Dampness",
            labelAr = "تقشر الدهانات أو آثار رطوبة بالجدران",
            legacyCategory = MaintenanceCategory.GENERAL
        ),
        FaultOption(
            id = "civil_roof_water_seepage",
            mainCategory = MainFaultCategory.CIVIL_WORK,
            subGroupEn = "Walls, Ceilings & Waterproofing",
            subGroupAr = "الجدران والأسقف والعزل",
            labelEn = "Roof / Wall Rainwater Seepage & Insulation",
            labelAr = "تسرب مياه من السقف أو خلل بالعزل المائي",
            legacyCategory = MaintenanceCategory.GENERAL
        ),
        FaultOption(
            id = "civil_wall_impact",
            mainCategory = MainFaultCategory.CIVIL_WORK,
            subGroupEn = "Walls, Ceilings & Waterproofing",
            subGroupAr = "الجدران والأسقف والعزل",
            labelEn = "Wall / Drywall Partition Impact Damage",
            labelAr = "كسر أو صدمة في الجدران أو القواطع",
            legacyCategory = MaintenanceCategory.GENERAL
        ),
        FaultOption(
            id = "civil_sealant_pest_gap",
            mainCategory = MainFaultCategory.CIVIL_WORK,
            subGroupEn = "Walls, Ceilings & Waterproofing",
            subGroupAr = "الجدران والأسقف والعزل",
            labelEn = "Silicone Sealant / Door Sweep / Pest-Proofing Gap",
            labelAr = "فراغات تحت الأبواب أو حاجة لسليكون وعزل حشرات",
            legacyCategory = MaintenanceCategory.GENERAL
        ),

        // ==================== FIRE PROTECTION: Alarm & Detection ====================
        FaultOption(
            id = "fire_facp_trouble",
            mainCategory = MainFaultCategory.FIRE_PROTECTION,
            subGroupEn = "Fire Alarm & Detection",
            subGroupAr = "لوحة الإنذار وكواشف الحريق",
            labelEn = "FACP Fire Panel Trouble / Fault Signal",
            labelAr = "إشارة عطل بلوحة إنذار الحريق (FACP)",
            legacyCategory = MaintenanceCategory.FIRE_SAFETY
        ),
        FaultOption(
            id = "fire_smoke_detector",
            mainCategory = MainFaultCategory.FIRE_PROTECTION,
            subGroupEn = "Fire Alarm & Detection",
            subGroupAr = "لوحة الإنذار وكواشف الحريق",
            labelEn = "Smoke / Heat Detector Fault or False Alarm",
            labelAr = "عطل كاشف دخان/حرارة أو إنذار كاذب",
            legacyCategory = MaintenanceCategory.FIRE_SAFETY
        ),
        FaultOption(
            id = "fire_mcp_damaged",
            mainCategory = MainFaultCategory.FIRE_PROTECTION,
            subGroupEn = "Fire Alarm & Detection",
            subGroupAr = "لوحة الإنذار وكواشف الحريق",
            labelEn = "Manual Call Point (Break Glass) Damaged",
            labelAr = "كسر أو عطل كاسر زجاج الإنذار اليدوي",
            legacyCategory = MaintenanceCategory.FIRE_SAFETY
        ),
        FaultOption(
            id = "fire_horn_strobe",
            mainCategory = MainFaultCategory.FIRE_PROTECTION,
            subGroupEn = "Fire Alarm & Detection",
            subGroupAr = "لوحة الإنذار وكواشف الحريق",
            labelEn = "Alarm Bell / Horn / Strobe Flasher Fault",
            labelAr = "عطل جرس أو سرينة أو فلاش إنذار الحريق",
            legacyCategory = MaintenanceCategory.FIRE_SAFETY
        ),

        // ==================== FIRE PROTECTION: Sprinklers & Suppression ====================
        FaultOption(
            id = "fire_sprinkler_leak",
            mainCategory = MainFaultCategory.FIRE_PROTECTION,
            subGroupEn = "Sprinklers & Suppression",
            subGroupAr = "الرشاشات ومضخات الإطفاء",
            labelEn = "Fire Sprinkler Head Leak / Damaged Deflector",
            labelAr = "تسريب أو تلف رأس رشاش الحريق",
            legacyCategory = MaintenanceCategory.FIRE_SAFETY
        ),
        FaultOption(
            id = "fire_hose_reel",
            mainCategory = MainFaultCategory.FIRE_PROTECTION,
            subGroupEn = "Sprinklers & Suppression",
            subGroupAr = "الرشاشات ومضخات الإطفاء",
            labelEn = "Fire Hose Reel Cabinet Leak / Missing Nozzle",
            labelAr = "تسريب بكرة خراطيم الحريق أو نقص القاذف",
            legacyCategory = MaintenanceCategory.FIRE_SAFETY
        ),
        FaultOption(
            id = "fire_fm200_pressure",
            mainCategory = MainFaultCategory.FIRE_PROTECTION,
            subGroupEn = "Sprinklers & Suppression",
            subGroupAr = "الرشاشات ومضخات الإطفاء",
            labelEn = "FM-200 / Clean Agent Cylinder Low Pressure",
            labelAr = "انخفاض ضغط أسطوانة الإطفاء الغازي FM-200",
            legacyCategory = MaintenanceCategory.FIRE_SAFETY
        ),
        FaultOption(
            id = "fire_pump_fault",
            mainCategory = MainFaultCategory.FIRE_PROTECTION,
            subGroupEn = "Sprinklers & Suppression",
            subGroupAr = "الرشاشات ومضخات الإطفاء",
            labelEn = "Fire Pump Pressure Drop / Controller Fault",
            labelAr = "انخفاض ضغط مضخة الحريق أو عطل لوحتها",
            legacyCategory = MaintenanceCategory.FIRE_SAFETY
        ),

        // ==================== FIRE PROTECTION: Extinguishers & Emergency Safety ====================
        FaultOption(
            id = "fire_extinguisher_refill",
            mainCategory = MainFaultCategory.FIRE_PROTECTION,
            subGroupEn = "Extinguishers & Emergency Safety",
            subGroupAr = "طفايات الحريق ومخارج الطوارئ",
            labelEn = "Fire Extinguisher Low Pressure / Expired / Missing",
            labelAr = "انخفاض ضغط أو انتهاء صلاحية طفاية الحريق",
            legacyCategory = MaintenanceCategory.FIRE_SAFETY
        ),
        FaultOption(
            id = "fire_exit_light_out",
            mainCategory = MainFaultCategory.FIRE_PROTECTION,
            subGroupEn = "Extinguishers & Emergency Safety",
            subGroupAr = "طفايات الحريق ومخارج الطوارئ",
            labelEn = "Emergency Exit Light / Illuminated Sign Fault",
            labelAr = "تلف كشاف الطوارئ أو لوحة مخرج الطوارئ المضيئة",
            legacyCategory = MaintenanceCategory.FIRE_SAFETY
        ),
        FaultOption(
            id = "fire_panic_bar_door",
            mainCategory = MainFaultCategory.FIRE_PROTECTION,
            subGroupEn = "Extinguishers & Emergency Safety",
            subGroupAr = "طفايات الحريق ومخارج الطوارئ",
            labelEn = "Emergency Exit Door / Panic Bar Faulty",
            labelAr = "عطل باب مخرج الطوارئ أو ذراع الدفع (Panic Bar)",
            legacyCategory = MaintenanceCategory.FIRE_SAFETY
        ),

        // ==================== SIGNAGE & SIGNBOARDS: Exterior Illuminated Signs ====================
        FaultOption(
            id = "sign_fascia_light_out",
            mainCategory = MainFaultCategory.SIGNAGE,
            subGroupEn = "Exterior Fascia & Illuminated Signboards",
            subGroupAr = "اللوحات الخارجية والمضيئة للواجهة",
            labelEn = "Main Storefront Fascia Sign Light Out / Dim",
            labelAr = "توقف أو ضعف إضاءة اللوحة الرئيسية للواجهة",
            legacyCategory = MaintenanceCategory.GENERAL
        ),
        FaultOption(
            id = "sign_led_channel_letters",
            mainCategory = MainFaultCategory.SIGNAGE,
            subGroupEn = "Exterior Fascia & Illuminated Signboards",
            subGroupAr = "اللوحات الخارجية والمضيئة للواجهة",
            labelEn = "3D LED Channel Letters / Logo Illumination Fault",
            labelAr = "عطل إضاءة الحروف البارزة LED أو الشعار",
            legacyCategory = MaintenanceCategory.GENERAL
        ),
        FaultOption(
            id = "sign_acrylic_cracked",
            mainCategory = MainFaultCategory.SIGNAGE,
            subGroupEn = "Exterior Fascia & Illuminated Signboards",
            subGroupAr = "اللوحات الخارجية والمضيئة للواجهة",
            labelEn = "Acrylic Face / Flex Signboard Cracked or Faded",
            labelAr = "كسر أو بهتان وجه الأكريليك أو الفلكس للوحة",
            legacyCategory = MaintenanceCategory.GENERAL
        ),
        FaultOption(
            id = "sign_power_supply_timer",
            mainCategory = MainFaultCategory.SIGNAGE,
            subGroupEn = "Exterior Fascia & Illuminated Signboards",
            subGroupAr = "اللوحات الخارجية والمضيئة للواجهة",
            labelEn = "Signboard Transformer / Photocell Timer Failure",
            labelAr = "عطل محول الكهرباء أو مؤقت إضاءة اللوحة",
            legacyCategory = MaintenanceCategory.GENERAL
        ),
        FaultOption(
            id = "sign_frame_bracket_loose",
            mainCategory = MainFaultCategory.SIGNAGE,
            subGroupEn = "Exterior Fascia & Illuminated Signboards",
            subGroupAr = "اللوحات الخارجية والمضيئة للواجهة",
            labelEn = "Signboard Steel Frame / Mounting Bracket Loose",
            labelAr = "ارتخاء هيكل اللوحة أو قواعد التثبيت الخارجية",
            legacyCategory = MaintenanceCategory.GENERAL
        ),

        // ==================== SIGNAGE & SIGNBOARDS: Branding & Directional ====================
        FaultOption(
            id = "sign_vinyl_sticker_peeling",
            mainCategory = MainFaultCategory.SIGNAGE,
            subGroupEn = "Storefront Branding & Directional Signs",
            subGroupAr = "ملصقات الواجهة واللافتات الإرشادية",
            labelEn = "Glass Vinyl Sticker / Storefront Branding Peeling",
            labelAr = "تقشر أو تلف ملصقات الفينيل والهوية البصرية للزجاج",
            legacyCategory = MaintenanceCategory.GENERAL
        ),
        FaultOption(
            id = "sign_aisle_zone_board",
            mainCategory = MainFaultCategory.SIGNAGE,
            subGroupEn = "Storefront Branding & Directional Signs",
            subGroupAr = "ملصقات الواجهة واللافتات الإرشادية",
            labelEn = "Rider Pickup / Loading Bay Directional Sign Damaged",
            labelAr = "تلف لوحات توجيه المناديب أو رصيف التحميل",
            legacyCategory = MaintenanceCategory.GENERAL
        ),
        FaultOption(
            id = "sign_safety_warning_plate",
            mainCategory = MainFaultCategory.SIGNAGE,
            subGroupEn = "Storefront Branding & Directional Signs",
            subGroupAr = "ملصقات الواجهة واللافتات الإرشادية",
            labelEn = "Safety / Compliance / Branch ID Plate Missing",
            labelAr = "نقص أو تلف لوحة السلامة أو رقم تعريف الفرع",
            legacyCategory = MaintenanceCategory.GENERAL
        )
    )

    private val byId: Map<String, FaultOption> = allOptions.associateBy { it.id }

    fun optionsFor(mainCategory: MainFaultCategory): List<FaultOption> =
        allOptions.filter { it.mainCategory == mainCategory }

    fun subGroupsFor(mainCategory: MainFaultCategory): List<FaultSubGroup> =
        optionsFor(mainCategory)
            .groupBy { it.subGroupEn to it.subGroupAr }
            .map { (titles, list) ->
                FaultSubGroup(
                    titleEn = titles.first,
                    titleAr = titles.second,
                    options = list
                )
            }

    fun findById(id: String): FaultOption? = byId[id]

    fun resolveLabel(idOrText: String, isArabic: Boolean): String =
        byId[idOrText]?.label(isArabic) ?: idOrText

    fun resolveLabels(idsOrTexts: List<String>, isArabic: Boolean): List<String> =
        idsOrTexts.map { resolveLabel(it, isArabic) }

    fun deriveLegacyCategory(mainCategory: MainFaultCategory, selectedIds: List<String>): MaintenanceCategory {
        val firstMatch = selectedIds.firstNotNullOfOrNull { byId[it]?.legacyCategory }
        if (firstMatch != null) return firstMatch
        return when (mainCategory) {
            MainFaultCategory.MEP -> MaintenanceCategory.REFRIGERATION
            MainFaultCategory.CIVIL_WORK -> MaintenanceCategory.RACKING_DOORS
            MainFaultCategory.FIRE_PROTECTION -> MaintenanceCategory.FIRE_SAFETY
            MainFaultCategory.SIGNAGE -> MaintenanceCategory.GENERAL
        }
    }

    fun buildSummaryTitle(selectedIds: List<String>, isArabic: Boolean): String {
        val labels = resolveLabels(selectedIds, isArabic)
        if (labels.isEmpty()) return ""
        val first = labels.first()
        return if (labels.size == 1) {
            first.take(120)
        } else {
            val extraCount = labels.size - 1
            val suffix = if (isArabic) " (+$extraCount أعطال أخرى)" else " (+$extraCount more)"
            (first.take((120 - suffix.length).coerceAtLeast(20)) + suffix).take(120)
        }
    }
}
