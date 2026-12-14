package com.bookcranezo.ui.chooselanguage

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.Black
import androidx.compose.ui.graphics.Color.Companion.Transparent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookcranezo.R
import com.bookcranezo.ui.components.ContinueButton
import com.bookcranezo.ui.components.FrostedBox
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalConfiguration
import com.bookcranezo.ui.components.ScreenBackground
import com.bookcranezo.ui.components.Textview
import com.bookcranezo.ui.components.TextviewWithGradient
import com.bookcranezo.ui.chooselanguage.model.ChooseLanguageIntent
import com.bookcranezo.ui.chooselanguage.model.ChooseLanguageUiState
import com.bookcranezo.ui.chooselanguage.model.LanguageItem
import com.bookcranezo.ui.theme.*

@Preview(showBackground = true)
@Composable
fun ChooseLanguageScreen(
    vm: ChooseLanguageViewModel? = null,
) {
    val uiState = vm?.uiState?.collectAsStateWithLifecycle()?.value
        ?: ChooseLanguageUiState(languages = previewLanguages, selectedLanguageId = 1)

    LaunchedEffect(Unit) {
        vm?.onIntent(ChooseLanguageIntent.LoadLanguages)
    }

    val selectedLanguageId = uiState.selectedLanguageId
    val languages = uiState.languages

    ScreenBackground(darkImageRes = R.drawable.login_bg) {
        // --- 3. Screen Content Layout ---
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Header Texts
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = dimen_24, vertical = dimen_20)
            )
            {
                Textview(
                    text = stringResource(R.string.language_heading_1),
                    size = font_32,
                    color = appColors.textPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
                TextviewWithGradient(
                    text = stringResource(R.string.language_heading_2),
                    size = font_30,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(dimen_8))
                Textview(
                    text = stringResource(R.string.language_subtitle),
                    size = font_16,
                    color = appColors.textSecondary,
                    fontWeight = FontWeight.Normal
                )


                // Spacious area to show the crane hero illustration
                Spacer(modifier = Modifier.weight(1f))

                // Language options: see-through cards in the lower half only, scrolling inside it,
                // so the crane photo stays visible above
                val listHeight = (LocalConfiguration.current.screenHeightDp * 0.45f).dp
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = listHeight)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(dimen_10)
                ) {
                    languages.forEach { item ->
                        val isSelected = selectedLanguageId == item.id

                        FrostedBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    vm?.onIntent(ChooseLanguageIntent.SelectLanguage(item.id))
                                },
                            shape = RoundedCornerShape(dimen_16),
                            highlight = if (isSelected) LightYellow.copy(alpha = 0.22f) else Color.Unspecified
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = dimen_16, vertical = dimen_10),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Badge with Language character
                                Box(
                                    modifier = Modifier
                                        .size(dimen_44)
                                        .clip(RoundedCornerShape(dimen_12))
                                        .background(appColors.subtleFill)
                                        .border(
                                            width = dimen_1,
                                            color = appColors.subtleBorder,
                                            shape = RoundedCornerShape(dimen_12)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Textview(
                                        text = item.badge,
                                        size = font_18,
                                        color = if (isSelected) LightYellow else appColors.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.width(dimen_14))

                                // Name and Subtitle
                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Textview(
                                        text = item.name,
                                        size = font_16,
                                        color = appColors.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(dimen_2))
                                    Textview(
                                        text = item.subtitle,
                                        size = font_12,
                                        color = appColors.textSecondary
                                    )
                                }

                                // Selection Indicator
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(dimen_24)
                                            .background(
                                                brush = Brush.linearGradient(
                                                    listOf(
                                                        LightYellow,
                                                        DarkYellow
                                                    )
                                                ), shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = stringResource(R.string.common_selected),
                                            tint = Black,
                                            modifier = Modifier.size(dimen_14)
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(dimen_24)
                                            .border(
                                                width = dimen_1,
                                                color = appColors.textHint,
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(dimen_30))

                // Bottom Continue Button
                ContinueButton(
                    text = stringResource(R.string.common_continue),
                    onClick = {
                        vm?.onIntent(ChooseLanguageIntent.Continue)
                    }
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ChooseLanguageScreenPreview() {
    CranezoTheme {
        ChooseLanguageScreen()
    }
}

private val previewLanguages = listOf(
    LanguageItem(1, "Aa", "English", "Continue in English"),
    LanguageItem(2, "ఆ", "తెలుగు", "తెలుగులో కొనసాగించండి"),
    LanguageItem(3, "आ", "हिन्दी", "हिंदी में जारी रखें")
)
