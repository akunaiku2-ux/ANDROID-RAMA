package id.ac.unimal.unimalone.security

import android.os.Build

object AbiCompatibilityChecker {
    const val REQUIRED_ABI = "arm64-v8a"

    fun isArm64Supported(supportedAbis: Array<String> = Build.SUPPORTED_ABIS): Boolean {
        return supportedAbis.any { it.equals(REQUIRED_ABI, ignoreCase = true) }
    }

    fun primaryAbi(supportedAbis: Array<String> = Build.SUPPORTED_ABIS): String {
        return supportedAbis.firstOrNull() ?: "unknown"
    }
}
