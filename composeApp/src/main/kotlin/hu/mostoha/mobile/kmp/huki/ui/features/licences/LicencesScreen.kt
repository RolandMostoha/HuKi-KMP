package hu.mostoha.mobile.kmp.huki.ui.features.licences

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.features.licences.LicencesUiEffects
import hu.mostoha.mobile.kmp.huki.features.licences.LicencesUiEvents
import hu.mostoha.mobile.kmp.huki.features.licences.LicencesViewModel
import hu.mostoha.mobile.kmp.huki.model.domain.Licence
import hu.mostoha.mobile.kmp.huki.model.domain.ThemeMode
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.theme.dividerColor
import hu.mostoha.mobile.kmp.huki.ui.components.ScreenViewEffect
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.openUrl
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LicencesScreen(
    onBack: () -> Unit,
    onLocationIqClicked: () -> Unit,
    viewModel: LicencesViewModel = koinViewModel(),
) {
    ScreenViewEffect { viewModel.onEvent(LicencesUiEvents.ScreenViewed) }
    LicencesContent(
        licencesUiEffects = viewModel.licencesUiEffects,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        onLocationIqClicked = onLocationIqClicked,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LicencesContent(
    licencesUiEffects: Flow<LicencesUiEffects>,
    onEvent: (LicencesUiEvents) -> Unit,
    onBack: () -> Unit,
    onLocationIqClicked: () -> Unit,
) {
    val context = LocalContext.current
    LaunchedEffect(licencesUiEffects) {
        licencesUiEffects.collect { effect ->
            when (effect) {
                is LicencesUiEffects.OpenUrl -> context.openUrl(effect.url)
                LicencesUiEffects.NavigateToLocationIq -> onLocationIqClicked()
            }
        }
    }
    val backgroundColor = MaterialTheme.colorScheme.surfaceVariant
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag(TestTags.LICENCES_SCREEN_ROOT),
        containerColor = backgroundColor,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = mokoString(SharedRes.strings.licences_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(
                        modifier = Modifier.testTag(TestTags.LICENCES_BACK_BUTTON),
                        onClick = onBack,
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_back),
                            contentDescription = mokoString(SharedRes.strings.licences_a11y_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = backgroundColor),
            )
        },
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                )
                .verticalScroll(rememberScrollState())
                .padding(top = Dimens.Medium, bottom = innerPadding.calculateBottomPadding() + Dimens.ExtraLarge),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.Large),
                shape = RoundedCornerShape(Dimens.Large),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 0.5.dp,
            ) {
                Column {
                    Licence.entries.forEachIndexed { index, licence ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = Dimens.Large + Dimens.IconContainer + Dimens.Large),
                                color = MaterialTheme.colorScheme.dividerColor,
                            )
                        }
                        LicenceRow(licence = licence, onClick = { onEvent(LicencesUiEvents.LicenceClicked(licence)) })
                    }
                }
            }
        }
    }
}

@Composable
private fun LicenceRow(licence: Licence, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(TestTags.licenceRow(licence.name))
            .padding(horizontal = Dimens.Large, vertical = Dimens.Medium),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Large),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(Dimens.IconContainer)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(SharedRes.images.ic_link.drawableResId),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = licence.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = mokoString(licence.usage),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = licence.displayUrl,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Preview
@Composable
private fun LicencesContentPreview() {
    HuKiTheme {
        LicencesContent(
            licencesUiEffects = emptyFlow(),
            onEvent = {},
            onBack = {},
            onLocationIqClicked = {},
        )
    }
}

@Preview
@Composable
private fun LicencesContentDarkPreview() {
    HuKiTheme(themeMode = ThemeMode.DARK) {
        LicencesContent(
            licencesUiEffects = emptyFlow(),
            onEvent = {},
            onBack = {},
            onLocationIqClicked = {},
        )
    }
}
