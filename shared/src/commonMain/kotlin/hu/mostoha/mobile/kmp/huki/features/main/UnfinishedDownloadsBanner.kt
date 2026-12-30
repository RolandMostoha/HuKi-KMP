package hu.mostoha.mobile.kmp.huki.features.main

import dev.icerock.moko.resources.desc.Resource
import dev.icerock.moko.resources.desc.ResourceFormatted
import dev.icerock.moko.resources.desc.StringDesc
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.domain.StatusBannerType

/**
 * Offers to continue the offline downloads an earlier app session left unfinished.
 */
data class UnfinishedDownloadsBanner(
    val areaIds: List<String>,
    /**
     * Stays until the user closes it, instead of hiding by itself.
     */
    val isSticky: Boolean = false,
) {
    val type: StatusBannerType
        get() = StatusBannerType.WARNING

    val title: StringDesc
        get() = if (areaIds.size <= 1) {
            StringDesc.Resource(SharedRes.strings.offline_unfinished_title)
        } else {
            StringDesc.ResourceFormatted(SharedRes.strings.offline_unfinished_title_many, areaIds.size)
        }

    val subtitle: StringDesc
        get() = StringDesc.Resource(SharedRes.strings.offline_unfinished_click_to_continue)
}
