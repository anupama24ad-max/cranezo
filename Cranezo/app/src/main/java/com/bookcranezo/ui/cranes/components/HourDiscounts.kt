package com.bookcranezo.ui.cranes.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import com.bookcranezo.R
import com.bookcranezo.ui.components.GlassInputField
import com.bookcranezo.ui.components.Textview
import com.bookcranezo.ui.cranes.model.DiscountRow
import com.bookcranezo.ui.cranes.model.HourPrice
import com.bookcranezo.ui.mainhome.components.SuccessGreen
import com.bookcranezo.ui.theme.*
import com.bookcranezo.utils.rupees

/** Same rule as the server: the tier with the most hours that the booking reaches */
private fun previewPrice(rate: Double, rows: List<DiscountRow>, hours: Int): HourPrice {
    val regular = rate * hours
    val tier = rows.mapNotNull { row ->
        val h = row.hours.toIntOrNull()
        val v = row.value.toDoubleOrNull()
        if (h != null && v != null && h <= hours) Triple(h, row.type, v) else null
    }.maxByOrNull { it.first }
    val off = when {
        tier == null -> 0.0
        tier.second == DiscountRow.PERCENT -> regular * tier.third / 100.0
        else -> minOf(tier.third, regular)
    }
    return HourPrice(hours = hours, regular_price = regular, discount_amount = off, price = regular - off)
}

/** Add / Edit Crane: "book longer, pay less" rows, with the prices customers will see underneath */
@Composable
fun HourDiscountEditor(rate: String, minimumHours: String, rows: List<DiscountRow>, onChange: (List<DiscountRow>) -> Unit) {
    val minimum = maxOf(2, minimumHours.toIntOrNull() ?: 4)
    fun update(index: Int, row: DiscountRow) = onChange(rows.mapIndexed { i, old -> if (i == index) row else old })

    Column(verticalArrangement = Arrangement.spacedBy(dimen_10)) {
        Textview(stringResource(R.string.disc_title), size = font_14, color = appColors.textPrimary, fontWeight = FontWeight.Bold)
        Textview(stringResource(R.string.disc_hint), size = font_12, color = appColors.textSecondary)

        rows.forEachIndexed { index, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(dimen_10), verticalAlignment = Alignment.Bottom) {
                GlassInputField(
                    label = stringResource(R.string.disc_from_hours),
                    value = row.hours,
                    onValueChange = { v -> update(index, row.copy(hours = v.filter { it.isDigit() }.take(3))) },
                    placeholder = "",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
                GlassInputField(
                    label = stringResource(if (row.type == DiscountRow.PERCENT) R.string.disc_percent_off else R.string.disc_amount_off),
                    value = row.value,
                    onValueChange = { v ->
                        val cleaned = v.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1) update(index, row.copy(value = cleaned))
                    },
                    placeholder = "",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(dimen_8), verticalAlignment = Alignment.CenterVertically) {
                TypeChip("%", row.type == DiscountRow.PERCENT) { update(index, row.copy(type = DiscountRow.PERCENT)) }
                TypeChip("₹", row.type == DiscountRow.AMOUNT) { update(index, row.copy(type = DiscountRow.AMOUNT)) }
                Textview(
                    stringResource(R.string.disc_remove), size = font_13, color = appColors.textSecondary,
                    modifier = Modifier.clickable { onChange(rows.filterIndexed { i, _ -> i != index }) }.padding(dimen_8)
                )
            }
        }

        if (rows.size < 10) {
            Textview(
                stringResource(R.string.disc_add), size = font_14, color = AmberPrimary, fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clickable {
                        val last = maxOf(minimum, rows.mapNotNull { it.hours.toIntOrNull() }.maxOrNull() ?: minimum)
                        onChange(rows + DiscountRow(hours = (last + 1).toString()))
                    }
                    .padding(vertical = dimen_6)
            )
        }

        val hourly = rate.toDoubleOrNull() ?: 0.0
        if (hourly > 0 && rows.any { it.value.isNotBlank() }) {
            Textview(stringResource(R.string.disc_customers_see), size = font_12, color = appColors.textSecondary)
            val hours = (listOf(minimum) + rows.mapNotNull { it.hours.toIntOrNull() }.filter { it > minimum }).distinct().sorted()
            HourPriceStrip(hours.map { previewPrice(hourly, rows, it) })
        }
    }
}

@Composable
private fun TypeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Textview(
        label, size = font_15, fontWeight = FontWeight.Bold,
        color = if (selected) appColors.textPrimary else appColors.textSecondary,
        modifier = Modifier
            .clip(RoundedCornerShape(dimen_10))
            .background(if (selected) AmberPrimary.copy(alpha = 0.22f) else appColors.subtleFill)
            .clickable(onClick = onClick)
            .padding(horizontal = dimen_16, vertical = dimen_8)
    )
}

/**
 * "2 hrs ₹500 · 3 hrs ₹712 (save ₹38)". With [onSelect] the customer taps a card to choose that many hours.
 */
@Composable
fun HourPriceStrip(prices: List<HourPrice>, selected: Int? = null, onSelect: ((Int) -> Unit)? = null) {
    Row(
        // every card is as tall as the tallest one (only discounted cards have a "Save" line)
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(dimen_8)
    ) {
        prices.forEach { p ->
            val hours = p.hours ?: return@forEach
            val isSelected = hours == selected
            val saving = p.discount_amount ?: 0.0
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(dimen_12))
                    .background(if (isSelected) AmberPrimary.copy(alpha = 0.22f) else appColors.subtleFill)
                    .then(if (onSelect != null) Modifier.clickable { onSelect(hours) } else Modifier)
                    .padding(horizontal = dimen_14, vertical = dimen_10),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Textview(stringResource(R.string.disc_hours, hours), size = font_12, color = appColors.textSecondary)
                Textview(rupees(p.price), size = font_15, color = appColors.textPrimary, fontWeight = FontWeight.Bold)
                if (saving > 0) {
                    Textview(stringResource(R.string.disc_save, rupees(saving)), size = font_11, color = SuccessGreen, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
