/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.security

/**
 * Helper mungil buat mastiin arsitektur perangkat dukung arm64-v8a sebelum jalanin komponen native yang butuh ABI tersebut.
 */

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
