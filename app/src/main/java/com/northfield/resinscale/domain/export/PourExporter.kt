package com.northfield.resinscale.domain.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.northfield.resinscale.domain.model.PourCalculationInput
import com.northfield.resinscale.domain.model.PourCalculationResult
import com.northfield.resinscale.domain.model.SavedPourRecord
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

@Serializable
data class VaultBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtEpochMs: Long,
    val pours: List<SavedPourRecord>,
)

object PourExporter {
    private const val MAX_IMPORT_BYTES = 2 * 1024 * 1024
    private const val MAX_IMPORT_ITEMS = 500
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun sanitizeCsvCell(raw: String): String {
        val trimmed = raw.trim()
        val safe = if (trimmed.isNotEmpty() && trimmed[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$trimmed"
        } else {
            trimmed
        }
        return if (safe.contains(',') || safe.contains('"') || safe.contains('\n')) {
            "\"${safe.replace("\"", "\"\"")}\""
        } else {
            safe
        }
    }

    fun buildMixTicketText(
        input: PourCalculationInput,
        result: PourCalculationResult,
    ): String {
        val lines = buildList {
            add("ResinScale Mix Ticket — ${input.projectTitle}")
            add("System: ${input.resinSystem.name} (${input.resinSystem.ratioType.displayRatio})")
            add("Geometry: ${input.geometry.name} | Layers: ${result.layers.size}")
            add(
                String.format(
                    Locale.US,
                    "Total Epoxy: %.1f fl oz (%.0f mL / %.0f g)",
                    result.totalFluidOunces,
                    result.grossVolumeCm3,
                    result.totalGrams,
                ),
            )
            add(
                String.format(
                    Locale.US,
                    "Scale Tare -> Part A: %.0f g | Part B: %.0f g (Combined: %.0f g)",
                    result.partAGrams,
                    result.partBGrams,
                    result.totalGrams,
                ),
            )
            add(
                String.format(
                    Locale.US,
                    "Pass Depth: %.1f mm (Limit: %.1f mm) -> %s",
                    result.passDepthMm,
                    result.effectiveMaxDepthMm,
                    result.exothermRisk.name,
                ),
            )
            add("Temp-Adjusted Pot Life: ${result.tempAdjustedPotLifeMinutes} min")
            add(
                String.format(
                    Locale.US,
                    "Pigment Dose: %.1f g mica, %d alcohol drops | Est. COGS: $%.2f",
                    result.micaGramsTotal,
                    result.alcoholInkDropsTotal,
                    result.totalBatchCostUsd,
                ),
            )
        }
        return lines.joinToString("\n")
    }

    fun buildCsvContent(
        input: PourCalculationInput,
        result: PourCalculationResult,
    ): String {
        val sb = StringBuilder()
        val header = listOf(
            "Project",
            "ResinSystem",
            "Ratio",
            "Layer",
            "ThicknessMm",
            "VolumeCm3",
            "PartAGrams",
            "PartBGrams",
            "TotalGrams",
            "EstCostUsd",
        ).joinToString(",")
        sb.appendLine(header)
        result.layers.forEach { layer ->
            val row = listOf(
                sanitizeCsvCell(input.projectTitle),
                sanitizeCsvCell(input.resinSystem.name),
                sanitizeCsvCell(input.resinSystem.ratioType.displayRatio),
                layer.layerNumber.toString(),
                String.format(Locale.US, "%.2f", layer.thicknessMm),
                String.format(Locale.US, "%.1f", layer.volumeCm3),
                String.format(Locale.US, "%.1f", layer.partAGrams),
                String.format(Locale.US, "%.1f", layer.partBGrams),
                String.format(Locale.US, "%.1f", layer.partAGrams + layer.partBGrams),
                String.format(Locale.US, "%.2f", result.costPerLayerUsd),
            )
            sb.appendLine(row.joinToString(","))
        }
        return sb.toString()
    }

    fun writeCsvFile(
        context: Context,
        input: PourCalculationInput,
        result: PourCalculationResult,
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "resinscale_mix_breakdown.csv")
        file.writeText(buildCsvContent(input, result), Charsets.UTF_8)
        return file
    }

    fun writeBrandedPdfQuote(
        context: Context,
        input: PourCalculationInput,
        result: PourCalculationResult,
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "resinscale_pour_quote.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val paints = createPdfPaints()
        drawPdfHeader(page.canvas, input.projectTitle, paints)
        val afterSpecY = drawPdfSpecs(page.canvas, input, result, paints, startY = 130f)
        val afterScheduleY = drawPdfLayerSchedule(page.canvas, result, paints, startY = afterSpecY + 16f)
        drawPdfCosts(page.canvas, result, paints, startY = afterScheduleY + 18f)

        doc.finishPage(page)
        FileOutputStream(file).use { out ->
            doc.writeTo(out)
        }
        doc.close()
        return file
    }

    private data class PdfPaints(
        val header: Paint,
        val accent: Paint,
        val title: Paint,
        val subtitle: Paint,
        val section: Paint,
        val body: Paint,
        val mono: Paint,
    )

    private fun createPdfPaints(): PdfPaints = PdfPaints(
        header = Paint().apply {
            color = Color.rgb(14, 124, 134)
            style = Paint.Style.FILL
        },
        accent = Paint().apply {
            color = Color.rgb(212, 140, 42)
            style = Paint.Style.FILL
        },
        title = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        },
        subtitle = Paint().apply {
            color = Color.rgb(230, 245, 247)
            textSize = 11f
            isAntiAlias = true
        },
        section = Paint().apply {
            color = Color.rgb(17, 24, 28)
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        },
        body = Paint().apply {
            color = Color.rgb(42, 54, 60)
            textSize = 11f
            isAntiAlias = true
        },
        mono = Paint().apply {
            color = Color.rgb(17, 24, 28)
            textSize = 10.5f
            typeface = Typeface.MONOSPACE
            isAntiAlias = true
        },
    )

    private fun drawPdfHeader(
        canvas: android.graphics.Canvas,
        projectTitle: String,
        paints: PdfPaints,
    ) {
        canvas.drawRect(0f, 0f, 595f, 88f, paints.header)
        canvas.drawRect(0f, 88f, 595f, 94f, paints.accent)
        canvas.drawText("ResinScale Studio — Pour Quote & Schedule", 36f, 42f, paints.title)
        canvas.drawText("Project: $projectTitle", 36f, 66f, paints.subtitle)
    }

    private fun drawPdfSpecs(
        canvas: android.graphics.Canvas,
        input: PourCalculationInput,
        result: PourCalculationResult,
        paints: PdfPaints,
        startY: Float,
    ): Float {
        var y = startY
        canvas.drawText("1. Resin System & Geometry Specification", 36f, y, paints.section)
        y += 22f
        val specLines = listOf(
            "Resin System: ${input.resinSystem.name} (${input.resinSystem.brand})",
            "Mix Ratio: ${input.resinSystem.ratioType.displayRatio} | " +
                "SG A=${input.resinSystem.partASpecificGravity} B=${input.resinSystem.partBSpecificGravity}",
            "Mold: ${input.geometry.name} | Wood: ${input.woodDisplacementPct.toInt()}% | " +
                "Waste: ${input.wasteMarginPct.toInt()}%",
            String.format(
                Locale.US,
                "Total Epoxy: %.1f fl oz (%.0f mL / %.0f g)",
                result.totalFluidOunces,
                result.grossVolumeCm3,
                result.totalGrams,
            ),
            String.format(
                Locale.US,
                "Scale Totals -> Part A: %.0f g | Part B: %.0f g | Pot Life: %d min",
                result.partAGrams,
                result.partBGrams,
                result.tempAdjustedPotLifeMinutes,
            ),
        )
        specLines.forEach { line ->
            canvas.drawText(line, 36f, y, paints.body)
            y += 18f
        }
        return y
    }

    private fun drawPdfLayerSchedule(
        canvas: android.graphics.Canvas,
        result: PourCalculationResult,
        paints: PdfPaints,
        startY: Float,
    ): Float {
        var y = startY
        canvas.drawText("2. Multi-Layer Pour & Thermal Safety Schedule", 36f, y, paints.section)
        y += 20f
        val exothermLine = String.format(
            Locale.US,
            "Exotherm Status: %s (Pass %.1f mm vs Limit %.1f mm)",
            result.exothermRisk.name,
            result.passDepthMm,
            result.effectiveMaxDepthMm,
        )
        canvas.drawText(exothermLine, 36f, y, paints.body)
        y += 22f
        canvas.drawText("Layer   Depth(mm)   Vol(cm3)   Part A(g)   Part B(g)   Cure Wait", 36f, y, paints.mono)
        y += 16f
        result.layers.take(15).forEach { layer ->
            val row = String.format(
                Locale.US,
                "L%-6d %-11.1f %-10.0f %-11.0f %-11.0f %dh",
                layer.layerNumber,
                layer.thicknessMm,
                layer.volumeCm3,
                layer.partAGrams,
                layer.partBGrams,
                layer.cureWaitHours,
            )
            canvas.drawText(row, 36f, y, paints.mono)
            y += 16f
        }
        return y
    }

    private fun drawPdfCosts(
        canvas: android.graphics.Canvas,
        result: PourCalculationResult,
        paints: PdfPaints,
        startY: Float,
    ) {
        var y = startY
        canvas.drawText("3. Material Costing (COGS)", 36f, y, paints.section)
        y += 20f
        canvas.drawText(
            String.format(
                Locale.US,
                "Resin Cost: $%.2f | Pigment & Prep: $%.2f | Total Batch Cost: $%.2f",
                result.resinCostUsd,
                result.totalBatchCostUsd - result.resinCostUsd,
                result.totalBatchCostUsd,
            ),
            36f,
            y,
            paints.body,
        )
    }

    fun exportVaultJson(pours: List<SavedPourRecord>): String {
        val payload = VaultBackupPayload(
            exportedAtEpochMs = System.currentTimeMillis(),
            pours = pours.take(MAX_IMPORT_ITEMS),
        )
        return json.encodeToString(payload)
    }

    fun parseVaultJson(bytes: ByteArray): Result<List<SavedPourRecord>> {
        if (bytes.size > MAX_IMPORT_BYTES) {
            return Result.failure(IllegalArgumentException("Backup file exceeds 2 MB limit"))
        }
        return runCatching {
            val payload = json.decodeFromString<VaultBackupPayload>(bytes.toString(Charsets.UTF_8))
            require(payload.pours.size <= MAX_IMPORT_ITEMS) {
                "Backup exceeds $MAX_IMPORT_ITEMS items"
            }
            payload.pours
        }
    }
}
