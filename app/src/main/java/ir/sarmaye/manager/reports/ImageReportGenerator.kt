package ir.sarmaye.manager.reports

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import ir.sarmaye.manager.R
import ir.sarmaye.manager.data.local.entity.CustomerEntity
import ir.sarmaye.manager.data.local.entity.InvestmentEntity
import ir.sarmaye.manager.data.local.entity.TransactionEntity
import ir.sarmaye.manager.domain.model.ProfitType
import ir.sarmaye.manager.domain.model.TransactionType
import ir.sarmaye.manager.domain.util.PersianDate
import ir.sarmaye.manager.domain.util.formatCurrencyFa
import ir.sarmaye.manager.domain.util.formatProfitLabelFa
import java.io.File
import java.io.FileOutputStream

data class ImageReportData(
    val customer: CustomerEntity,
    val investment: InvestmentEntity,
    val transaction: TransactionEntity,
    val nextInvestment: InvestmentEntity?
)

data class OpeningReceiptData(
    val customer: CustomerEntity,
    val investment: InvestmentEntity
)

data class PreDecisionReceiptData(
    val customer: CustomerEntity,
    val investment: InvestmentEntity,
    val calculatedProfit: Double,
    val profitType: ProfitType,
    val profitValue: Double
)

private data class CardPalette(
    val bgColor: Int,
    val cardColor: Int,
    val borderColor: Int,
    val accentColor: Int,
    val accentSoftColor: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val boxBgColor: Int,
    val highlightLabelColor: Int,
    val highlightValueColor: Int
)

object ImageReportGenerator {

    private fun palette(darkTheme: Boolean, accentHex: String = "#0D9488"): CardPalette {
        return CardPalette(
            bgColor = if (darkTheme) Color.parseColor("#0B1120") else Color.parseColor("#F1F5F9"),
            cardColor = if (darkTheme) Color.parseColor("#111827") else Color.WHITE,
            borderColor = if (darkTheme) Color.parseColor("#1F2937") else Color.parseColor("#E2E8F0"),
            accentColor = Color.parseColor(accentHex),
            accentSoftColor = if (darkTheme) Color.parseColor("#134E4A") else Color.parseColor("#CCFBF1"),
            textPrimary = if (darkTheme) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A"),
            textSecondary = if (darkTheme) Color.parseColor("#94A3B8") else Color.parseColor("#475569"),
            boxBgColor = if (darkTheme) Color.parseColor("#1E293B") else Color.parseColor("#F8FAFC"),
            highlightLabelColor = if (darkTheme) Color.parseColor("#A7F3D0") else Color.parseColor("#0F766E"),
            highlightValueColor = if (darkTheme) Color.WHITE else Color.parseColor("#064E3B")
        )
    }

    fun generateOpeningReceiptBitmap(
        context: Context,
        data: OpeningReceiptData,
        darkTheme: Boolean
    ): Bitmap {
        val width = 1080
        val height = 1360
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val regular = ResourcesCompat.getFont(context, R.font.vazirmatn_regular) ?: Typeface.DEFAULT
        val bold = ResourcesCompat.getFont(context, R.font.vazirmatn_bold) ?: Typeface.DEFAULT_BOLD
        val p = palette(darkTheme, "#0F766E")

        drawCardFrame(canvas, width, height, p, "رسید سرمایه‌گذاری", data.customer.name, regular, bold)

        val startStr = PersianDate.fromEpochMillis(data.investment.startDate).formatLong()
        val endStr = PersianDate.fromEpochMillis(data.investment.endDate).formatLong()
        val amountStr = formatCurrencyFa(data.investment.principalAmount, data.investment.currency)

        var currentY = 340f
        currentY = drawSectionBox(
            canvas = canvas,
            y = currentY,
            width = width,
            boxBg = p.accentSoftColor,
            label = "مبلغ سرمایه‌گذاری:",
            value = amountStr,
            labelColor = p.highlightLabelColor,
            valueColor = p.highlightValueColor,
            regular = regular,
            bold = bold
        )

        currentY = drawSectionBox(
            canvas = canvas,
            y = currentY + 26f,
            width = width,
            boxBg = p.boxBgColor,
            label = "تاریخ شروع سرمایه‌گذاری:",
            value = startStr,
            labelColor = p.textSecondary,
            valueColor = p.textPrimary,
            regular = regular,
            bold = bold
        )

        currentY = drawSectionBox(
            canvas = canvas,
            y = currentY + 26f,
            width = width,
            boxBg = p.boxBgColor,
            label = "مدت دوره و تاریخ سررسید:",
            value = "${data.investment.durationType.labelFa} (تا $endStr)",
            labelColor = p.textSecondary,
            valueColor = p.textPrimary,
            regular = regular,
            bold = bold
        )

        val profitInfo = if (data.investment.profitValue > 0.0) {
            "برآورد اولیه: ${formatProfitLabelFa(data.investment.profitType, data.investment.profitValue, data.investment.currency)} (محاسبه قطعی در سررسید)"
        } else {
            "درصد و مبلغ سود در روز سررسید محاسبه می‌شود"
        }

        drawSectionBox(
            canvas = canvas,
            y = currentY + 26f,
            width = width,
            boxBg = p.boxBgColor,
            label = "نحوه محاسبه سود:",
            value = profitInfo,
            labelColor = p.textSecondary,
            valueColor = p.textPrimary,
            regular = regular,
            bold = bold,
            valueSizePx = 32f
        )

        drawFooter(canvas, width, height, p, "تاریخ صدور رسید: ${PersianDate.today().formatLong()}", regular)
        return bitmap
    }

    fun generatePreDecisionReceiptBitmap(
        context: Context,
        data: PreDecisionReceiptData,
        darkTheme: Boolean
    ): Bitmap {
        val width = 1080
        val height = 1380
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val regular = ResourcesCompat.getFont(context, R.font.vazirmatn_regular) ?: Typeface.DEFAULT
        val bold = ResourcesCompat.getFont(context, R.font.vazirmatn_bold) ?: Typeface.DEFAULT_BOLD
        val p = palette(darkTheme, "#0284C7")

        drawCardFrame(
            canvas = canvas,
            width = width,
            height = height,
            p = p,
            title = "صورت‌حساب پایان دوره",
            subtitle = "${data.customer.name}  •  پیش از تصمیم‌گیری",
            regular = regular,
            bold = bold
        )

        val inv = data.investment
        val startStr = PersianDate.fromEpochMillis(inv.startDate).formatLong()
        val endStr = PersianDate.fromEpochMillis(inv.endDate).formatLong()
        val principalStr = formatCurrencyFa(inv.principalAmount, inv.currency)
        val profitStr = formatCurrencyFa(data.calculatedProfit, inv.currency)
        val totalStr = formatCurrencyFa(inv.principalAmount + data.calculatedProfit, inv.currency)

        val rateSuffix = if (data.profitValue > 0.0) {
            " (${formatProfitLabelFa(data.profitType, data.profitValue, inv.currency)})"
        } else {
            ""
        }

        var currentY = 340f
        currentY = drawSectionBox(
            canvas = canvas,
            y = currentY,
            width = width,
            boxBg = p.boxBgColor,
            label = "اصل سرمایه در تاریخ $startStr:",
            value = principalStr,
            labelColor = p.textSecondary,
            valueColor = p.textPrimary,
            regular = regular,
            bold = bold
        )

        currentY = drawSectionBox(
            canvas = canvas,
            y = currentY + 26f,
            width = width,
            boxBg = p.boxBgColor,
            label = "سود دوره ${inv.durationType.labelFa}$rateSuffix:",
            value = profitStr,
            labelColor = p.textSecondary,
            valueColor = p.accentColor,
            regular = regular,
            bold = bold
        )

        currentY = drawSectionBox(
            canvas = canvas,
            y = currentY + 26f,
            width = width,
            boxBg = p.accentSoftColor,
            label = "جمع کل موجودی در سررسید ($endStr):",
            value = totalStr,
            labelColor = p.highlightLabelColor,
            valueColor = p.highlightValueColor,
            regular = regular,
            bold = bold
        )

        drawSectionBox(
            canvas = canvas,
            y = currentY + 26f,
            width = width,
            boxBg = p.boxBgColor,
            label = "وضعیت حساب:",
            value = "در انتظار تصمیم مشتری (برداشت / تمدید / واریز)",
            labelColor = p.textSecondary,
            valueColor = p.textPrimary,
            regular = regular,
            bold = bold,
            valueSizePx = 32f
        )

        drawFooter(canvas, width, height, p, "تاریخ صدور صورت‌حساب: ${PersianDate.today().formatLong()}", regular)
        return bitmap
    }

    fun generateBitmap(
        context: Context,
        data: ImageReportData,
        darkTheme: Boolean
    ): Bitmap {
        val width = 1080
        val height = 1480
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val regularTypeface = ResourcesCompat.getFont(context, R.font.vazirmatn_regular) ?: Typeface.DEFAULT
        val boldTypeface = ResourcesCompat.getFont(context, R.font.vazirmatn_bold) ?: Typeface.DEFAULT_BOLD
        val p = palette(darkTheme, "#0D9488")

        drawCardFrame(
            canvas = canvas,
            width = width,
            height = height,
            p = p,
            title = "گزارش حساب",
            subtitle = data.customer.name,
            regular = regularTypeface,
            bold = boldTypeface
        )

        var currentY = 340f

        val startDateText = PersianDate.fromEpochMillis(data.investment.startDate).formatLong()
        val endDateText = PersianDate.fromEpochMillis(data.investment.endDate).formatLong()
        val principalText = formatCurrencyFa(data.investment.principalAmount, data.investment.currency)
        val rateText = if (data.investment.profitValue > 0.0) {
            " (${formatProfitLabelFa(data.investment.profitType, data.investment.profitValue, data.investment.currency)})"
        } else {
            ""
        }
        val profitAmountText = formatCurrencyFa(data.transaction.calculatedProfit, data.investment.currency)

        // Row 1: Opening balance
        currentY = drawSectionBox(
            canvas = canvas,
            y = currentY,
            width = width,
            boxBg = p.boxBgColor,
            label = "موجودی در تاریخ $startDateText:",
            value = principalText,
            labelColor = p.textSecondary,
            valueColor = p.textPrimary,
            regular = regularTypeface,
            bold = boldTypeface
        )

        // Row 2: Period profit
        currentY = drawSectionBox(
            canvas = canvas,
            y = currentY + 24f,
            width = width,
            boxBg = p.boxBgColor,
            label = "سود دوره ${data.investment.durationType.labelFa}$rateText:",
            value = profitAmountText,
            labelColor = p.textSecondary,
            valueColor = p.accentColor,
            regular = regularTypeface,
            bold = boldTypeface
        )

        // Row 3: Decision
        val decisionExtra = buildString {
            append(data.transaction.type.labelFa)
            if (data.transaction.withdrawAmount > 0.0 && data.transaction.type != TransactionType.FULL_WITHDRAW) {
                append(" (${formatCurrencyFa(data.transaction.withdrawAmount, data.investment.currency)})")
            }
            if (data.transaction.additionalDeposit > 0.0) {
                append(" (+${formatCurrencyFa(data.transaction.additionalDeposit, data.investment.currency)})")
            }
        }
        currentY = drawSectionBox(
            canvas = canvas,
            y = currentY + 24f,
            width = width,
            boxBg = p.boxBgColor,
            label = "تصمیم پایان دوره:",
            value = decisionExtra,
            labelColor = p.textSecondary,
            valueColor = p.textPrimary,
            regular = regularTypeface,
            bold = boldTypeface
        )

        // Row 4: New balance (highlighted)
        val newBalanceText = formatCurrencyFa(data.transaction.newPrincipal, data.investment.currency)
        currentY = drawSectionBox(
            canvas = canvas,
            y = currentY + 24f,
            width = width,
            boxBg = p.accentSoftColor,
            label = "موجودی جدید در تاریخ $endDateText:",
            value = newBalanceText,
            labelColor = p.highlightLabelColor,
            valueColor = p.highlightValueColor,
            regular = regularTypeface,
            bold = boldTypeface
        )

        // Row 5: Next due date
        val nextDueText = if (data.nextInvestment != null) {
            PersianDate.fromEpochMillis(data.nextInvestment.endDate).formatLong()
        } else {
            "حساب بسته شد"
        }
        drawSectionBox(
            canvas = canvas,
            y = currentY + 24f,
            width = width,
            boxBg = p.boxBgColor,
            label = "تاریخ سررسید بعدی:",
            value = nextDueText,
            labelColor = p.textSecondary,
            valueColor = p.textPrimary,
            regular = regularTypeface,
            bold = boldTypeface
        )

        drawFooter(canvas, width, height, p, "تاریخ صدور گزارش: ${PersianDate.today().formatLong()}", regularTypeface)
        return bitmap
    }

    private fun drawCardFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        p: CardPalette,
        title: String,
        subtitle: String,
        regular: Typeface,
        bold: Typeface
    ) {
        canvas.drawColor(p.bgColor)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.cardColor }
        val cardRect = RectF(56f, 64f, width - 56f, height - 64f)
        canvas.drawRoundRect(cardRect, 40f, 40f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.borderColor
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 40f, 40f, borderPaint)

        val bannerRect = RectF(56f, 64f, width - 56f, 290f)
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accentColor }
        canvas.drawRoundRect(bannerRect, 40f, 40f, bannerPaint)
        canvas.drawRect(56f, 230f, width - 56f, 290f, bannerPaint)

        val contentWidth = width - 192
        drawText(
            canvas = canvas,
            text = title,
            x = 96f,
            y = 108f,
            width = contentWidth,
            color = Color.WHITE,
            sizePx = 54f,
            typeface = bold,
            alignment = Layout.Alignment.ALIGN_CENTER
        )
        drawText(
            canvas = canvas,
            text = subtitle,
            x = 96f,
            y = 190f,
            width = contentWidth,
            color = Color.parseColor("#E6FFFA"),
            sizePx = 36f,
            typeface = regular,
            alignment = Layout.Alignment.ALIGN_CENTER
        )
    }

    private fun drawFooter(
        canvas: Canvas,
        width: Int,
        height: Int,
        p: CardPalette,
        text: String,
        regular: Typeface
    ) {
        drawText(
            canvas = canvas,
            text = text,
            x = 96f,
            y = height - 150f,
            width = width - 192,
            color = p.textSecondary,
            sizePx = 28f,
            typeface = regular,
            alignment = Layout.Alignment.ALIGN_CENTER
        )
    }

    private fun drawSectionBox(
        canvas: Canvas,
        y: Float,
        width: Int,
        boxBg: Int,
        label: String,
        value: String,
        labelColor: Int,
        valueColor: Int,
        regular: Typeface,
        bold: Typeface,
        valueSizePx: Float = 40f
    ): Float {
        val boxHeight = 166f
        val rect = RectF(96f, y, width - 96f, y + boxHeight)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = boxBg }
        canvas.drawRoundRect(rect, 24f, 24f, paint)

        val contentWidth = width - 256
        drawText(
            canvas = canvas,
            text = label,
            x = 128f,
            y = y + 26f,
            width = contentWidth,
            color = labelColor,
            sizePx = 30f,
            typeface = regular,
            alignment = Layout.Alignment.ALIGN_CENTER
        )
        drawText(
            canvas = canvas,
            text = value,
            x = 128f,
            y = y + 86f,
            width = contentWidth,
            color = valueColor,
            sizePx = valueSizePx,
            typeface = bold,
            alignment = Layout.Alignment.ALIGN_CENTER
        )
        return y + boxHeight
    }

    private fun drawText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Int,
        color: Int,
        sizePx: Float,
        typeface: Typeface,
        alignment: Layout.Alignment
    ) {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = sizePx
            this.typeface = typeface
        }
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, tp, width)
            .setAlignment(alignment)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    fun saveToGallery(context: Context, bitmap: Bitmap, fileName: String): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$fileName.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/SarmayeManager"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        resolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        return uri
    }

    fun createShareIntent(context: Context, bitmap: Bitmap, fileName: String): Intent {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "$fileName.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
