package hu.mostoha.mobile.kmp.huki.ui.features.menu

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.features.menu.MenuUiEffects
import hu.mostoha.mobile.kmp.huki.features.menu.MenuUiEvents
import hu.mostoha.mobile.kmp.huki.features.menu.MenuUiState
import hu.mostoha.mobile.kmp.huki.features.menu.MenuViewModel
import hu.mostoha.mobile.kmp.huki.model.domain.SupportAnimal
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.theme.dividerColor
import hu.mostoha.mobile.kmp.huki.ui.components.ScreenViewEffect
import hu.mostoha.mobile.kmp.huki.ui.components.TopBarNavigationButton
import hu.mostoha.mobile.kmp.huki.ui.components.VersionPill
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoColor
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.openUrl
import hu.mostoha.mobile.kmp.huki.util.resolveMoko
import hu.mostoha.mobile.kmp.huki.util.sendEmail
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MenuScreen(
    onBack: () -> Unit,
    onSettingsClicked: () -> Unit,
    onRoutePlannerClicked: () -> Unit,
    onRoundTripWizardClicked: () -> Unit,
    onAiRoutePlannerClicked: () -> Unit,
    onDiscoverClicked: () -> Unit,
    onGpxCollectionClicked: () -> Unit,
    onOfflineAreasClicked: () -> Unit,
    onGpxGuideClicked: () -> Unit,
    onOfflineGuideClicked: () -> Unit,
    onTrailSymbolsGuideClicked: () -> Unit,
    onQuickGuideClicked: () -> Unit,
    onPlaceHistoryClicked: () -> Unit,
    onLicencesClicked: () -> Unit,
    onSupportClicked: () -> Unit,
    isClosable: Boolean = false,
    viewModel: MenuViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ScreenViewEffect { viewModel.onEvent(MenuUiEvents.ScreenViewed) }
    MenuContent(
        uiState = uiState,
        menuUiEffects = viewModel.menuUiEffects,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        isClosable = isClosable,
        onSettingsClicked = onSettingsClicked,
        onRoutePlannerClicked = onRoutePlannerClicked,
        onRoundTripWizardClicked = onRoundTripWizardClicked,
        onAiRoutePlannerClicked = onAiRoutePlannerClicked,
        onDiscoverClicked = onDiscoverClicked,
        onGpxCollectionClicked = onGpxCollectionClicked,
        onOfflineAreasClicked = onOfflineAreasClicked,
        onGpxGuideClicked = onGpxGuideClicked,
        onOfflineGuideClicked = onOfflineGuideClicked,
        onTrailSymbolsGuideClicked = onTrailSymbolsGuideClicked,
        onQuickGuideClicked = onQuickGuideClicked,
        onPlaceHistoryClicked = onPlaceHistoryClicked,
        onLicencesClicked = onLicencesClicked,
        onSupportClicked = onSupportClicked,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MenuContent(
    uiState: MenuUiState,
    menuUiEffects: Flow<MenuUiEffects>,
    onEvent: (MenuUiEvents) -> Unit,
    onBack: () -> Unit,
    onSettingsClicked: () -> Unit,
    onRoutePlannerClicked: () -> Unit,
    onRoundTripWizardClicked: () -> Unit,
    onAiRoutePlannerClicked: () -> Unit,
    onDiscoverClicked: () -> Unit,
    onGpxCollectionClicked: () -> Unit,
    onOfflineAreasClicked: () -> Unit,
    onGpxGuideClicked: () -> Unit,
    onOfflineGuideClicked: () -> Unit,
    onTrailSymbolsGuideClicked: () -> Unit,
    onQuickGuideClicked: () -> Unit,
    onPlaceHistoryClicked: () -> Unit,
    onLicencesClicked: () -> Unit,
    onSupportClicked: () -> Unit,
    isClosable: Boolean = false,
) {
    val context = LocalContext.current
    LaunchedEffect(menuUiEffects) {
        menuUiEffects.collect { effect ->
            when (effect) {
                MenuUiEffects.NavigateBack -> onBack()
                MenuUiEffects.NavigateToSettings -> onSettingsClicked()
                MenuUiEffects.NavigateToRoutePlanner -> onRoutePlannerClicked()
                MenuUiEffects.NavigateToRoundTripWizard -> onRoundTripWizardClicked()
                MenuUiEffects.NavigateToAiRoutePlanner -> onAiRoutePlannerClicked()
                MenuUiEffects.NavigateToDiscover -> onDiscoverClicked()
                MenuUiEffects.NavigateToPlaceHistory -> onPlaceHistoryClicked()
                MenuUiEffects.NavigateToGpxCollection -> onGpxCollectionClicked()
                MenuUiEffects.NavigateToOfflineAreas -> onOfflineAreasClicked()
                MenuUiEffects.NavigateToGpxGuide -> onGpxGuideClicked()
                MenuUiEffects.NavigateToOfflineGuide -> onOfflineGuideClicked()
                MenuUiEffects.NavigateToTrailSymbolsGuide -> onTrailSymbolsGuideClicked()
                MenuUiEffects.NavigateToQuickGuide -> onQuickGuideClicked()
                MenuUiEffects.NavigateToLicences -> onLicencesClicked()
                MenuUiEffects.NavigateToSupport -> onSupportClicked()
                is MenuUiEffects.OpenUrl -> context.openUrl(context.resolveMoko(effect.urlRes))
                is MenuUiEffects.SendEmail -> context.sendEmail(
                    email = context.resolveMoko(effect.emailRes),
                    subject = context.resolveMoko(SharedRes.strings.menu_email_subject_android),
                )
            }
        }
    }
    val backgroundColor = MaterialTheme.colorScheme.surfaceVariant
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .testTag(TestTags.MENU_SCREEN_ROOT),
        containerColor = backgroundColor,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    TopBarNavigationButton(
                        isClose = isClosable,
                        backContentDescription = mokoString(SharedRes.strings.menu_a11y_back),
                        onClick = { onEvent(MenuUiEvents.BackClicked) },
                        modifier = Modifier.testTag(TestTags.MENU_BACK_BUTTON),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = backgroundColor,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(bottom = Dimens.ExtraLarge),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MenuHero(versionName = uiState.versionName)
            MenuSupportSection(
                supporterAnimal = uiState.supporterAnimal,
                onClick = { onEvent(MenuUiEvents.SupportClicked) },
                modifier = Modifier.padding(start = Dimens.Large, end = Dimens.Large, bottom = Dimens.Large),
            )
            MenuCard {
                MenuRow(
                    title = mokoString(SharedRes.strings.menu_item_settings),
                    valueText = null,
                    contentDescription = mokoString(SharedRes.strings.menu_a11y_open_settings),
                    testTag = TestTags.MENU_ROW_SETTINGS,
                    onClick = { onEvent(MenuUiEvents.SettingsClicked) },
                    description = mokoString(SharedRes.strings.menu_item_settings_description),
                    iconBackgroundColor = mokoColor(SharedRes.colors.primary),
                ) {
                    TintedRowIcon(
                        drawableResId = R.drawable.ic_settings,
                        tint = mokoColor(SharedRes.colors.onPrimary),
                    )
                }
                MenuRowDivider()
                MenuRow(
                    title = mokoString(SharedRes.strings.menu_item_route_planner),
                    valueText = null,
                    contentDescription = mokoString(SharedRes.strings.menu_a11y_open_route_planner),
                    testTag = TestTags.MENU_ROW_ROUTE_PLANNER,
                    onClick = { onEvent(MenuUiEvents.RoutePlannerClicked) },
                    description = mokoString(SharedRes.strings.menu_item_route_planner_description),
                    iconBackgroundColor = mokoColor(SharedRes.colors.primary),
                ) {
                    TintedRowIcon(
                        drawableResId = R.drawable.ic_route,
                        tint = mokoColor(SharedRes.colors.onPrimary),
                    )
                }
                MenuRowDivider()
                MenuRow(
                    title = mokoString(SharedRes.strings.menu_item_round_trip_wizard),
                    valueText = null,
                    contentDescription = mokoString(SharedRes.strings.menu_a11y_open_round_trip_wizard),
                    testTag = TestTags.MENU_ROW_ROUND_TRIP_WIZARD,
                    onClick = { onEvent(MenuUiEvents.RoundTripWizardClicked) },
                    description = mokoString(SharedRes.strings.menu_item_round_trip_wizard_description),
                    iconBackgroundColor = mokoColor(SharedRes.colors.primary),
                ) {
                    TintedRowIcon(
                        drawableResId = R.drawable.ic_cycle,
                        tint = mokoColor(SharedRes.colors.onPrimary),
                    )
                }
                MenuRowDivider()
                MenuRow(
                    title = mokoString(SharedRes.strings.menu_item_ai_route_planner),
                    valueText = null,
                    contentDescription = mokoString(SharedRes.strings.menu_a11y_open_ai_route_planner),
                    testTag = TestTags.MENU_ROW_AI_ROUTE_PLANNER,
                    onClick = { onEvent(MenuUiEvents.AiRoutePlannerClicked) },
                    description = mokoString(SharedRes.strings.menu_item_ai_route_planner_description),
                    iconBackgroundColor = mokoColor(SharedRes.colors.primary),
                ) {
                    TintedRowIcon(
                        drawableResId = R.drawable.ic_auto_awesome,
                        tint = mokoColor(SharedRes.colors.onPrimary),
                    )
                }
                MenuRowDivider()
                MenuRow(
                    title = mokoString(SharedRes.strings.menu_item_discover),
                    valueText = null,
                    contentDescription = mokoString(SharedRes.strings.menu_a11y_open_discover),
                    testTag = TestTags.MENU_ROW_DISCOVER,
                    onClick = { onEvent(MenuUiEvents.DiscoverClicked) },
                    description = mokoString(SharedRes.strings.menu_item_discover_description),
                    iconBackgroundColor = mokoColor(SharedRes.colors.primary),
                ) {
                    TintedRowIcon(
                        drawableResId = R.drawable.ic_backpack,
                        tint = mokoColor(SharedRes.colors.onPrimary),
                    )
                }
                MenuRowDivider()
                MenuRow(
                    title = mokoString(SharedRes.strings.menu_item_gpx_collection),
                    valueText = null,
                    contentDescription = mokoString(SharedRes.strings.menu_a11y_open_gpx_collection),
                    testTag = TestTags.MENU_ROW_GPX_COLLECTION,
                    onClick = { onEvent(MenuUiEvents.GpxCollectionClicked) },
                    description = mokoString(SharedRes.strings.menu_item_gpx_collection_description),
                    iconBackgroundColor = mokoColor(SharedRes.colors.primary),
                ) {
                    TintedRowIcon(
                        drawableResId = SharedRes.images.ic_gpx.drawableResId,
                        tint = mokoColor(SharedRes.colors.onPrimary),
                    )
                }
                MenuRowDivider()
                MenuRow(
                    title = mokoString(SharedRes.strings.menu_item_offline_areas),
                    valueText = null,
                    contentDescription = mokoString(SharedRes.strings.menu_a11y_open_offline_areas),
                    testTag = TestTags.MENU_ROW_OFFLINE_AREAS,
                    onClick = { onEvent(MenuUiEvents.OfflineAreasClicked) },
                    description = mokoString(SharedRes.strings.menu_item_offline_areas_description),
                    iconBackgroundColor = mokoColor(SharedRes.colors.primary),
                ) {
                    TintedRowIcon(
                        drawableResId = R.drawable.ic_download_for_offline,
                        tint = mokoColor(SharedRes.colors.onPrimary),
                    )
                }
                MenuRowDivider()
                MenuRow(
                    title = mokoString(SharedRes.strings.menu_item_place_history),
                    valueText = null,
                    contentDescription = mokoString(SharedRes.strings.menu_a11y_open_place_history),
                    testTag = TestTags.MENU_ROW_PLACE_HISTORY,
                    onClick = { onEvent(MenuUiEvents.PlaceHistoryClicked) },
                    description = mokoString(SharedRes.strings.menu_item_place_history_description),
                    iconBackgroundColor = mokoColor(SharedRes.colors.primary),
                ) {
                    TintedRowIcon(
                        drawableResId = R.drawable.ic_history,
                        tint = mokoColor(SharedRes.colors.onPrimary),
                    )
                }
            }
            MenuSectionHeader(text = mokoString(SharedRes.strings.menu_section_guides))
            MenuCard {
                MenuRow(
                    title = mokoString(SharedRes.strings.menu_item_quick_guide),
                    valueText = null,
                    contentDescription = mokoString(SharedRes.strings.menu_a11y_open_quick_guide),
                    testTag = TestTags.MENU_ROW_QUICK_GUIDE,
                    onClick = { onEvent(MenuUiEvents.QuickGuideClicked) },
                    description = mokoString(SharedRes.strings.menu_item_quick_guide_description),
                    iconBackgroundColor = mokoColor(SharedRes.colors.secondary),
                ) {
                    TintedRowIcon(
                        drawableResId = R.drawable.ic_school,
                        tint = mokoColor(SharedRes.colors.onSecondary),
                    )
                }
                MenuRowDivider()
                MenuRow(
                    title = mokoString(SharedRes.strings.menu_item_trail_symbols_guide),
                    valueText = null,
                    contentDescription = mokoString(SharedRes.strings.menu_a11y_open_trail_symbols_guide),
                    testTag = TestTags.MENU_ROW_TRAIL_SYMBOLS_GUIDE,
                    onClick = { onEvent(MenuUiEvents.TrailSymbolsGuideClicked) },
                    description = mokoString(SharedRes.strings.menu_item_trail_symbols_guide_description),
                    iconBackgroundColor = mokoColor(SharedRes.colors.secondary),
                ) {
                    TintedRowIcon(
                        drawableResId = SharedRes.images.ic_place_category_guidepost.drawableResId,
                        tint = mokoColor(SharedRes.colors.onSecondary),
                    )
                }
                MenuRowDivider()
                MenuRow(
                    title = mokoString(SharedRes.strings.menu_item_gpx_guide),
                    valueText = null,
                    contentDescription = mokoString(SharedRes.strings.menu_a11y_open_gpx_guide),
                    testTag = TestTags.MENU_ROW_GPX_GUIDE,
                    onClick = { onEvent(MenuUiEvents.GpxGuideClicked) },
                    description = mokoString(SharedRes.strings.menu_item_gpx_guide_description),
                    iconBackgroundColor = mokoColor(SharedRes.colors.secondary),
                ) {
                    TintedRowIcon(
                        drawableResId = SharedRes.images.ic_gpx.drawableResId,
                        tint = mokoColor(SharedRes.colors.onSecondary),
                    )
                }
                MenuRowDivider()
                MenuRow(
                    title = mokoString(SharedRes.strings.menu_item_offline_guide),
                    valueText = null,
                    contentDescription = mokoString(SharedRes.strings.menu_a11y_open_offline_guide),
                    testTag = TestTags.MENU_ROW_OFFLINE_GUIDE,
                    onClick = { onEvent(MenuUiEvents.OfflineGuideClicked) },
                    description = mokoString(SharedRes.strings.menu_item_offline_guide_description),
                    iconBackgroundColor = mokoColor(SharedRes.colors.secondary),
                ) {
                    TintedRowIcon(
                        drawableResId = SharedRes.images.ic_no_internet.drawableResId,
                        tint = mokoColor(SharedRes.colors.onSecondary),
                    )
                }
            }
            MenuSectionHeader(text = mokoString(SharedRes.strings.menu_section_contact))
            MenuCard {
                MenuRow(
                    title = mokoString(SharedRes.strings.menu_item_email),
                    valueText = mokoString(SharedRes.strings.menu_contact_email),
                    contentDescription = mokoString(SharedRes.strings.menu_a11y_open_email),
                    testTag = TestTags.MENU_ROW_EMAIL,
                    onClick = { onEvent(MenuUiEvents.EmailClicked) },
                ) {
                    TintedRowIcon(SharedRes.images.ic_email.drawableResId)
                }
                MenuRowDivider()
                MenuRow(
                    title = mokoString(SharedRes.strings.menu_item_facebook),
                    valueText = null,
                    contentDescription = mokoString(SharedRes.strings.menu_a11y_open_facebook),
                    testTag = TestTags.MENU_ROW_FACEBOOK,
                    onClick = { onEvent(MenuUiEvents.FacebookClicked) },
                    description = mokoString(SharedRes.strings.menu_item_facebook_description),
                ) {
                    TintedRowIcon(SharedRes.images.ic_facebook.drawableResId)
                }
                MenuRowDivider()
                MenuRow(
                    title = mokoString(SharedRes.strings.menu_item_github),
                    valueText = null,
                    contentDescription = mokoString(SharedRes.strings.menu_a11y_open_github),
                    testTag = TestTags.MENU_ROW_GITHUB,
                    onClick = { onEvent(MenuUiEvents.GithubClicked) },
                    description = mokoString(SharedRes.strings.menu_item_github_description),
                ) {
                    TintedRowIcon(SharedRes.images.ic_github.drawableResId)
                }
            }
            MenuSectionHeader(text = mokoString(SharedRes.strings.menu_section_legal))
            MenuCard {
                MenuRow(
                    title = mokoString(SharedRes.strings.menu_item_privacy_policy),
                    valueText = null,
                    contentDescription = mokoString(SharedRes.strings.menu_a11y_open_privacy_policy),
                    testTag = TestTags.MENU_ROW_PRIVACY_POLICY,
                    onClick = { onEvent(MenuUiEvents.PrivacyPolicyClicked) },
                ) {
                    TintedRowIcon(SharedRes.images.ic_link.drawableResId)
                }
                MenuRowDivider()
                MenuRow(
                    title = mokoString(SharedRes.strings.menu_item_licences),
                    valueText = null,
                    contentDescription = mokoString(SharedRes.strings.menu_a11y_open_licences),
                    testTag = TestTags.MENU_ROW_LICENCES,
                    onClick = { onEvent(MenuUiEvents.LicencesClicked) },
                ) {
                    TintedRowIcon(R.drawable.ic_license)
                }
            }
        }
    }
}

@Composable
private fun MenuHero(versionName: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = Dimens.Large + Dimens.Small),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(SharedRes.images.ic_app_icon_android.drawableResId),
            contentDescription = mokoString(SharedRes.strings.menu_a11y_app_icon),
            modifier = Modifier
                .size(Dimens.IconHero)
                .shadow(
                    elevation = Dimens.Small,
                    shape = CircleShape,
                    clip = true,
                )
                .testTag(TestTags.MENU_APP_ICON),
        )
        Text(
            text = mokoString(SharedRes.strings.menu_app_name),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = Dimens.Medium),
        )
        Text(
            text = mokoString(SharedRes.strings.menu_app_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = Dimens.ExtraSmall),
        )
        VersionPill(
            text = mokoString(SharedRes.strings.menu_version_pattern_android, versionName),
            modifier = Modifier
                .padding(top = Dimens.Medium)
                .testTag(TestTags.MENU_VERSION),
        )
    }
}

@Composable
private fun MenuSupportSection(supporterAnimal: SupportAnimal?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    if (supporterAnimal != null) {
        MenuSupporterCard(
            animal = supporterAnimal,
            onClick = onClick,
            modifier = modifier,
        )
    } else {
        MenuSupportCard(
            title = mokoString(SharedRes.strings.menu_item_support),
            message = mokoString(SharedRes.strings.menu_item_support_description),
            contentDescription = mokoString(SharedRes.strings.menu_a11y_open_support),
            testTag = TestTags.MENU_ROW_SUPPORT,
            onClick = onClick,
            modifier = modifier,
        )
    }
}

@Composable
private fun MenuSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = Dimens.ExtraLarge,
                end = Dimens.ExtraLarge,
                top = Dimens.Large,
                bottom = Dimens.Medium,
            ),
    )
}

@Composable
private fun MenuCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.Large),
        shape = RoundedCornerShape(Dimens.Large),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 0.5.dp,
    ) {
        Column { content() }
    }
}

@Composable
private fun MenuRow(
    title: String,
    valueText: String?,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
    showIconBackground: Boolean = true,
    iconBackgroundColor: Color? = null,
    description: String? = null,
    icon: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
            .semantics(mergeDescendants = true) { this.contentDescription = contentDescription }
            .padding(horizontal = Dimens.Large, vertical = Dimens.MediumLarge),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(Dimens.IconContainer)
                .then(
                    if (showIconBackground) {
                        Modifier.background(
                            color = iconBackgroundColor ?: mokoColor(SharedRes.colors.primaryContainer),
                            shape = CircleShape,
                        )
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }
        Column(
            modifier = Modifier
                .padding(start = Dimens.Large)
                .weight(1f),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Normal,
            )
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Light,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Dimens.ExtraSmall),
                )
            }
        }
        if (valueText != null) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Light,
                modifier = Modifier.padding(start = Dimens.Small),
            )
        }
    }
}

@Composable
private fun TintedRowIcon(drawableResId: Int, tint: Color = MaterialTheme.colorScheme.onSurface) {
    Icon(
        imageVector = ImageVector.vectorResource(drawableResId),
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(Dimens.IconSmall),
    )
}

@Composable
private fun MenuRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = Dimens.Large + Dimens.IconContainer + Dimens.Large),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.dividerColor,
    )
}

@Preview
@Composable
private fun MenuContentPreview() {
    HuKiTheme {
        MenuContent(
            uiState = MenuUiState.Default,
            menuUiEffects = emptyFlow(),
            onEvent = {},
            onBack = {},
            onSettingsClicked = {},
            onRoutePlannerClicked = {},
            onRoundTripWizardClicked = {},
            onAiRoutePlannerClicked = {},
            onDiscoverClicked = {},
            onGpxCollectionClicked = {},
            onOfflineAreasClicked = {},
            onGpxGuideClicked = {},
            onOfflineGuideClicked = {},
            onTrailSymbolsGuideClicked = {},
            onQuickGuideClicked = {},
            onPlaceHistoryClicked = {},
            onLicencesClicked = {},
            onSupportClicked = {},
        )
    }
}

@Preview
@Composable
private fun MenuContentSupporterPreview() {
    HuKiTheme {
        MenuContent(
            uiState = MenuUiState(supporterAnimal = SupportAnimal.OWL),
            menuUiEffects = emptyFlow(),
            onEvent = {},
            onBack = {},
            onSettingsClicked = {},
            onRoutePlannerClicked = {},
            onRoundTripWizardClicked = {},
            onAiRoutePlannerClicked = {},
            onDiscoverClicked = {},
            onGpxCollectionClicked = {},
            onOfflineAreasClicked = {},
            onGpxGuideClicked = {},
            onOfflineGuideClicked = {},
            onTrailSymbolsGuideClicked = {},
            onQuickGuideClicked = {},
            onPlaceHistoryClicked = {},
            onLicencesClicked = {},
            onSupportClicked = {},
        )
    }
}
