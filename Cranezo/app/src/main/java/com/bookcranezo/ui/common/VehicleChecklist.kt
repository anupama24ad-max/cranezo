package com.bookcranezo.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.bookcranezo.R
import com.bookcranezo.api.isRequestCallSuspendSuccess
import com.bookcranezo.ui.components.Textview
import com.bookcranezo.ui.components.glassEffect
import com.bookcranezo.ui.theme.*
import com.bookcranezo.utils.AppMethods
import org.json.JSONObject

/** One vehicle an operator can drive (dropdown type 16; the admin manages the list). */
data class VehicleType(val id: Int? = null, val dropdownName: String? = null)

private const val DROPDOWN_VEHICLES = 16

/** "Which vehicles can you drive?" with one check box per vehicle. Shows nothing until the list has loaded. */
@Composable
fun VehicleChecklist(selected: List<Int>, onChange: (List<Int>) -> Unit, modifier: Modifier = Modifier) {
    val deps = rememberAppDeps()
    val vehicles by produceState(emptyList<VehicleType>()) {
        deps.repository().vehicleTypesApi(AppMethods.getToken(deps.session()), JSONObject().put("type", DROPDOWN_VEHICLES))
            .isRequestCallSuspendSuccess(success = { value = it?.data.orEmpty() })
    }
    if (vehicles.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(dimen_6)) {
        Textview(
            text = stringResource(R.string.vehicles_title),
            size = font_14,
            color = appColors.textPrimary,
            fontWeight = FontWeight.SemiBold
        )
        vehicles.forEach { vehicle ->
            val id = vehicle.id ?: return@forEach
            val ticked = id in selected
            val toggle = { onChange(if (ticked) selected - id else selected + id) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassEffect(RoundedCornerShape(dimen_12), inset = true)
                    .clickable { toggle() }
                    .padding(end = dimen_12),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = ticked,
                    onCheckedChange = { toggle() },
                    colors = CheckboxDefaults.colors(checkedColor = AmberPrimary, checkmarkColor = Color.Black)
                )
                Textview(text = vehicle.dropdownName.orEmpty(), size = font_13, color = appColors.textPrimary)
            }
        }
    }
}
