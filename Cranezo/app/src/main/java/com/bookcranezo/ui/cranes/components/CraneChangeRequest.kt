package com.bookcranezo.ui.cranes.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import com.bookcranezo.R
import com.bookcranezo.api.isRequestCallSuspendSuccess
import com.bookcranezo.ui.common.rememberAppDeps
import com.bookcranezo.ui.components.CommonGradientButton
import com.bookcranezo.ui.components.GlassInputField
import com.bookcranezo.ui.components.Textview
import com.bookcranezo.ui.components.glassEffect
import com.bookcranezo.ui.theme.*
import com.bookcranezo.utils.AppMethods
import kotlinx.coroutines.launch
import org.json.JSONObject

/** A request the owner sent about a crane. status: 0 waiting, 1 approved, 2 rejected. */
data class CraneChange(
    val id: String? = null,
    val type: String? = null,
    val status: Int? = null,
    val admin_note: String? = null,
    val popup_message: String? = null
)

/** The owner a crane is going to, found by mobile number. */
data class NewOwner(
    val id: String? = null,
    val member_id: String? = null,
    val full_name: String? = null,
    val company_name: String? = null,
    val mobile_number: String? = null,
    val city: String? = null
)

private const val DELETE = "delete"
private const val TRANSFER = "transfer"
private const val OTHER = "other"

@Composable
private fun typeTitle(type: String?): String = stringResource(
    when (type) {
        DELETE -> R.string.cr_delete
        TRANSFER -> R.string.cr_transfer
        else -> R.string.cr_other
    }
)

/**
 * Bottom of Crane Details: "Delete or change owner". Our team reviews every request, so while one is
 * waiting the button is replaced by a note.
 */
@Composable
fun CraneChangeSection(craneId: String) {
    val deps = rememberAppDeps()
    var latest by remember { mutableStateOf<CraneChange?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var showSheet by remember { mutableStateOf(false) }
    var popup by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(craneId, reload) {
        deps.repository().craneChangeListApi(AppMethods.getToken(deps.session()), JSONObject().put("crane_id", craneId))
            .isRequestCallSuspendSuccess(success = {
                latest = it?.data?.firstOrNull()
                loaded = true
            })
    }

    val waiting = latest?.takeIf { it.status == 0 }
    if (waiting != null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassEffect(RoundedCornerShape(dimen_12), backgroundColor = AmberPrimary.copy(alpha = 0.12f))
                .padding(dimen_12)
        ) {
            Textview(text = typeTitle(waiting.type), size = font_14, color = appColors.textPrimary, fontWeight = FontWeight.SemiBold)
            Textview(text = stringResource(R.string.cr_waiting), size = font_12, color = appColors.textSecondary)
        }
    } else {
        latest?.takeIf { it.status == 2 && !it.admin_note.isNullOrBlank() }?.let {
            Textview(text = stringResource(R.string.cr_rejected, it.admin_note.orEmpty()), size = font_12, color = appColors.textSecondary)
        }
        CommonGradientButton(
            text = stringResource(R.string.cr_button),
            gradientColors = listOf(Color(0xFFEF4444).copy(alpha = 0.16f), Color(0xFFEF4444).copy(alpha = 0.16f)),
            textColor = Color(0xFFEF4444),
            textSize = font_14,
            enabled = loaded,
            modifier = Modifier.fillMaxWidth(),
            onClick = { showSheet = true }
        )
    }

    if (showSheet) {
        CraneChangeSheet(
            craneId = craneId,
            onDismiss = { showSheet = false },
            onSent = { message ->
                showSheet = false
                popup = message
                reload++
            }
        )
    }

    popup?.let { message ->
        AlertDialog(
            onDismissRequest = { popup = null },
            title = { Textview(text = stringResource(R.string.cr_sent_title), size = font_18, color = appColors.textPrimary, fontWeight = FontWeight.Bold) },
            text = { Textview(text = message, size = font_14, color = appColors.textSecondary) },
            confirmButton = {
                TextButton(onClick = { popup = null }) {
                    Textview(text = stringResource(R.string.cr_ok), size = font_14, color = AmberPrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CraneChangeSheet(craneId: String, onDismiss: () -> Unit, onSent: (String) -> Unit) {
    val deps = rememberAppDeps()
    val scope = rememberCoroutineScope()
    var type by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var newOwner by remember { mutableStateOf<NewOwner?>(null) }
    var message by remember { mutableStateOf("") }
    var agreed by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val sentMessage = stringResource(R.string.cr_sent_message)
    val genericError = stringResource(R.string.crane_msg_generic_error)

    // The new owner's details fill in by themselves once the full number is typed
    LaunchedEffect(type, mobile) {
        newOwner = null
        error = null
        if (type != TRANSFER || mobile.length != 10) return@LaunchedEffect
        deps.repository().newOwnerApi(AppMethods.getToken(deps.session()), JSONObject().put("mobile_number", mobile))
            .isRequestCallSuspendSuccess(
                success = { newOwner = it?.data },
                failure = { _, _, text -> error = text?.takeIf { t -> t.isNotBlank() } ?: genericError })
    }

    val ready = when (type) {
        DELETE -> agreed
        TRANSFER -> newOwner != null
        OTHER -> message.isNotBlank()
        else -> false
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = dimen_16)
                .padding(bottom = dimen_16),
            verticalArrangement = Arrangement.spacedBy(dimen_10)
        ) {
            Textview(text = stringResource(R.string.cr_title), size = font_18, color = appColors.textPrimary, fontWeight = FontWeight.Bold)

            listOf(
                DELETE to R.string.cr_delete_hint,
                TRANSFER to R.string.cr_transfer_hint,
                OTHER to R.string.cr_other_hint
            ).forEach { (id, hint) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassEffect(
                            RoundedCornerShape(dimen_12),
                            backgroundColor = if (type == id) AmberPrimary.copy(alpha = 0.14f) else Color.Unspecified
                        )
                        .clickable { type = id }
                        .padding(vertical = dimen_6, horizontal = dimen_6),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = type == id, onClick = { type = id }, colors = RadioButtonDefaults.colors(selectedColor = AmberPrimary))
                    Column {
                        Textview(text = typeTitle(id), size = font_14, color = appColors.textPrimary, fontWeight = FontWeight.SemiBold)
                        Textview(text = stringResource(hint), size = font_12, color = appColors.textSecondary)
                    }
                }
            }

            if (type == DELETE) {
                Textview(text = stringResource(R.string.cr_delete_warning), size = font_13, color = Color(0xFFEF4444))
                Row(modifier = Modifier.fillMaxWidth().clickable { agreed = !agreed }, verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = agreed, onCheckedChange = { agreed = it }, colors = CheckboxDefaults.colors(checkedColor = AmberPrimary, checkmarkColor = Color.Black))
                    Textview(text = stringResource(R.string.cr_delete_agree), size = font_13, color = appColors.textPrimary)
                }
            }

            if (type == TRANSFER) {
                GlassInputField(
                    label = stringResource(R.string.cr_new_owner_mobile),
                    value = mobile,
                    onValueChange = { mobile = it.filter { c -> c.isDigit() }.take(10) },
                    placeholder = stringResource(R.string.cr_new_owner_mobile_hint),
                    keyboardType = KeyboardType.Number,
                    isRequired = true
                )
                newOwner?.let { owner ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassEffect(RoundedCornerShape(dimen_12), backgroundColor = Color(0xFF22C55E).copy(alpha = 0.12f))
                            .padding(dimen_12)
                    ) {
                        Textview(
                            text = owner.full_name?.takeIf { it.isNotBlank() } ?: owner.company_name.orEmpty(),
                            size = font_15,
                            color = appColors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Textview(
                            text = listOfNotNull(owner.company_name, owner.member_id, owner.mobile_number, owner.city)
                                .filter { it.isNotBlank() }.joinToString(" · "),
                            size = font_12,
                            color = appColors.textSecondary
                        )
                    }
                }
            }

            if (type.isNotEmpty()) {
                GlassInputField(
                    label = stringResource(if (type == OTHER) R.string.cr_message else R.string.cr_note),
                    value = message,
                    onValueChange = { message = it.take(1000) },
                    placeholder = stringResource(R.string.cr_message_hint),
                    singleLine = false,
                    isRequired = type == OTHER
                )
            }

            error?.let { Textview(text = it, size = font_13, color = Color(0xFFEF4444)) }

            CommonGradientButton(
                text = stringResource(R.string.cr_send),
                gradientColors = listOf(AmberPrimary, AmberSecondary, AmberDark),
                textColor = Color.Black,
                enabled = ready && !busy,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    busy = true
                    error = null
                    val body = JSONObject().put("crane_id", craneId).put("type", type)
                    if (type == TRANSFER) body.put("new_owner_mobile", mobile)
                    if (message.isNotBlank()) body.put("message", message.trim())
                    scope.launch {
                        deps.repository().craneChangeCreateApi(AppMethods.getToken(deps.session()), body)
                            .isRequestCallSuspendSuccess(
                                success = { onSent(sentMessage) },
                                failure = { _, _, text -> error = text?.takeIf { t -> t.isNotBlank() } ?: genericError })
                        busy = false
                    }
                }
            )
        }
    }
}
