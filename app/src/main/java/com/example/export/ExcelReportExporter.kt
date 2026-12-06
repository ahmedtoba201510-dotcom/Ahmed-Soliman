package com.example.export

import android.content.Context
import com.example.data.ContractorCatalog
import com.example.data.FaultCatalog
import com.example.data.MainFaultCategory
import com.example.data.PhotoStage
import com.example.data.RegionalBranchCatalog
import com.example.data.TicketPhoto
import com.example.data.WorkOrder
import com.example.data.WorkOrderStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure-Kotlin ECMA-376 OpenXML (.xlsx) workbook generator with 3 sheets:
 * 1) Dashboard (KPIs, 3-Pillar Category Breakdown, Regional Summary with live Excel formulas & visual bars)
 * 2) Work Orders (Full tabular dataset with AutoFilter)
 * 3) Branches Directory (All 36 dark store branches with live COUNTIF/COUNTIFS formulas)
 */
object ExcelReportExporter {

    private const val STYLE_DEFAULT = 0
    private const val STYLE_TITLE = 1
    private const val STYLE_SUBTITLE = 2
    private const val STYLE_SECTION = 3
    private const val STYLE_TABLE_HEADER = 4
    private const val STYLE_DATA_BORDER = 5
    private const val STYLE_NUM_BORDER = 6
    private const val STYLE_PCT_BORDER = 7
    private const val STYLE_KPI_LABEL = 8
    private const val STYLE_KPI_VALUE = 9
    private const val STYLE_BAR_TEAL = 10

    suspend fun generateExcelWorkbook(
        context: Context,
        workspaceName: String,
        scopeLabel: String,
        workOrders: List<WorkOrder>,
        photosByOrderId: Map<String, List<TicketPhoto>>,
        isArabic: Boolean
    ): File = withContext(Dispatchers.IO) {
        val fileStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val exportedAt = dateFmt.format(Date())

        val lastDataRow = (workOrders.size + 1).coerceAtLeast(2)

        val dashboardSheetXml = buildDashboardSheetXml(
            workspaceName = workspaceName,
            scopeLabel = scopeLabel,
            exportedAt = exportedAt,
            lastDataRow = lastDataRow,
            isArabic = isArabic
        )
        val workOrdersSheetXml = buildWorkOrdersSheetXml(
            workOrders = workOrders,
            photosByOrderId = photosByOrderId,
            dateFmt = dateFmt,
            isArabic = isArabic
        )
        val branchesSheetXml = buildBranchesSheetXml(
            lastDataRow = lastDataRow,
            isArabic = isArabic
        )

        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(outDir, "Soliman_Maintenance_Dashboard_$fileStamp.xlsx")

        ZipOutputStream(FileOutputStream(outFile)).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", CONTENT_TYPES_XML)
            writeZipEntry(zip, "_rels/.rels", ROOT_RELS_XML)
            writeZipEntry(zip, "xl/workbook.xml", WORKBOOK_XML)
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS_XML)
            writeZipEntry(zip, "xl/styles.xml", STYLES_XML)
            writeZipEntry(zip, "xl/worksheets/sheet1.xml", dashboardSheetXml)
            writeZipEntry(zip, "xl/worksheets/sheet2.xml", workOrdersSheetXml)
            writeZipEntry(zip, "xl/worksheets/sheet3.xml", branchesSheetXml)
        }

        outFile
    }

    private fun buildDashboardSheetXml(
        workspaceName: String,
        scopeLabel: String,
        exportedAt: String,
        lastDataRow: Int,
        isArabic: Boolean
    ): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<sheetViews><sheetView tabSelected="1" workbookViewId="0"${if (isArabic) """ rightToLeft="1"""" else ""}/></sheetViews>""")
        sb.append("""<cols>""")
        sb.append("""<col min="1" max="1" width="32" customWidth="1"/>""")
        sb.append("""<col min="2" max="2" width="16" customWidth="1"/>""")
        sb.append("""<col min="3" max="3" width="16" customWidth="1"/>""")
        sb.append("""<col min="4" max="4" width="16" customWidth="1"/>""")
        sb.append("""<col min="5" max="5" width="16" customWidth="1"/>""")
        sb.append("""<col min="6" max="6" width="26" customWidth="1"/>""")
        sb.append("""</cols>""")
        sb.append("<sheetData>")

        // Row 1-2: Title & Metadata
        val titleText = if (isArabic) "لوحة تحكم صيانة فروع الدارك ستور — سليمان لمتابعة الصيانة" else "Soliman Maintenance Tracking — Regional Dark Store Dashboard"
        sb.append("""<row r="1" ht="28" customHeight="1">${strCell("A1", titleText, STYLE_TITLE)}</row>""")
        sb.append("""<row r="2" ht="20" customHeight="1">${strCell("A2", "$workspaceName  |  $scopeLabel  |  $exportedAt", STYLE_SUBTITLE)}</row>""")

        // Row 4: KPI Section Header
        sb.append("""<row r="4" ht="22" customHeight="1">${strCell("A4", if (isArabic) "ملخص مؤشرات الأداء الرئيسية (KPIs)" else "Executive KPI Summary", STYLE_SECTION)}</row>""")

        // Row 5: KPI Headers
        sb.append("""<row r="5" ht="22" customHeight="1">""")
        sb.append(strCell("A5", if (isArabic) "إجمالي التذاكر" else "Total Tickets", STYLE_KPI_LABEL))
        sb.append(strCell("B5", if (isArabic) "مفتوحة" else "Open", STYLE_KPI_LABEL))
        sb.append(strCell("C5", if (isArabic) "قيد التنفيذ" else "In Progress", STYLE_KPI_LABEL))
        sb.append(strCell("D5", if (isArabic) "تم الإصلاح" else "Resolved", STYLE_KPI_LABEL))
        sb.append(strCell("E5", if (isArabic) "مغلقة" else "Closed", STYLE_KPI_LABEL))
        sb.append(strCell("F5", if (isArabic) "نسبة الإنجاز" else "Closure Rate", STYLE_KPI_LABEL))
        sb.append("</row>")

        // Row 6: Live KPI Formulas referencing 'Work Orders'
        sb.append("""<row r="6" ht="26" customHeight="1">""")
        sb.append(formulaCell("A6", "COUNTA('Work Orders'!A2:A$lastDataRow)", STYLE_KPI_VALUE))
        sb.append(formulaCell("B6", """COUNTIF('Work Orders'!J2:J$lastDataRow,"Open")""", STYLE_KPI_VALUE))
        sb.append(formulaCell("C6", """COUNTIF('Work Orders'!J2:J$lastDataRow,"In Progress")""", STYLE_KPI_VALUE))
        sb.append(formulaCell("D6", """COUNTIF('Work Orders'!J2:J$lastDataRow,"Resolved")""", STYLE_KPI_VALUE))
        sb.append(formulaCell("E6", """COUNTIF('Work Orders'!J2:J$lastDataRow,"Closed")""", STYLE_KPI_VALUE))
        sb.append(formulaCell("F6", "IF(A6=0,0,(D6+E6)/A6)", STYLE_PCT_BORDER))
        sb.append("</row>")

        // Row 8: 4-Category Main Breakdown (MEP / Civil Work / Fire Protection / Signage)
        sb.append("""<row r="8" ht="22" customHeight="1">${strCell("A8", if (isArabic) "توزيع الأعطال حسب الفئة الرئيسية (MEP / Civil / Fire / Signage)" else "Breakdown by Main Category (MEP / Civil Work / Fire Protection / Signage)", STYLE_SECTION)}</row>""")
        sb.append("""<row r="9" ht="22" customHeight="1">""")
        sb.append(strCell("A9", if (isArabic) "الفئة الرئيسية" else "Main Category", STYLE_TABLE_HEADER))
        sb.append(strCell("B9", if (isArabic) "الإجمالي" else "Total", STYLE_TABLE_HEADER))
        sb.append(strCell("C9", if (isArabic) "نشط" else "Active", STYLE_TABLE_HEADER))
        sb.append(strCell("D9", if (isArabic) "منجز" else "Done", STYLE_TABLE_HEADER))
        sb.append(strCell("E9", if (isArabic) "النسبة" else "Share %", STYLE_TABLE_HEADER))
        sb.append(strCell("F9", if (isArabic) "المؤشر البصري" else "Visual Bar", STYLE_TABLE_HEADER))
        sb.append("</row>")

        val pillars = listOf(
            MainFaultCategory.MEP to "MEP",
            MainFaultCategory.CIVIL_WORK to "Civil Work",
            MainFaultCategory.FIRE_PROTECTION to "Fire Protection",
            MainFaultCategory.SIGNAGE to "Signage"
        )
        pillars.forEachIndexed { idx, (_, wireLabel) ->
            val r = 10 + idx
            sb.append("""<row r="$r" ht="20" customHeight="1">""")
            sb.append(strCell("A$r", wireLabel, STYLE_DATA_BORDER))
            sb.append(formulaCell("B$r", """COUNTIF('Work Orders'!G2:G$lastDataRow,A$r)""", STYLE_NUM_BORDER))
            sb.append(formulaCell("C$r", """COUNTIFS('Work Orders'!G2:G$lastDataRow,A$r,'Work Orders'!J2:J$lastDataRow,"Open")+COUNTIFS('Work Orders'!G2:G$lastDataRow,A$r,'Work Orders'!J2:J$lastDataRow,"In Progress")""", STYLE_NUM_BORDER))
            sb.append(formulaCell("D$r", "B$r-C$r", STYLE_NUM_BORDER))
            sb.append(formulaCell("E$r", """IF($""" + """A$""" + """6=0,0,B$r/$""" + """A$""" + """6)""", STYLE_PCT_BORDER))
            sb.append(formulaCell("F$r", """REPT("█",ROUND(E$r*18,0))""", STYLE_BAR_TEAL))
            sb.append("</row>")
        }

        // Row 15: Contractor Performance Breakdown (All 6 Contractors — references Col M = Contractor)
        sb.append("""<row r="15" ht="22" customHeight="1">${strCell("A15", if (isArabic) "أداء وتوزيع الأعمال حسب المقاول (6 مقاولين)" else "Contractor Performance (FTC / EPTA / Qanater / Al Nahid / Protection Plan / Semat)", STYLE_SECTION)}</row>""")
        sb.append("""<row r="16" ht="22" customHeight="1">""")
        sb.append(strCell("A16", if (isArabic) "المقاول" else "Contractor", STYLE_TABLE_HEADER))
        sb.append(strCell("B16", if (isArabic) "التخصص" else "Trade Scope", STYLE_TABLE_HEADER))
        sb.append(strCell("C16", if (isArabic) "إجمالي التذاكر" else "Total Tickets", STYLE_TABLE_HEADER))
        sb.append(strCell("D16", if (isArabic) "نشط" else "Active", STYLE_TABLE_HEADER))
        sb.append(strCell("E16", if (isArabic) "نسبة الإنجاز" else "Closure %", STYLE_TABLE_HEADER))
        sb.append(strCell("F16", if (isArabic) "توزيع الحمل" else "Load Bar", STYLE_TABLE_HEADER))
        sb.append("</row>")

        ContractorCatalog.contractors.forEachIndexed { idx, contractor ->
            val r = 17 + idx
            sb.append("""<row r="$r" ht="19" customHeight="1">""")
            sb.append(strCell("A$r", contractor.name, STYLE_DATA_BORDER))
            sb.append(strCell("B$r", contractor.scope.shortLabel(isArabic), STYLE_DATA_BORDER))
            sb.append(formulaCell("C$r", """COUNTIF('Work Orders'!M2:M$lastDataRow,A$r)""", STYLE_NUM_BORDER))
            sb.append(formulaCell("D$r", """COUNTIFS('Work Orders'!M2:M$lastDataRow,A$r,'Work Orders'!J2:J$lastDataRow,"Open")+COUNTIFS('Work Orders'!M2:M$lastDataRow,A$r,'Work Orders'!J2:J$lastDataRow,"In Progress")""", STYLE_NUM_BORDER))
            sb.append(formulaCell("E$r", "IF(C$r=0,1,(C$r-D$r)/C$r)", STYLE_PCT_BORDER))
            sb.append(formulaCell("F$r", """IF($""" + """A$""" + """6=0,"",REPT("█",ROUND((C$r/$""" + """A$""" + """6)*18,0)))""", STYLE_BAR_TEAL))
            sb.append("</row>")
        }

        // Row 24: Regional Breakdown (All 10 Regions)
        sb.append("""<row r="24" ht="22" customHeight="1">${strCell("A24", if (isArabic) "ملخص الصيانة حسب المنطقة (10 مناطق — 36 فرعاً)" else "Maintenance Load by Region (10 Cities — 36 Branches)", STYLE_SECTION)}</row>""")
        sb.append("""<row r="25" ht="22" customHeight="1">""")
        sb.append(strCell("A25", if (isArabic) "المنطقة / المدينة" else "Region / City", STYLE_TABLE_HEADER))
        sb.append(strCell("B25", if (isArabic) "عدد الفروع" else "Branches", STYLE_TABLE_HEADER))
        sb.append(strCell("C25", if (isArabic) "إجمالي التذاكر" else "Total Tickets", STYLE_TABLE_HEADER))
        sb.append(strCell("D25", if (isArabic) "مفتوحة / جارية" else "Active", STYLE_TABLE_HEADER))
        sb.append(strCell("E25", if (isArabic) "نسبة الإنجاز" else "Closure %", STYLE_TABLE_HEADER))
        sb.append(strCell("F25", if (isArabic) "توزيع الحمل" else "Load Bar", STYLE_TABLE_HEADER))
        sb.append("</row>")

        RegionalBranchCatalog.regions.forEachIndexed { idx, regionInfo ->
            val r = 26 + idx
            sb.append("""<row r="$r" ht="19" customHeight="1">""")
            sb.append(strCell("A$r", regionInfo.name, STYLE_DATA_BORDER))
            sb.append(numCell("B$r", regionInfo.branches.size, STYLE_NUM_BORDER))
            sb.append(formulaCell("C$r", """COUNTIF('Work Orders'!C2:C$lastDataRow,A$r)""", STYLE_NUM_BORDER))
            sb.append(formulaCell("D$r", """COUNTIFS('Work Orders'!C2:C$lastDataRow,A$r,'Work Orders'!J2:J$lastDataRow,"Open")+COUNTIFS('Work Orders'!C2:C$lastDataRow,A$r,'Work Orders'!J2:J$lastDataRow,"In Progress")""", STYLE_NUM_BORDER))
            sb.append(formulaCell("E$r", "IF(C$r=0,1,(C$r-D$r)/C$r)", STYLE_PCT_BORDER))
            sb.append(formulaCell("F$r", """IF($""" + """A$""" + """6=0,"",REPT("█",ROUND((C$r/$""" + """A$""" + """6)*18,0)))""", STYLE_BAR_TEAL))
            sb.append("</row>")
        }

        sb.append("</sheetData>")
        sb.append("""<mergeCells count="6">""")
        sb.append("""<mergeCell ref="A1:F1"/>""")
        sb.append("""<mergeCell ref="A2:F2"/>""")
        sb.append("""<mergeCell ref="A4:F4"/>""")
        sb.append("""<mergeCell ref="A8:F8"/>""")
        sb.append("""<mergeCell ref="A15:F15"/>""")
        sb.append("""<mergeCell ref="A24:F24"/>""")
        sb.append("""</mergeCells>""")
        sb.append("</worksheet>")
        return sb.toString()
    }

    private fun buildWorkOrdersSheetXml(
        workOrders: List<WorkOrder>,
        photosByOrderId: Map<String, List<TicketPhoto>>,
        dateFmt: SimpleDateFormat,
        isArabic: Boolean
    ): String {
        val headers = listOf(
            "Ticket #",
            "Created Date",
            "Region",
            "Branch Code",
            "Branch Name",
            "Zone / Location",
            "Main Category",
            "Selected Faults",
            "Additional Notes",
            "Status",
            "Priority",
            "Reporter",
            "Contractor",
            "Trade Scope",
            "Assigned Technician",
            "Resolution Notes",
            "Before Photos",
            "After Photos"
        )
        val widths = listOf(13, 18, 16, 15, 20, 26, 16, 44, 30, 14, 13, 20, 18, 18, 20, 32, 14, 14)

        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<sheetViews><sheetView workbookViewId="0"${if (isArabic) """ rightToLeft="1"""" else ""}><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
        sb.append("<cols>")
        widths.forEachIndexed { idx, w ->
            sb.append("""<col min="${idx + 1}" max="${idx + 1}" width="$w" customWidth="1"/>""")
        }
        sb.append("</cols>")
        sb.append("<sheetData>")

        sb.append("""<row r="1" ht="24" customHeight="1">""")
        headers.forEachIndexed { cIdx, h ->
            sb.append(strCell("${colLetter(cIdx)}1", h, STYLE_TABLE_HEADER))
        }
        sb.append("</row>")

        workOrders.forEachIndexed { idx, wo ->
            val r = idx + 2
            val photos = photosByOrderId[wo.id].orEmpty()
            val beforeCount = maxOf(wo.beforePhotoCount, photos.count { it.stageEnum() == PhotoStage.BEFORE })
            val afterCount = maxOf(wo.afterPhotoCount, photos.count { it.stageEnum() == PhotoStage.AFTER })
            val faultsJoined = if (wo.selectedFaults.isNotEmpty()) {
                FaultCatalog.resolveLabels(wo.selectedFaults, isArabic).joinToString(" ; ")
            } else {
                wo.title
            }
            val mainCatExcel = when (wo.mainCategoryEnum()) {
                MainFaultCategory.MEP -> "MEP"
                MainFaultCategory.CIVIL_WORK -> "Civil Work"
                MainFaultCategory.FIRE_PROTECTION -> "Fire Protection"
                MainFaultCategory.SIGNAGE -> "Signage"
            }
            val statusExcel = when (wo.statusEnum()) {
                WorkOrderStatus.OPEN -> "Open"
                WorkOrderStatus.IN_PROGRESS -> "In Progress"
                WorkOrderStatus.RESOLVED -> "Resolved"
                WorkOrderStatus.CLOSED -> "Closed"
            }
            val tradeScopeExcel = wo.contractorScopeEnum()?.shortLabel(isArabic)
                ?: ContractorCatalog.findByName(wo.contractorName)?.scope?.shortLabel(isArabic)
                ?: ""

            sb.append("""<row r="$r" ht="20" customHeight="1">""")
            sb.append(strCell("A$r", wo.ticketNumber, STYLE_DATA_BORDER))
            sb.append(strCell("B$r", dateFmt.format(wo.createdAt?.toDate() ?: Date()), STYLE_DATA_BORDER))
            sb.append(strCell("C$r", wo.region.orEmpty(), STYLE_DATA_BORDER))
            sb.append(strCell("D$r", wo.branchCode.orEmpty(), STYLE_DATA_BORDER))
            sb.append(strCell("E$r", wo.branchName.orEmpty(), STYLE_DATA_BORDER))
            sb.append(strCell("F$r", wo.location, STYLE_DATA_BORDER))
            sb.append(strCell("G$r", mainCatExcel, STYLE_DATA_BORDER))
            sb.append(strCell("H$r", faultsJoined, STYLE_DATA_BORDER))
            sb.append(strCell("I$r", wo.description.orEmpty(), STYLE_DATA_BORDER))
            sb.append(strCell("J$r", statusExcel, STYLE_DATA_BORDER))
            sb.append(strCell("K$r", wo.priorityEnum().wireValue.uppercase(), STYLE_DATA_BORDER))
            sb.append(strCell("L$r", wo.reporterName, STYLE_DATA_BORDER))
            sb.append(strCell("M$r", wo.contractorName.orEmpty(), STYLE_DATA_BORDER))
            sb.append(strCell("N$r", tradeScopeExcel, STYLE_DATA_BORDER))
            sb.append(strCell("O$r", wo.assigneeName.orEmpty(), STYLE_DATA_BORDER))
            sb.append(strCell("P$r", wo.resolutionNotes.orEmpty(), STYLE_DATA_BORDER))
            sb.append(numCell("Q$r", beforeCount, STYLE_NUM_BORDER))
            sb.append(numCell("R$r", afterCount, STYLE_NUM_BORDER))
            sb.append("</row>")
        }

        sb.append("</sheetData>")
        val lastRow = (workOrders.size + 1).coerceAtLeast(1)
        sb.append("""<autoFilter ref="A1:R$lastRow"/>""")
        sb.append("</worksheet>")
        return sb.toString()
    }

    private fun buildBranchesSheetXml(
        lastDataRow: Int,
        isArabic: Boolean
    ): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<sheetViews><sheetView workbookViewId="0"${if (isArabic) """ rightToLeft="1"""" else ""}><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
        sb.append("<cols>")
        listOf(16, 18, 24, 15, 14, 15, 16, 15).forEachIndexed { idx, w ->
            sb.append("""<col min="${idx + 1}" max="${idx + 1}" width="$w" customWidth="1"/>""")
        }
        sb.append("</cols>")
        sb.append("<sheetData>")

        val headers = listOf("Branch Code", "Region", "Branch Name", "Total Tickets", "Open", "In Progress", "Resolved/Closed", "Closure %")
        sb.append("""<row r="1" ht="24" customHeight="1">""")
        headers.forEachIndexed { idx, h ->
            sb.append(strCell("${colLetter(idx)}1", h, STYLE_TABLE_HEADER))
        }
        sb.append("</row>")

        RegionalBranchCatalog.branches.forEachIndexed { idx, branch ->
            val r = idx + 2
            sb.append("""<row r="$r" ht="19" customHeight="1">""")
            sb.append(strCell("A$r", branch.code, STYLE_DATA_BORDER))
            sb.append(strCell("B$r", branch.region, STYLE_DATA_BORDER))
            sb.append(strCell("C$r", branch.name, STYLE_DATA_BORDER))
            sb.append(formulaCell("D$r", """COUNTIF('Work Orders'!D2:D$lastDataRow,A$r)""", STYLE_NUM_BORDER))
            sb.append(formulaCell("E$r", """COUNTIFS('Work Orders'!D2:D$lastDataRow,A$r,'Work Orders'!J2:J$lastDataRow,"Open")""", STYLE_NUM_BORDER))
            sb.append(formulaCell("F$r", """COUNTIFS('Work Orders'!D2:D$lastDataRow,A$r,'Work Orders'!J2:J$lastDataRow,"In Progress")""", STYLE_NUM_BORDER))
            sb.append(formulaCell("G$r", "D$r-E$r-F$r", STYLE_NUM_BORDER))
            sb.append(formulaCell("H$r", "IF(D$r=0,1,G$r/D$r)", STYLE_PCT_BORDER))
            sb.append("</row>")
        }

        sb.append("</sheetData>")
        sb.append("""<autoFilter ref="A1:H${RegionalBranchCatalog.branches.size + 1}"/>""")
        sb.append("</worksheet>")
        return sb.toString()
    }

    private fun colLetter(index: Int): String = ('A'.code + index).toChar().toString()

    private fun strCell(ref: String, value: String, style: Int = STYLE_DEFAULT): String =
        """<c r="$ref" s="$style" t="inlineStr"><is><t>${escapeXml(value)}</t></is></c>"""

    private fun numCell(ref: String, value: Number, style: Int = STYLE_NUM_BORDER): String =
        """<c r="$ref" s="$style"><v>$value</v></c>"""

    private fun formulaCell(ref: String, formula: String, style: Int = STYLE_NUM_BORDER): String =
        """<c r="$ref" s="$style"><f>${escapeXml(formula)}</f></c>"""

    private fun escapeXml(raw: String): String = buildString(raw.length + 16) {
        for (ch in raw) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> if (ch.code >= 0x20 || ch == '\n' || ch == '\r' || ch == '\t') append(ch)
            }
        }
    }

    private fun writeZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private val CONTENT_TYPES_XML = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
          <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
          <Default Extension="xml" ContentType="application/xml"/>
          <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
          <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
          <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
          <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
          <Override PartName="/xl/worksheets/sheet3.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
        </Types>
    """.trimIndent()

    private val ROOT_RELS_XML = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
        </Relationships>
    """.trimIndent()

    private val WORKBOOK_XML = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
          <sheets>
            <sheet name="Dashboard" sheetId="1" r:id="rId1"/>
            <sheet name="Work Orders" sheetId="2" r:id="rId2"/>
            <sheet name="Branches Directory" sheetId="3" r:id="rId3"/>
          </sheets>
          <calcPr fullCalcOnLoad="1"/>
        </workbook>
    """.trimIndent()

    private val WORKBOOK_RELS_XML = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
          <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
          <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet3.xml"/>
          <Relationship Id="rId4" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
        </Relationships>
    """.trimIndent()

    private val STYLES_XML = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
          <fonts count="7">
            <font><sz val="10"/><color rgb="FF17202A"/><name val="Calibri"/></font>
            <font><b/><sz val="14"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
            <font><sz val="10"/><color rgb="FF475569"/><name val="Calibri"/></font>
            <font><b/><sz val="11"/><color rgb="FF0F4C5C"/><name val="Calibri"/></font>
            <font><b/><sz val="10"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
            <font><b/><sz val="13"/><color rgb="FF0F4C5C"/><name val="Calibri"/></font>
            <font><sz val="10"/><color rgb="FF0F4C5C"/><name val="Calibri"/></font>
          </fonts>
          <fills count="6">
            <fill><patternFill patternType="none"/></fill>
            <fill><patternFill patternType="gray125"/></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FF0F4C5C"/></patternFill></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FFE0F2F5"/></patternFill></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FFF1F5F9"/></patternFill></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FFFEF3C7"/></patternFill></fill>
          </fills>
          <borders count="2">
            <border><left/><right/><top/><bottom/><diagonal/></border>
            <border>
              <left style="thin"><color rgb="FFD1D9E0"/></left>
              <right style="thin"><color rgb="FFD1D9E0"/></right>
              <top style="thin"><color rgb="FFD1D9E0"/></top>
              <bottom style="thin"><color rgb="FFD1D9E0"/></bottom>
              <diagonal/>
            </border>
          </borders>
          <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
          <cellXfs count="11">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
            <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment vertical="center"/></xf>
            <xf numFmtId="0" fontId="2" fillId="3" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment vertical="center"/></xf>
            <xf numFmtId="0" fontId="3" fillId="4" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment vertical="center"/></xf>
            <xf numFmtId="0" fontId="4" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" horizontal="center"/></xf>
            <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
            <xf numFmtId="3" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" horizontal="center"/></xf>
            <xf numFmtId="10" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" horizontal="center"/></xf>
            <xf numFmtId="0" fontId="3" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" horizontal="center"/></xf>
            <xf numFmtId="3" fontId="5" fillId="5" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" horizontal="center"/></xf>
            <xf numFmtId="0" fontId="6" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
          </cellXfs>
        </styleSheet>
    """.trimIndent()
}
