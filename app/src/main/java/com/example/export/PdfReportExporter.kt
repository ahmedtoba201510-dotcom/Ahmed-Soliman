package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.ContractorCatalog
import com.example.data.FaultCatalog
import com.example.data.MainFaultCategory
import com.example.data.PhotoStage
import com.example.data.RegionalBranchCatalog
import com.example.data.TicketPhoto
import com.example.data.WorkOrder
import com.example.data.WorkOrderStatus
import com.example.media.PhotoProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

object PdfReportExporter {
    // A4 Landscape in points (72 dpi)
    private const val PAGE_W = 842
    private const val PAGE_H = 595
    private const val MARGIN = 26f
    private const val CONTENT_W = PAGE_W - MARGIN * 2

    private val TEAL_DARK = Color.rgb(15, 76, 92)
    private val TEAL_LIGHT = Color.rgb(224, 242, 245)
    private val AMBER = Color.rgb(217, 119, 6)
    private val SLATE_DARK = Color.rgb(23, 32, 42)
    private val SLATE_MUTED = Color.rgb(92, 107, 115)
    private val ROW_ALT = Color.rgb(246, 248, 250)
    private val BORDER_GRAY = Color.rgb(209, 217, 224)

    suspend fun generatePdfReport(
        context: Context,
        workspaceName: String,
        scopeLabel: String,
        workOrders: List<WorkOrder>,
        photosByOrderId: Map<String, List<TicketPhoto>>,
        isArabic: Boolean
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val shortDateFmt = SimpleDateFormat("dd/MM/yy HH:mm", Locale.US)
        val fileStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val exportedAt = dateFmt.format(Date())

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TEAL_DARK }
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BORDER_GRAY
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val rowAltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ROW_ALT }

        val titleWhitePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subWhitePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 238, 242)
            textSize = 10f
            typeface = Typeface.SANS_SERIF
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEAL_DARK
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val cellBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SLATE_DARK
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SLATE_DARK
            textSize = 8.2f
            typeface = Typeface.SANS_SERIF
        }
        val cellMutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SLATE_MUTED
            textSize = 7.6f
            typeface = Typeface.SANS_SERIF
        }
        val tableHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        var pageNum = 1

        // =========================================================================
        // PAGE 1: EXECUTIVE SUMMARY & DASHBOARD
        // =========================================================================
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        var canvas = page.canvas

        // Top Banner
        canvas.drawRoundRect(
            RectF(MARGIN, MARGIN, PAGE_W - MARGIN, MARGIN + 62f),
            10f, 10f, headerPaint
        )
        drawTextBlock(
            canvas = canvas,
            text = if (isArabic) "سليمان لمتابعة الصيانة — تقرير صيانة فروع الدارك ستور" else "Soliman Maintenance Tracking — Dark Store Operations Report",
            paint = titleWhitePaint,
            x = MARGIN + 16f,
            y = MARGIN + 12f,
            width = CONTENT_W - 220f,
            alignment = Layout.Alignment.ALIGN_NORMAL
        )
        drawTextBlock(
            canvas = canvas,
            text = "$workspaceName  •  $scopeLabel",
            paint = subWhitePaint,
            x = MARGIN + 16f,
            y = MARGIN + 38f,
            width = CONTENT_W - 220f,
            alignment = Layout.Alignment.ALIGN_NORMAL
        )
        drawTextBlock(
            canvas = canvas,
            text = (if (isArabic) "تاريخ التصدير: " else "Exported: ") + exportedAt,
            paint = subWhitePaint,
            x = PAGE_W - MARGIN - 190f,
            y = MARGIN + 24f,
            width = 176f,
            alignment = Layout.Alignment.ALIGN_OPPOSITE
        )

        // KPI Cards Row
        val total = workOrders.size
        val openCount = workOrders.count { it.statusEnum() == WorkOrderStatus.OPEN }
        val inProgCount = workOrders.count { it.statusEnum() == WorkOrderStatus.IN_PROGRESS }
        val resolvedCount = workOrders.count { it.statusEnum() == WorkOrderStatus.RESOLVED }
        val closedCount = workOrders.count { it.statusEnum() == WorkOrderStatus.CLOSED }
        val closureRate = if (total == 0) 0 else ((resolvedCount + closedCount) * 100 / total)

        val kpiItems = listOf(
            Triple(if (isArabic) "إجمالي التذاكر" else "Total Tickets", total.toString(), TEAL_DARK),
            Triple(if (isArabic) "مفتوحة" else "Open", openCount.toString(), AMBER),
            Triple(if (isArabic) "قيد التنفيذ" else "In Progress", inProgCount.toString(), Color.rgb(2, 132, 199)),
            Triple(if (isArabic) "تم الإصلاح" else "Resolved", resolvedCount.toString(), Color.rgb(5, 150, 105)),
            Triple(if (isArabic) "مغلقة / الإنجاز" else "Closed / Rate", "$closedCount ($closureRate%)", Color.rgb(71, 85, 105))
        )

        var y = MARGIN + 76f
        val kpiGap = 10f
        val kpiW = (CONTENT_W - kpiGap * (kpiItems.size - 1)) / kpiItems.size
        val kpiH = 56f
        val kpiValPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        kpiItems.forEachIndexed { idx, (label, value, accent) ->
            val left = MARGIN + idx * (kpiW + kpiGap)
            val rect = RectF(left, y, left + kpiW, y + kpiH)
            canvas.drawRoundRect(rect, 8f, 8f, cardFillPaint)
            canvas.drawRoundRect(rect, 8f, 8f, borderPaint)
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
            canvas.drawRoundRect(RectF(left, y, left + kpiW, y + 4f), 2f, 2f, barPaint)
            kpiValPaint.color = accent
            drawTextBlock(canvas, value, kpiValPaint, left + 10f, y + 10f, kpiW - 20f)
            drawTextBlock(canvas, label, cellMutedPaint, left + 10f, y + 36f, kpiW - 20f)
        }

        y += kpiH + 18f

        // Left Panel: 3-Pillar Category Breakdown (MEP / Civil Work / Fire Protection)
        val halfGap = 16f
        val leftColW = (CONTENT_W - halfGap) * 0.46f
        val rightColX = MARGIN + leftColW + halfGap
        val rightColW = CONTENT_W - leftColW - halfGap

        drawTextBlock(
            canvas,
            if (isArabic) "توزيع الأعطال حسب الفئة الرئيسية" else "Breakdown by Main Category",
            sectionPaint, MARGIN, y, leftColW
        )
        drawTextBlock(
            canvas,
            if (isArabic) "ملخص التذاكر حسب المنطقة" else "Regional Summary (10 Cities)",
            sectionPaint, rightColX, y, rightColW
        )

        val panelTop = y + 20f
        val panelH = PAGE_H - MARGIN - 28f - panelTop

        // Pillar Breakdown Card
        val leftRect = RectF(MARGIN, panelTop, MARGIN + leftColW, panelTop + panelH)
        canvas.drawRoundRect(leftRect, 8f, 8f, cardFillPaint)
        canvas.drawRoundRect(leftRect, 8f, 8f, borderPaint)

        val pillarColors = mapOf(
            MainFaultCategory.MEP to Color.rgb(2, 132, 199),
            MainFaultCategory.CIVIL_WORK to Color.rgb(180, 83, 9),
            MainFaultCategory.FIRE_PROTECTION to Color.rgb(220, 38, 38),
            MainFaultCategory.SIGNAGE to Color.rgb(109, 40, 217)
        )
        var py = panelTop + 12f
        MainFaultCategory.entries.forEach { pillar ->
            val pOrders = workOrders.filter { it.mainCategoryEnum() == pillar }
            val pCount = pOrders.size
            val pOpen = pOrders.count { it.statusEnum() == WorkOrderStatus.OPEN || it.statusEnum() == WorkOrderStatus.IN_PROGRESS }
            val pct = if (total == 0) 0f else pCount.toFloat() / total.toFloat()
            val pctInt = (pct * 100f).toInt()
            val color = pillarColors[pillar] ?: TEAL_DARK

            drawTextBlock(canvas, pillar.label(isArabic), cellBoldPaint, MARGIN + 14f, py, leftColW - 110f)
            drawTextBlock(
                canvas,
                "$pCount ($pctInt%)",
                cellBoldPaint,
                MARGIN + leftColW - 94f,
                py,
                80f,
                Layout.Alignment.ALIGN_OPPOSITE
            )
            py += 13f
            val trackRect = RectF(MARGIN + 14f, py, MARGIN + leftColW - 14f, py + 8f)
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.rgb(233, 239, 244) }
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
            canvas.drawRoundRect(trackRect, 4f, 4f, trackPaint)
            if (pct > 0f) {
                val fillW = max(8f, (trackRect.width()) * pct)
                canvas.drawRoundRect(RectF(trackRect.left, trackRect.top, trackRect.left + fillW, trackRect.bottom), 4f, 4f, fillPaint)
            }
            py += 11f
            val subText = if (isArabic) "نشط: $pOpen • منجز: ${pCount - pOpen}" else "Active: $pOpen • Done: ${pCount - pOpen}"
            drawTextBlock(canvas, subText, cellMutedPaint, MARGIN + 14f, py, leftColW - 28f)
            py += 18f
        }

        // Contractor Summary Box inside Left Panel
        val contractorSummaryText = ContractorCatalog.contractors.joinToString("   |   ") { c ->
            val cnt = workOrders.count { it.contractorName.equals(c.name, ignoreCase = true) }
            "${c.name}: $cnt"
        }
        val contractorBoxTop = (py + 4f).coerceAtMost(panelTop + panelH - 96f)
        val contractorBox = RectF(MARGIN + 14f, contractorBoxTop, MARGIN + leftColW - 14f, contractorBoxTop + 42f)
        canvas.drawRoundRect(contractorBox, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(248, 250, 252) })
        canvas.drawRoundRect(contractorBox, 6f, 6f, borderPaint)
        drawTextBlock(
            canvas,
            if (isArabic) "توزيع المقاولين:" else "Contractors Breakdown:",
            cellBoldPaint,
            contractorBox.left + 8f,
            contractorBox.top + 5f,
            contractorBox.width() - 16f
        )
        drawTextBlock(
            canvas,
            contractorSummaryText,
            cellMutedPaint,
            contractorBox.left + 8f,
            contractorBox.top + 18f,
            contractorBox.width() - 16f
        )

        // Photo count summary inside left panel bottom
        val totalBeforePhotos = photosByOrderId.values.flatten().count { it.stageEnum() == PhotoStage.BEFORE }
        val totalAfterPhotos = photosByOrderId.values.flatten().count { it.stageEnum() == PhotoStage.AFTER }
        val photoSummaryBox = RectF(MARGIN + 14f, panelTop + panelH - 44f, MARGIN + leftColW - 14f, panelTop + panelH - 12f)
        canvas.drawRoundRect(photoSummaryBox, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TEAL_LIGHT })
        drawTextBlock(
            canvas,
            if (isArabic) "صور التوثيق المرفقة:  قبل الإصلاح ($totalBeforePhotos)   •   بعد الإصلاح ($totalAfterPhotos)"
            else "Attached Photo Evidence:  Before Repair ($totalBeforePhotos)   •   After Repair ($totalAfterPhotos)",
            cellBoldPaint,
            photoSummaryBox.left + 10f,
            photoSummaryBox.top + 10f,
            photoSummaryBox.width() - 20f
        )

        // Right Panel: Regional Summary Table
        val rightRect = RectF(rightColX, panelTop, rightColX + rightColW, panelTop + panelH)
        canvas.drawRoundRect(rightRect, 8f, 8f, cardFillPaint)
        canvas.drawRoundRect(rightRect, 8f, 8f, borderPaint)

        val rHeaderH = 22f
        canvas.drawRoundRect(RectF(rightColX, panelTop, rightColX + rightColW, panelTop + rHeaderH), 6f, 6f, headerPaint)
        val rCols = floatArrayOf(rightColW * 0.40f, rightColW * 0.15f, rightColW * 0.15f, rightColW * 0.15f, rightColW * 0.15f)
        val rHeaders = if (isArabic) {
            listOf("المنطقة / المدينة", "الفروع", "نشط", "منجز", "الإجمالي")
        } else {
            listOf("Region / City", "Stores", "Active", "Done", "Total")
        }
        var rx = rightColX
        rHeaders.forEachIndexed { idx, h ->
            drawTextBlock(canvas, h, tableHeaderPaint, rx + 6f, panelTop + 5f, rCols[idx] - 12f)
            rx += rCols[idx]
        }

        var ry = panelTop + rHeaderH
        val rowH = ((panelH - rHeaderH - 8f) / RegionalBranchCatalog.regions.size).coerceAtMost(28f)
        RegionalBranchCatalog.regions.forEachIndexed { idx, regionInfo ->
            val regOrders = workOrders.filter { it.region.equals(regionInfo.name, ignoreCase = true) }
            val regActive = regOrders.count { it.statusEnum() == WorkOrderStatus.OPEN || it.statusEnum() == WorkOrderStatus.IN_PROGRESS }
            val regDone = regOrders.size - regActive
            if (idx % 2 == 1) {
                canvas.drawRect(rightColX + 1f, ry, rightColX + rightColW - 1f, ry + rowH, rowAltPaint)
            }
            var cx = rightColX
            val vals = listOf(
                regionInfo.displayName(isArabic),
                regionInfo.branches.size.toString(),
                regActive.toString(),
                regDone.toString(),
                regOrders.size.toString()
            )
            vals.forEachIndexed { cIdx, text ->
                drawTextBlock(canvas, text, if (cIdx == 0) cellBoldPaint else cellPaint, cx + 6f, ry + 6f, rCols[cIdx] - 12f)
                cx += rCols[cIdx]
            }
            ry += rowH
        }

        drawPageFooter(canvas, pageNum, isArabic, cellMutedPaint)
        doc.finishPage(page)

        // =========================================================================
        // PAGES 2+: DETAILED WORK ORDERS TABLE WITH EMBEDDED BEFORE/AFTER PHOTOS
        // =========================================================================
        val colWidths = floatArrayOf(
            68f,  // Ticket & Date
            110f, // Region & Branch
            76f,  // Main Category
            188f, // Faults & Notes
            106f, // Status / Priority / Tech / Resolution
            121f, // Before Photos
            121f  // After Photos
        )
        val colTitles = if (isArabic) {
            listOf("التذكرة / التاريخ", "المنطقة والفرع", "الفئة الرئيسية", "الأعطال المختارة والملاحظات", "الحالة والمقاول والفني", "صور قبل الإصلاح", "صور بعد الإصلاح")
        } else {
            listOf("Ticket / Date", "Region & Branch", "Main Category", "Selected Faults & Notes", "Status / Contractor / Tech", "Before Photos", "After Photos")
        }

        fun startTablePage(): Pair<PdfDocument.Page, Float> {
            pageNum++
            val p = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            val c = p.canvas
            // Mini page title bar
            drawTextBlock(
                c,
                (if (isArabic) "جدول تذاكر الصيانة والصور — " else "Maintenance Tickets Table & Photos — ") + scopeLabel,
                sectionPaint,
                MARGIN,
                MARGIN,
                CONTENT_W - 140f
            )
            drawTextBlock(
                c,
                exportedAt,
                cellMutedPaint,
                PAGE_W - MARGIN - 130f,
                MARGIN + 3f,
                130f,
                Layout.Alignment.ALIGN_OPPOSITE
            )

            val headerTop = MARGIN + 22f
            val headerH = 24f
            c.drawRect(MARGIN, headerTop, MARGIN + CONTENT_W, headerTop + headerH, headerPaint)
            var tx = MARGIN
            colTitles.forEachIndexed { idx, title ->
                drawTextBlock(c, title, tableHeaderPaint, tx + 4f, headerTop + 6f, colWidths[idx] - 8f)
                tx += colWidths[idx]
            }
            return p to (headerTop + headerH)
        }

        if (workOrders.isNotEmpty()) {
            val started = startTablePage()
            page = started.first
            canvas = page.canvas
            var cursorY = started.second

            workOrders.forEachIndexed { idx, wo ->
                val photos = photosByOrderId[wo.id].orEmpty()
                val beforePhotos = photos.filter { it.stageEnum() == PhotoStage.BEFORE }
                val afterPhotos = photos.filter { it.stageEnum() == PhotoStage.AFTER }

                val ticketCell = "${wo.ticketNumber}\n${shortDateFmt.format(wo.createdAt?.toDate() ?: Date())}"
                val branchCell = buildString {
                    val reg = RegionalBranchCatalog.regionDisplayName(wo.region, isArabic)
                    if (reg.isNotBlank()) appendLine(reg)
                    if (!wo.branchCode.isNullOrBlank()) {
                        append(wo.branchCode)
                        if (!wo.branchName.isNullOrBlank()) append(" (${wo.branchName})")
                    } else {
                        append(wo.location)
                    }
                }.trim()
                val catCell = wo.mainCategoryEnum().shortLabel(isArabic)
                val faultsText = buildString {
                    if (wo.selectedFaults.isNotEmpty()) {
                        FaultCatalog.resolveLabels(wo.selectedFaults, isArabic).forEach {
                            appendLine("• $it")
                        }
                    } else {
                        appendLine(wo.title)
                    }
                    if (!wo.description.isNullOrBlank()) {
                        append(if (isArabic) "ملاحظات: " else "Notes: ")
                        append(wo.description.take(180))
                    }
                }.trim()
                val statusCell = buildString {
                    appendLine("${wo.statusEnum().wireValue.uppercase()} • ${wo.priorityEnum().wireValue.uppercase()}")
                    if (!wo.contractorName.isNullOrBlank()) {
                        appendLine((if (isArabic) "المقاول: " else "Contractor: ") + wo.contractorName)
                    }
                    if (!wo.assigneeName.isNullOrBlank()) {
                        appendLine((if (isArabic) "الفني: " else "Tech: ") + wo.assigneeName)
                    }
                    if (!wo.resolutionNotes.isNullOrBlank()) {
                        append((if (isArabic) "الحل: " else "Fix: ") + wo.resolutionNotes.take(120))
                    }
                }.trim()

                val l0 = buildLayout(ticketCell, cellBoldPaint, colWidths[0] - 8f)
                val l1 = buildLayout(branchCell, cellPaint, colWidths[1] - 8f)
                val l2 = buildLayout(catCell, cellBoldPaint, colWidths[2] - 8f)
                val l3 = buildLayout(faultsText, cellPaint, colWidths[3] - 8f)
                val l4 = buildLayout(statusCell, cellPaint, colWidths[4] - 8f)

                val textHeight = listOf(l0.height, l1.height, l2.height, l3.height, l4.height).max().toFloat() + 12f
                val photoMinHeight = if (beforePhotos.isNotEmpty() || afterPhotos.isNotEmpty()) 68f else 36f
                val rowHeight = max(textHeight, photoMinHeight).coerceAtMost(190f)

                if (cursorY + rowHeight > PAGE_H - MARGIN - 22f) {
                    drawPageFooter(canvas, pageNum, isArabic, cellMutedPaint)
                    doc.finishPage(page)
                    val next = startTablePage()
                    page = next.first
                    canvas = page.canvas
                    cursorY = next.second
                }

                if (idx % 2 == 1) {
                    canvas.drawRect(MARGIN, cursorY, MARGIN + CONTENT_W, cursorY + rowHeight, rowAltPaint)
                }

                // Draw text cells
                var cx = MARGIN
                val layouts = listOf(l0, l1, l2, l3, l4)
                layouts.forEachIndexed { cIdx, layout ->
                    canvas.save()
                    canvas.clipRect(cx + 2f, cursorY + 2f, cx + colWidths[cIdx] - 2f, cursorY + rowHeight - 2f)
                    canvas.translate(cx + 4f, cursorY + 6f)
                    layout.draw(canvas)
                    canvas.restore()
                    cx += colWidths[cIdx]
                }

                // Draw Before photos cell
                drawInlinePhotoCell(
                    canvas = canvas,
                    photos = beforePhotos,
                    left = cx,
                    top = cursorY,
                    width = colWidths[5],
                    height = rowHeight,
                    emptyText = if (isArabic) "لا توجد صور" else "No photos",
                    mutedPaint = cellMutedPaint
                )
                cx += colWidths[5]

                // Draw After photos cell
                drawInlinePhotoCell(
                    canvas = canvas,
                    photos = afterPhotos,
                    left = cx,
                    top = cursorY,
                    width = colWidths[6],
                    height = rowHeight,
                    emptyText = if (isArabic) "بانتظار الإصلاح" else "Pending",
                    mutedPaint = cellMutedPaint
                )

                // Draw row grid borders
                canvas.drawRect(MARGIN, cursorY, MARGIN + CONTENT_W, cursorY + rowHeight, borderPaint)
                var vx = MARGIN
                for (i in 0 until colWidths.size - 1) {
                    vx += colWidths[i]
                    canvas.drawLine(vx, cursorY, vx, cursorY + rowHeight, borderPaint)
                }

                cursorY += rowHeight
            }

            drawPageFooter(canvas, pageNum, isArabic, cellMutedPaint)
            doc.finishPage(page)
        }

        // =========================================================================
        // PHOTO APPENDIX PAGES (Full-clarity Before & After Evidence for tickets with photos)
        // =========================================================================
        val ordersWithPhotos = workOrders.filter { photosByOrderId[it.id].orEmpty().isNotEmpty() }
        for (wo in ordersWithPhotos) {
            val photos = photosByOrderId[wo.id].orEmpty()
            val before = photos.filter { it.stageEnum() == PhotoStage.BEFORE }
            val after = photos.filter { it.stageEnum() == PhotoStage.AFTER }

            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            canvas = page.canvas

            val bannerRect = RectF(MARGIN, MARGIN, PAGE_W - MARGIN, MARGIN + 44f)
            canvas.drawRoundRect(bannerRect, 8f, 8f, headerPaint)
            drawTextBlock(
                canvas,
                buildString {
                    append("${wo.ticketNumber}  •  ${wo.branchDisplayLabel(isArabic)}  •  ${wo.mainCategoryEnum().shortLabel(isArabic)}")
                    if (!wo.contractorName.isNullOrBlank()) {
                        append("  •  ${wo.contractorName}")
                    }
                },
                titleWhitePaint.apply { textSize = 13f },
                MARGIN + 14f,
                MARGIN + 8f,
                CONTENT_W - 28f
            )
            drawTextBlock(
                canvas,
                wo.title,
                subWhitePaint,
                MARGIN + 14f,
                MARGIN + 26f,
                CONTENT_W - 28f
            )
            titleWhitePaint.textSize = 18f

            val gridTop = MARGIN + 56f
            val halfW = (CONTENT_W - 14f) / 2f
            val gridH = PAGE_H - MARGIN - 24f - gridTop

            drawAppendixPhotoColumn(
                canvas = canvas,
                title = if (isArabic) "صور قبل الإصلاح (${before.size})" else "Before Repair Photos (${before.size})",
                accent = AMBER,
                photos = before,
                left = MARGIN,
                top = gridTop,
                width = halfW,
                height = gridH,
                sectionPaint = sectionPaint,
                mutedPaint = cellMutedPaint,
                borderPaint = borderPaint
            )

            drawAppendixPhotoColumn(
                canvas = canvas,
                title = if (isArabic) "صور بعد الإصلاح (${after.size})" else "After Repair Photos (${after.size})",
                accent = Color.rgb(5, 150, 105),
                photos = after,
                left = MARGIN + halfW + 14f,
                top = gridTop,
                width = halfW,
                height = gridH,
                sectionPaint = sectionPaint,
                mutedPaint = cellMutedPaint,
                borderPaint = borderPaint
            )

            drawPageFooter(canvas, pageNum, isArabic, cellMutedPaint)
            doc.finishPage(page)
        }

        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(outDir, "Soliman_Maintenance_Report_$fileStamp.pdf")
        FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
        doc.close()
        outFile
    }

    private fun drawInlinePhotoCell(
        canvas: Canvas,
        photos: List<TicketPhoto>,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        emptyText: String,
        mutedPaint: TextPaint
    ) {
        if (photos.isEmpty()) {
            drawTextBlock(canvas, emptyText, mutedPaint, left + 6f, top + (height / 2f) - 5f, width - 12f, Layout.Alignment.ALIGN_CENTER)
            return
        }
        val pad = 4f
        val shown = photos.take(2)
        val thumbW = (width - pad * (shown.size + 1)) / shown.size
        val thumbH = min(height - pad * 2, 60f)
        val topOffset = top + (height - thumbH) / 2f

        shown.forEachIndexed { index, photo ->
            val bmp = PhotoProcessor.decodeBase64Bitmap(photo.id.ifBlank { "${photo.workOrderId}_${photo.stage}_$index" }, photo.imageBase64)
            val dst = RectF(
                left + pad + index * (thumbW + pad),
                topOffset,
                left + pad + index * (thumbW + pad) + thumbW,
                topOffset + thumbH
            )
            if (bmp != null) {
                drawCenterCroppedBitmap(canvas, bmp, dst)
            }
        }

        if (photos.size > 2) {
            val badgeRect = RectF(left + width - 26f, top + height - 16f, left + width - 4f, top + height - 4f)
            canvas.drawRoundRect(badgeRect, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(190, 15, 76, 92) })
            val badgeText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 7f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            drawTextBlock(canvas, "+${photos.size - 2}", badgeText, badgeRect.left, badgeRect.top + 1.5f, badgeRect.width(), Layout.Alignment.ALIGN_CENTER)
        }
    }

    private fun drawAppendixPhotoColumn(
        canvas: Canvas,
        title: String,
        accent: Int,
        photos: List<TicketPhoto>,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        sectionPaint: TextPaint,
        mutedPaint: TextPaint,
        borderPaint: Paint
    ) {
        val headerBar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        canvas.drawRoundRect(RectF(left, top, left + width, top + height), 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawRoundRect(RectF(left, top, left + width, top + height), 8f, 8f, borderPaint)
        canvas.drawRoundRect(RectF(left, top, left + width, top + 4f), 2f, 2f, headerBar)

        val titlePaint = TextPaint(sectionPaint).apply { color = accent; textSize = 11f }
        drawTextBlock(canvas, title, titlePaint, left + 10f, top + 10f, width - 20f)

        if (photos.isEmpty()) {
            drawTextBlock(canvas, "—", mutedPaint, left + 10f, top + height / 2f, width - 20f, Layout.Alignment.ALIGN_CENTER)
            return
        }

        val gridPad = 8f
        val innerTop = top + 30f
        val innerH = height - 38f
        val cols = if (photos.size == 1) 1 else 2
        val rows = ((photos.size + cols - 1) / cols).coerceIn(1, 3)
        val cellW = (width - gridPad * (cols + 1)) / cols
        val cellH = (innerH - gridPad * (rows + 1)) / rows

        photos.take(6).forEachIndexed { idx, photo ->
            val r = idx / cols
            val c = idx % cols
            val dst = RectF(
                left + gridPad + c * (cellW + gridPad),
                innerTop + gridPad + r * (cellH + gridPad),
                left + gridPad + c * (cellW + gridPad) + cellW,
                innerTop + gridPad + r * (cellH + gridPad) + cellH
            )
            val bmp = PhotoProcessor.decodeBase64Bitmap(photo.id.ifBlank { "${photo.workOrderId}_app_$idx" }, photo.imageBase64)
            if (bmp != null) {
                drawCenterCroppedBitmap(canvas, bmp, dst)
                canvas.drawRect(dst, borderPaint)
            }
        }
    }

    private fun drawCenterCroppedBitmap(canvas: Canvas, bitmap: Bitmap, dst: RectF) {
        val bw = bitmap.width.toFloat()
        val bh = bitmap.height.toFloat()
        val dstRatio = dst.width() / dst.height().coerceAtLeast(1f)
        val bmpRatio = bw / bh.coerceAtLeast(1f)
        val src = if (bmpRatio > dstRatio) {
            val targetW = bh * dstRatio
            val left = ((bw - targetW) / 2f).toInt()
            Rect(left, 0, (left + targetW).toInt(), bitmap.height)
        } else {
            val targetH = bw / dstRatio
            val top = ((bh - targetH) / 2f).toInt()
            Rect(0, top, bitmap.width, (top + targetH).toInt())
        }
        canvas.drawBitmap(bitmap, src, dst, Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun drawPageFooter(canvas: Canvas, pageNum: Int, isArabic: Boolean, mutedPaint: TextPaint) {
        val footerText = if (isArabic) "سليمان لمتابعة الصيانة — صفحة $pageNum" else "Soliman Maintenance Tracking — Page $pageNum"
        drawTextBlock(canvas, footerText, mutedPaint, MARGIN, PAGE_H - MARGIN - 12f, CONTENT_W, Layout.Alignment.ALIGN_CENTER)
    }

    private fun buildLayout(text: String, paint: TextPaint, width: Float, alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL): StaticLayout {
        val safeWidth = width.toInt().coerceAtLeast(16)
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, safeWidth)
            .setAlignment(alignment)
            .setIncludePad(false)
            .build()
    }

    private fun drawTextBlock(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        width: Float,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ) {
        val layout = buildLayout(text, paint, width, alignment)
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }
}
