package hu.mostoha.mobile.kmp.huki.service

import android.content.Context
import android.os.StatFs

class AndroidDeviceStorageService(private val context: Context) : DeviceStorageService {
    override fun availableBytes(): Long? =
        runCatching { StatFs(context.noBackupFilesDir.path).availableBytes }.getOrNull()
}
