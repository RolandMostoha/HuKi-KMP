package hu.mostoha.mobile.kmp.huki.service

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSHomeDirectory
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.NSURLVolumeAvailableCapacityForImportantUsageKey

class IosDeviceStorageService : DeviceStorageService {
    /**
     * The capacity for important usage, as Settings shows it: it includes purgeable space the system frees on demand.
     */
    @OptIn(ExperimentalForeignApi::class)
    override fun availableBytes(): Long? {
        val url = NSURL.fileURLWithPath(NSHomeDirectory())
        val values = url.resourceValuesForKeys(listOf(NSURLVolumeAvailableCapacityForImportantUsageKey), null)
        return (values?.get(NSURLVolumeAvailableCapacityForImportantUsageKey) as? NSNumber)?.longLongValue
    }
}
