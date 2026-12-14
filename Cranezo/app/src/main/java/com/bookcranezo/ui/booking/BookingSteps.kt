package com.bookcranezo.ui.booking

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookcranezo.R
import com.bookcranezo.ui.booking.components.BookingScaffold
import com.bookcranezo.ui.booking.components.BottomButtons
import com.bookcranezo.ui.booking.components.SelectableCard
import com.bookcranezo.ui.booking.components.SelectedCheck
import com.bookcranezo.ui.booking.model.BookingChoice
import com.bookcranezo.ui.booking.model.BookingIntent
import com.bookcranezo.ui.booking.model.BookingOptions
import com.bookcranezo.ui.booking.model.BookingUiState
import androidx.compose.runtime.saveable.rememberSaveable
import com.bookcranezo.ui.booking.model.DurationTypeOption
import com.bookcranezo.ui.booking.model.StartTypeOption
import com.bookcranezo.ui.components.GlassCard
import com.bookcranezo.ui.components.GlassDateField
import com.bookcranezo.ui.components.GlassFieldBox
import com.bookcranezo.ui.components.GlassInputField
import com.bookcranezo.ui.components.SearchInput
import com.bookcranezo.ui.components.Textview
import com.bookcranezo.ui.components.glassEffect
import com.bookcranezo.ui.cranes.components.CraneImage
import com.bookcranezo.ui.mainhome.components.IconBadge
import com.bookcranezo.ui.theme.*
import com.bookcranezo.utils.rupees
import java.util.Locale

private val previewOptions = BookingOptions(
    crane_types = listOf(
        BookingChoice(31, "Mobile Crane"), BookingChoice(32, "Tower Crane"),
        BookingChoice(33, "Crawler Crane"), BookingChoice(34, "Hydraulic Crane")
    ),
    capacities = listOf(
        BookingChoice(38, "20 Ton", "Suitable for small lifting tasks"),
        BookingChoice(39, "50 Ton", "Ideal for medium construction work")
    ),
    start_types = listOf(
        StartTypeOption("now", "Now", "Get a crane as soon as possible."),
        StartTypeOption("scheduled", "Schedule for later", "Pick a date and time that works for you.")
    ),
    duration_types = listOf(
        DurationTypeOption("hours", "Hours", "Select the number of hours (Minimum 4 hours)", min = 4, max = 12, default = 8),
        DurationTypeOption("full_day", "Full day", "Typically 8 hours per day", hours = 8),
        DurationTypeOption("days", "Multiple Days", "Select the number of days", min = 1, max = 30, default = 1),
        DurationTypeOption("months", "Monthly", "Select the number of months (30 days each)", min = 1, max = 6, default = 1)
    )
)

@Composable
private fun rememberState(vm: BookingViewModel?): BookingUiState =
    vm?.uiState?.collectAsStateWithLifecycle()?.value ?: BookingUiState(options = previewOptions)

// ---------------------------------------------------------------------------------------------
// "Not sure?" row and sheet. There is no API for it yet.
// ---------------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotSureRow() {
    var show by remember { mutableStateOf(false) }
    val context = LocalContext.current

    GlassCard(contentPadding = dimen_12, onClick = { show = true }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Info, contentDescription = null, tint = appColors.textSecondary, modifier = Modifier.size(dimen_20))
            Spacer(modifier = Modifier.width(dimen_12))
            Column(modifier = Modifier.weight(1f)) {
                Textview(stringResource(R.string.bk_not_sure), size = font_13, color = appColors.textPrimary, fontWeight = FontWeight.SemiBold)
                Textview(stringResource(R.string.bk_not_sure_subtitle), size = font_11, color = appColors.textSecondary)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = appColors.textSecondary)
        }
    }

    if (show) {
        val soon = { com.bookcranezo.ui.components.AppMessages.show(context.getString(R.string.tab_coming_soon)) }
        ModalBottomSheet(
            onDismissRequest = { show = false },
            shape = RoundedCornerShape(topStart = dimen_28, topEnd = dimen_28),
            containerColor = appColors.screenBottom
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = dimen_20)
                    .padding(bottom = dimen_16),
                verticalArrangement = Arrangement.spacedBy(dimen_10)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(icon = Icons.Default.Help, accent = AmberPrimary, size = dimen_36, filled = true)
                    Spacer(modifier = Modifier.width(dimen_12))
                    Column {
                        Textview(stringResource(R.string.bk_sheet_title), size = font_15, color = appColors.textPrimary, fontWeight = FontWeight.Bold)
                        Textview(stringResource(R.string.bk_sheet_subtitle), size = font_12, color = appColors.textSecondary)
                    }
                }
                SheetAction(Icons.Default.Chat, R.string.bk_sheet_chat, R.string.bk_sheet_chat_sub) { soon() }
                SheetAction(Icons.Default.Phone, R.string.bk_sheet_call, R.string.bk_sheet_call_sub) {
                    // No support number from the server yet: the dialer opens empty
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:")))
                }
                SheetAction(Icons.Default.ListAlt, R.string.bk_sheet_questions, R.string.bk_sheet_questions_sub) { soon() }
            }
        }
    }
}

@Composable
private fun SheetAction(icon: ImageVector, title: Int, subtitle: Int, onClick: () -> Unit) {
    GlassCard(contentPadding = dimen_12, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = appColors.textSecondary, modifier = Modifier.size(dimen_20))
            Spacer(modifier = Modifier.width(dimen_12))
            Column(modifier = Modifier.weight(1f)) {
                Textview(stringResource(title), size = font_13, color = appColors.textPrimary, fontWeight = FontWeight.SemiBold)
                Textview(stringResource(subtitle), size = font_11, color = appColors.textSecondary)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = appColors.textSecondary)
        }
    }
}

@Composable
private fun StepTitle(title: Int, subtitle: Int) {
    Column(modifier = Modifier.padding(top = dimen_4)) {
        Textview(stringResource(title), size = font_22, color = appColors.textPrimary, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(dimen_4))
        Textview(stringResource(subtitle), size = font_13, color = appColors.textSecondary)
    }
}

// ---------------------------------------------------------------------------------------------
// Step 1: crane type
// ---------------------------------------------------------------------------------------------

@Preview(showBackground = true, heightDp = 800)
@Composable
fun CraneTypeStep(vm: BookingViewModel? = null, onBack: () -> Unit = {}, onNext: () -> Unit = {}) {
    val state = rememberState(vm)
    LaunchedEffect(Unit) { if (state.options == null) vm?.onIntent(BookingIntent.LoadOptions) }

    BookingScaffold(
        onBack = onBack,
        step = 1,
        bottom = {
            BottomButtons(
                mainText = stringResource(R.string.common_continue),
                onMain = onNext,
                enabled = state.craneType != null
            )
        }
    ) {
        StepTitle(R.string.bk_type_title, R.string.bk_type_subtitle)
        state.options?.crane_types.orEmpty().chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(dimen_12)) {
                row.forEach { type ->
                    val selected = type.id == state.craneType
                    SelectableCard(
                        selected = selected,
                        onClick = { type.id?.let { vm?.onIntent(BookingIntent.SelectCraneType(it)) } },
                        modifier = Modifier.weight(1f).aspectRatio(1.25f).heightIn(min = dimen_132)
                    ) {
                        // The whole picture is shown (scaled down, never cropped) above the name strip
                        CraneImage(
                            path = type.image,
                            modifier = Modifier.matchParentSize(),
                            shape = RoundedCornerShape(dimen_16),
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                            imagePadding = androidx.compose.foundation.layout.PaddingValues(
                                start = dimen_8, end = dimen_8, top = dimen_8, bottom = dimen_36 + dimen_4
                            )
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .height(dimen_36)
                                .background(Color.Black.copy(alpha = 0.45f))
                                .padding(horizontal = dimen_10),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Textview(
                                text = type.name.orEmpty(),
                                size = font_13,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                        if (selected) SelectedCheck(Modifier.align(Alignment.TopEnd).padding(dimen_8))
                    }
                }
                if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
        NotSureRow()
    }
}

// ---------------------------------------------------------------------------------------------
// Step 2: capacity
// ---------------------------------------------------------------------------------------------

@Preview(showBackground = true, heightDp = 800)
@Composable
fun CapacityStep(vm: BookingViewModel? = null, onBack: () -> Unit = {}, onNext: () -> Unit = {}) {
    val state = rememberState(vm)

    BookingScaffold(
        onBack = onBack,
        step = 2,
        bottom = {
            Column(verticalArrangement = Arrangement.spacedBy(dimen_8)) {
                // what the chosen size is for and how heavy it is, always visible above the buttons
                val chosen = state.options?.capacities.orEmpty().firstOrNull { it.id == state.capacity }
                if (chosen != null) CapacityHint(chosen.name)
                BottomButtons(
                    mainText = stringResource(R.string.common_continue),
                    onMain = onNext,
                    onBack = onBack,
                    enabled = state.capacity != null
                )
            }
        }
    ) {
        StepTitle(R.string.bk_capacity_title, R.string.bk_capacity_subtitle)
        TypedTons(state) { vm?.onIntent(BookingIntent.SelectCapacity(it)) }
        // Small tiles, 3 per row: "16 Ton" with its class (Light ... Extra heavy) under it
        state.options?.capacities.orEmpty().chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(dimen_10)) {
                row.forEach { capacity ->
                    val selected = capacity.id == state.capacity
                    SelectableCard(
                        selected = selected,
                        onClick = { capacity.id?.let { vm?.onIntent(BookingIntent.SelectCapacity(it)) } },
                        modifier = Modifier
                            .weight(1f)
                            .height(dimen_64)
                    ) {
                        val tons = CapacityInfo.tons(capacity.name)
                        Column(modifier = Modifier.align(Alignment.Center).padding(horizontal = dimen_6), horizontalAlignment = Alignment.CenterHorizontally) {
                            Textview(
                                text = capacityLabel(capacity.name),
                                size = font_15,
                                color = if (selected) appColors.primaryText else appColors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                maxLines = 1
                            )
                            if (tons != null) {
                                Textview(
                                    text = stringResource(CapacityInfo.classOf(tons).label),
                                    size = font_10,
                                    color = appColors.textSecondary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                // keep the last row's tiles the same width as the others
                repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
        NotSureRow()
    }
}

/**
 * "Type the tons you need": picks that size, or the next bigger one when there is no crane of exactly that size.
 */
@Composable
private fun TypedTons(state: BookingUiState, onPick: (Int) -> Unit) {
    var typed by rememberSaveable { mutableStateOf("") }
    val sizes = state.options?.capacities.orEmpty()
        .mapNotNull { c -> CapacityInfo.tons(c.name)?.let { it to c } }
        .sortedBy { it.first }
    val wanted = typed.toDoubleOrNull()
    val match = wanted?.let { w -> sizes.firstOrNull { it.first >= w } }

    Column(verticalArrangement = Arrangement.spacedBy(dimen_6)) {
        GlassInputField(
            label = stringResource(R.string.bk_tons_label),
            value = typed,
            onValueChange = { v ->
                // Numbers only, with one decimal point
                val cleaned = v.filter { it.isDigit() || it == '.' }.take(6)
                if (cleaned.count { it == '.' } > 1) return@GlassInputField
                typed = cleaned
                val tons = cleaned.toDoubleOrNull() ?: return@GlassInputField
                sizes.firstOrNull { it.first >= tons }?.second?.id?.let(onPick)
            },
            placeholder = stringResource(R.string.bk_tons_hint),
            keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
        )
        if (wanted != null && sizes.isNotEmpty()) {
            if (match == null) {
                Textview(stringResource(R.string.bk_tons_too_big, capacityLabel(sizes.last().second.name)), size = font_12, color = AmberPrimary)
            } else if (match.first != wanted) {
                Textview(stringResource(R.string.bk_tons_next_size, capacityLabel(match.second.name)), size = font_12, color = appColors.textSecondary)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Step 3: location (phone GPS, or a typed address)
// ---------------------------------------------------------------------------------------------

@Preview(showBackground = true, heightDp = 800)
@Composable
fun LocationStep(vm: BookingViewModel? = null, onBack: () -> Unit = {}, onNext: () -> Unit = {}) {
    val state = rememberState(vm)
    var query by remember { mutableStateOf("") }
    val suggestions = vm?.suggestions?.collectAsStateWithLifecycle()?.value.orEmpty()
    val contact = vm?.siteContact?.collectAsStateWithLifecycle()?.value ?: Triple(false, "", "")
    val (forOther, contactName, contactPhone) = contact

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm?.onIntent(BookingIntent.LocateMe)
    }

    var showPicker by remember { mutableStateOf(false) }
    val context = LocalContext.current
    // first visit with nothing chosen: fetch the phone's position by itself when the permission is already given
    LaunchedEffect(Unit) {
        if (state.latitude == null &&
            androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) vm?.onIntent(BookingIntent.LocateMe)
    }
    if (showPicker) {
        LocationPickerDialog(
            initialLatitude = state.latitude, initialLongitude = state.longitude,
            suggestions = suggestions, onQuery = { vm?.suggestAddresses(it) }, onClearSuggestions = { vm?.clearSuggestions() },
            resolveAddress = { la, lo -> vm?.addressAt(la, lo) },
            onConfirm = { la, lo, address ->
                vm?.pickOnMap(la, lo, address)
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }

    BookingScaffold(
        onBack = onBack,
        step = 3,
        followKeyboard = false,
        bottom = {
            BottomButtons(
                mainText = stringResource(R.string.common_continue),
                onMain = onNext,
                onBack = onBack,
                // recomputed whenever the place or the contact changes (both are read above)
                enabled = state.latitude != null && state.siteAddress.isNotBlank() &&
                    (!forOther || (contactName.isNotBlank() && contactPhone.length == 10))
            )
        }
    ) {
        StepTitle(R.string.bk_location_title, R.string.bk_location_subtitle)

        SearchInput(
            value = query,
            onValueChange = {
                query = it
                vm?.suggestAddresses(it)
            },
            placeholder = stringResource(R.string.bk_search_location),
            isLoading = state.isLocating,
            onSearch = { vm?.onIntent(BookingIntent.SearchAddress(it)) }
        )
        // suggestions while typing: tap one to set the place
        if (suggestions.isNotEmpty()) {
            GlassCard(contentPadding = dimen_4, minHeight = dimen_40) {
                suggestions.forEach { s ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm?.pickSuggestion(s)
                            query = ""
                        }.padding(horizontal = dimen_12, vertical = dimen_10),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(dimen_18))
                        Spacer(modifier = Modifier.width(dimen_10))
                        Textview(s.label, size = font_13, color = appColors.textPrimary, maxLines = 2)
                    }
                }
            }
        }

        GlassCard(
            contentPadding = dimen_12,
            onClick = { permission.launch(Manifest.permission.ACCESS_FINE_LOCATION) }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon = Icons.Default.MyLocation, accent = AmberPrimary, size = dimen_36)
                Spacer(modifier = Modifier.width(dimen_12))
                Textview(
                    text = stringResource(R.string.bk_use_current_location),
                    size = font_14,
                    color = appColors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // the chosen spot on a map; tap it to move the pin
        LocationMapPreview(latitude = state.latitude, longitude = state.longitude, address = state.siteAddress, onOpen = { showPicker = true })

        GlassInputField(
            label = stringResource(R.string.bk_site_name),
            value = state.siteName,
            onValueChange = { vm?.onIntent(BookingIntent.SiteNameChanged(it)) },
            placeholder = stringResource(R.string.bk_site_name_hint),
            leftIcon = Icons.Default.LocationOn
        )
        GlassInputField(
            label = stringResource(R.string.bk_site_address),
            value = state.siteAddress,
            onValueChange = { vm?.onIntent(BookingIntent.AddressChanged(it)) },
            placeholder = stringResource(R.string.bk_site_address_hint),
            singleLine = false,
            minHeight = dimen_80
        )
        if (state.latitude != null) {
            Textview(
                text = String.format(Locale.US, "%.5f, %.5f", state.latitude, state.longitude ?: 0.0),
                size = font_11,
                color = appColors.textHint
            )
        }

        // Booking for someone else: the operator calls this person at the site
        GlassCard(contentPadding = dimen_12) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Textview(stringResource(R.string.rq_for_someone_else), size = font_14, color = appColors.textPrimary, fontWeight = FontWeight.Bold)
                    Textview(stringResource(R.string.rq_for_someone_else_sub), size = font_11, color = appColors.textSecondary)
                }
                androidx.compose.material3.Switch(
                    checked = forOther,
                    onCheckedChange = { vm?.setSiteContact(it, contactName, contactPhone) },
                    colors = androidx.compose.material3.SwitchDefaults.colors(checkedTrackColor = AmberPrimary)
                )
            }
            if (forOther) {
                Spacer(modifier = Modifier.height(dimen_10))
                GlassInputField(
                    label = stringResource(R.string.rq_contact_name), value = contactName,
                    onValueChange = { vm?.setSiteContact(true, it, contactPhone) },
                    placeholder = stringResource(R.string.rq_contact_name_hint), leftIcon = Icons.Default.Person, isRequired = true
                )
                Spacer(modifier = Modifier.height(dimen_10))
                GlassInputField(
                    label = stringResource(R.string.rq_contact_phone), value = contactPhone,
                    onValueChange = { vm?.setSiteContact(true, contactName, it) },
                    placeholder = "9876543210", leftIcon = Icons.Default.Phone, isRequired = true,
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Step 4: date and time
// ---------------------------------------------------------------------------------------------

@Composable
private fun StartOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    SelectableCard(selected = selected, onClick = onClick, modifier = Modifier.fillMaxWidth(), minHeight = dimen_76) {
        Row(modifier = Modifier.padding(dimen_14), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = icon, accent = AmberPrimary, size = dimen_36)
            Spacer(modifier = Modifier.width(dimen_12))
            Column(modifier = Modifier.weight(1f)) {
                Textview(title, size = font_14, color = appColors.textPrimary, fontWeight = FontWeight.Bold)
                Textview(subtitle, size = font_11, color = appColors.textSecondary)
            }
            RadioDot(selected)
        }
    }
}

@Composable
private fun RadioDot(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(dimen_20)
            .clip(CircleShape)
            .background(if (selected) AmberPrimary.copy(alpha = 0.10f) else Color.Transparent)
            .glassEffect(CircleShape, borderColor = if (selected) AmberPrimary.copy(alpha = 0.7f) else Color.Unspecified),
        contentAlignment = Alignment.Center
    ) {
        if (selected) Box(modifier = Modifier.size(dimen_10).clip(CircleShape).background(AmberPrimary))
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
fun DateTimeStep(vm: BookingViewModel? = null, onBack: () -> Unit = {}, onNext: () -> Unit = {}) {
    val state = rememberState(vm)
    val context = LocalContext.current
    val scheduled = state.startType == "scheduled"
    // "When" and "How long" are one step: the hours / days appear once Now or Schedule is tapped
    var picked by rememberSaveable { mutableStateOf(false) }

    BookingScaffold(
        onBack = onBack,
        step = 4,
        bottom = {
            BottomButtons(
                mainText = stringResource(R.string.common_continue),
                onMain = onNext,
                onBack = onBack,
                enabled = picked && (!scheduled || (state.date.isNotEmpty() && state.time.isNotEmpty()))
            )
        }
    ) {
        StepTitle(R.string.bk_when_title, R.string.bk_when_subtitle)

        state.options?.start_types.orEmpty().forEach { type ->
            StartOptionCard(
                icon = if (type.id == "now") Icons.Default.Bolt else Icons.Default.CalendarMonth,
                title = type.name.orEmpty(),
                subtitle = type.description.orEmpty(),
                selected = picked && type.id == state.startType,
                onClick = {
                    picked = true
                    type.id?.let { vm?.onIntent(BookingIntent.StartTypeChanged(it)) }
                }
            )
        }

        if (picked && scheduled) {
            Row(horizontalArrangement = Arrangement.spacedBy(dimen_12)) {
                GlassDateField(
                    label = stringResource(R.string.bk_date),
                    value = state.date,
                    placeholder = stringResource(R.string.bk_select_date),
                    onDateSelected = { vm?.onIntent(BookingIntent.DateChanged(it)) },
                    modifier = Modifier.weight(1f),
                    allowPastDates = false
                )
                Column(modifier = Modifier.weight(1f)) {
                    Textview(
                        stringResource(R.string.bk_time),
                        size = font_14,
                        color = appColors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = dimen_8)
                    )
                    GlassFieldBox(onClick = {
                        TimePickerDialog(
                            context, R.style.Theme_Cranezo_Picker,
                            { _, hour, minute ->
                                vm?.onIntent(BookingIntent.TimeChanged(String.format(Locale.US, "%02d:%02d", hour, minute)))
                            },
                            9, 0, false
                        ).show()
                    }) {
                        Textview(
                            text = state.time.ifEmpty { stringResource(R.string.bk_select_time) },
                            size = font_14,
                            color = if (state.time.isEmpty()) appColors.textHint else appColors.textPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )
                        Icon(Icons.Default.AccessTime, contentDescription = null, tint = appColors.textSecondary, modifier = Modifier.size(dimen_20))
                    }
                }
            }
            Textview(stringResource(R.string.bk_schedule_rule), size = font_11, color = appColors.textHint)
        }

        // How long (was step 5)
        if (picked) {
            Textview(
                stringResource(R.string.bk_duration_title), size = font_16, color = appColors.textPrimary, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = dimen_6)
            )
            DurationChoices(state, vm)
            StepEstimateCard(vm, state)
        }
    }
}

/** Hours (stepper), Full day, or Multiple days (stepper) */
@Composable
private fun DurationChoices(state: BookingUiState, vm: BookingViewModel?) {
    state.options?.duration_types.orEmpty().filter { it.id != "full_day" /* Full day is switched off: use Hours or Days */ }.forEach { type ->
        val selected = type.id == state.durationType
        SelectableCard(
            selected = selected,
            onClick = { type.id?.let { vm?.onIntent(BookingIntent.DurationTypeChanged(it)) } },
            modifier = Modifier.fillMaxWidth(),
            minHeight = dimen_64
        ) {
            Row(modifier = Modifier.padding(horizontal = dimen_14, vertical = dimen_10), verticalAlignment = Alignment.CenterVertically) {
                IconBadge(
                    icon = if (type.id == "hours") Icons.Default.AccessTime else Icons.Default.Today,
                    accent = AmberPrimary,
                    size = dimen_32
                )
                Spacer(modifier = Modifier.width(dimen_12))
                Column(modifier = Modifier.weight(1f)) {
                    Textview(type.name.orEmpty(), size = font_14, color = appColors.textPrimary, fontWeight = FontWeight.Bold)
                    Textview(type.description.orEmpty(), size = font_11, color = appColors.textSecondary, maxLines = 2)
                }
                when (type.id) {
                    "hours" -> Stepper(state.hours, type.min ?: 4, type.max ?: 12) { vm?.onIntent(BookingIntent.HoursChanged(it)) }
                    "days" -> Stepper(state.days, type.min ?: 1, type.max ?: 30) { vm?.onIntent(BookingIntent.DaysChanged(it)) }
                    "months" -> Stepper(state.months, type.min ?: 1, type.max ?: 6) { vm?.onIntent(BookingIntent.MonthsChanged(it)) }
                    else -> RadioDot(selected)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Step 5: duration (no longer in the flow: merged into the "When" step above)
// ---------------------------------------------------------------------------------------------

@Composable
private fun Stepper(value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .glassEffect(RoundedCornerShape(dimen_20))
            .padding(horizontal = dimen_8, vertical = dimen_4),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.Remove, contentDescription = null, tint = appColors.textPrimary,
            modifier = Modifier.size(dimen_20).clickable(enabled = value > min) { onChange(value - 1) }
        )
        Textview(
            text = value.toString(),
            size = font_14,
            color = appColors.textPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(dimen_32),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Icon(
            Icons.Default.Add, contentDescription = null, tint = appColors.textPrimary,
            modifier = Modifier.size(dimen_20).clickable(enabled = value < max) { onChange(value + 1) }
        )
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
fun DurationStep(vm: BookingViewModel? = null, onBack: () -> Unit = {}, onNext: () -> Unit = {}) {
    val state = rememberState(vm)

    // The estimate follows the choice: a silent search shows the price of the cheapest crane
    LaunchedEffect(state.durationType, state.hours, state.days, state.months) {
        vm?.onIntent(BookingIntent.EstimatePrice)
    }

    BookingScaffold(
        onBack = onBack,
        step = 5,
        bottom = {
            BottomButtons(
                mainText = stringResource(R.string.bk_find_cranes),
                onMain = onNext,
                onBack = onBack
            )
        }
    ) {
        StepTitle(R.string.bk_duration_title, R.string.bk_duration_subtitle)

        state.options?.duration_types.orEmpty().filter { it.id != "full_day" /* Full day is switched off: use Hours or Days */ }.forEach { type ->
            val selected = type.id == state.durationType
            SelectableCard(
                selected = selected,
                onClick = { type.id?.let { vm?.onIntent(BookingIntent.DurationTypeChanged(it)) } },
                modifier = Modifier.fillMaxWidth(),
                minHeight = dimen_76
            ) {
                Row(modifier = Modifier.padding(dimen_14), verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(
                        icon = if (type.id == "hours") Icons.Default.AccessTime else Icons.Default.Today,
                        accent = AmberPrimary,
                        size = dimen_36
                    )
                    Spacer(modifier = Modifier.width(dimen_12))
                    Column(modifier = Modifier.weight(1f)) {
                        Textview(type.name.orEmpty(), size = font_14, color = appColors.textPrimary, fontWeight = FontWeight.Bold)
                        Textview(type.description.orEmpty(), size = font_11, color = appColors.textSecondary)
                    }
                    when (type.id) {
                        "hours" -> Stepper(state.hours, type.min ?: 4, type.max ?: 12) { vm?.onIntent(BookingIntent.HoursChanged(it)) }
                        "days" -> Stepper(state.days, type.min ?: 1, type.max ?: 30) { vm?.onIntent(BookingIntent.DaysChanged(it)) }
                    "months" -> Stepper(state.months, type.min ?: 1, type.max ?: 6) { vm?.onIntent(BookingIntent.MonthsChanged(it)) }
                        else -> RadioDot(selected)
                    }
                }
            }
        }

        // Only when a crane was found: the server calculated this price
        state.estimate?.price?.let { price ->
            GlassCard(contentPadding = dimen_14) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(icon = Icons.Default.CurrencyRupee, accent = AmberPrimary, size = dimen_36, filled = true)
                    Spacer(modifier = Modifier.width(dimen_12))
                    Column(modifier = Modifier.weight(1f)) {
                        Textview(stringResource(R.string.bk_estimated_price), size = font_11, color = appColors.textSecondary)
                        Textview(
                            text = stringResource(R.string.bk_from_price, rupees(price.total_amount)),
                            size = font_20,
                            color = AmberPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Textview(
                            text = stringResource(R.string.bk_per_hour, rupees(price.hourly_rate)),
                            size = font_11,
                            color = appColors.textSecondary
                        )
                    }
                }
            }
        }
    }
}

/** Unwraps the activity behind a (locale-wrapped) context */
private fun android.content.Context.hostActivity(): androidx.activity.ComponentActivity? {
    var c: android.content.Context? = this
    while (c is android.content.ContextWrapper) {
        if (c is androidx.activity.ComponentActivity) return c
        c = c.baseContext
    }
    return null
}

/**
 * Step 4: a live estimate that follows the start time and duration. Crane hire for the hours chosen plus the
 * travel charge for the distance from the nearby cranes (first km free), from the same server estimate the
 * offer screen uses.
 */
@Composable
private fun StepEstimateCard(vm: BookingViewModel?, state: BookingUiState) {
    if (vm == null) return
    val activity = LocalContext.current.hostActivity() ?: return
    val rvm = remember(activity) {
        androidx.lifecycle.ViewModelProvider(activity)[com.bookcranezo.ui.booking.request.RequestViewModel::class.java]
    }
    val rs by rvm.ui.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(state.startType, state.date, state.time, state.durationType, state.hours, state.days, state.months) {
        kotlinx.coroutines.delay(400) // wait for the stepper to settle
        vm.requestBody()?.let { rvm.estimate(it) }
    }
    val e = rs.estimate
    // tap a card to book that many hours: "2 hrs this much, 3 hrs this much, you save this"
    val options = e?.hour_options.orEmpty()
    if (state.durationType == "hours" && options.any { (it.discount_amount ?: 0.0) > 0 }) {
        com.bookcranezo.ui.cranes.components.HourPriceStrip(options, selected = state.hours) {
            vm.onIntent(BookingIntent.HoursChanged(it))
        }
        Spacer(modifier = Modifier.height(dimen_10))
    }
    GlassCard(contentPadding = dimen_14) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = Icons.Default.CurrencyRupee, accent = AmberPrimary, size = dimen_36, filled = true)
            Spacer(modifier = Modifier.width(dimen_12))
            Column(modifier = Modifier.weight(1f)) {
                Textview(stringResource(R.string.est_title), size = font_11, color = appColors.textSecondary)
                when {
                    rs.estimating || (e == null && !rs.estimateFailed) ->
                        Textview(stringResource(R.string.est_calculating), size = font_14, color = appColors.textPrimary)
                    e == null -> Textview(stringResource(R.string.est_unavailable), size = font_12, color = appColors.textSecondary)
                    (e.found ?: 0) == 0 -> Textview(stringResource(R.string.est_none), size = font_12, color = appColors.textSecondary)
                    else -> {
                        val range = e.total_range ?: e.price_range
                        val min = range?.min ?: 0.0
                        val max = range?.max ?: min
                        Textview(
                            if (max > min) stringResource(R.string.est_range, rupees(min), rupees(max)) else rupees(min),
                            size = font_20, color = AmberPrimary, fontWeight = FontWeight.Bold
                        )
                        Textview(
                            stringResource(
                                R.string.est_detail,
                                e.hours ?: state.hours,
                                com.bookcranezo.ui.finance.trimNumber(e.nearest_km ?: 0.0),
                                com.bookcranezo.ui.finance.trimNumber(e.free_km ?: 7.0)
                            ),
                            size = font_11, color = appColors.textSecondary
                        )
                    }
                }
            }
        }
    }
}
