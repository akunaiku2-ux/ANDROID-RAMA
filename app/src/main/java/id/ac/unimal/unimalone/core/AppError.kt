/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.core

/**
 * Daftar sealed error terstruktur dari masalah TLS, HTTP, OAI-PMH, sampai redirect yang diblokir — biar pesan ke user jelas dan gak asal crash.
 */

sealed interface AppError {
    val userMessage: String
    val code: String

    data class NetworkUnavailable(override val userMessage: String = "Koneksi jaringan tidak tersedia.") : AppError { override val code = "NET_UNAVAILABLE" }
    data class ConnectionTimeout(override val userMessage: String = "Koneksi habis waktu. Coba lagi nanti.") : AppError { override val code = "NET_TIMEOUT" }
    data class TlsFailure(override val userMessage: String = "Validasi sertifikat TLS gagal.") : AppError { override val code = "TLS_FAILURE" }
    data class HttpFailure(val statusCode: Int, override val userMessage: String = "Server mengembalikan status HTTP $statusCode.") : AppError { override val code = "HTTP_$statusCode" }
    data class InsecureTransportRequiresConsent(override val userMessage: String = "Portal memerlukan persetujuan eksplisit untuk koneksi HTTP tidak terenkripsi.") : AppError { override val code = "HTTP_CONSENT_REQUIRED" }
    data class HostNotAllowed(val host: String, override val userMessage: String = "Host tujuan tidak termasuk dalam daftar izin resmi.") : AppError { override val code = "HOST_NOT_ALLOWED" }
    data class RedirectNotAllowed(override val userMessage: String = "Pengalihan URL ke alamat tidak aman ditolak.") : AppError { override val code = "REDIRECT_BLOCKED" }
    data class ResponseTooLarge(val limitBytes: Long, override val userMessage: String = "Ukuran respons melebihi batas keamanan.") : AppError { override val code = "RESPONSE_TOO_LARGE" }
    data class InvalidContentType(val actual: String?, override val userMessage: String = "Tipe konten respons tidak sesuai.") : AppError { override val code = "INVALID_CONTENT_TYPE" }
    data class OaiProtocolError(val oaiCode: String, override val userMessage: String = "Kesalahan protokol OAI-PMH: $oaiCode.") : AppError { override val code = "OAI_$oaiCode" }
    data class OaiBadResumptionToken(override val userMessage: String = "Token sinkronisasi kedaluwarsa. Memulai ulang dari checkpoint terakhir.") : AppError { override val code = "OAI_BAD_TOKEN" }
    data class OaiNoRecordsMatch(override val userMessage: String = "Tidak ada record baru pada rentang waktu ini.") : AppError { override val code = "OAI_NO_RECORDS" }
    data class MetadataFormatUnavailable(override val userMessage: String = "Format metadata uketd_dc tidak tersedia.") : AppError { override val code = "OAI_FORMAT_UNAVAILABLE" }
    data class XmlParseFailure(override val userMessage: String = "Gagal membaca struktur XML dari server.") : AppError { override val code = "XML_PARSE_ERROR" }
    data class RecordValidationFailure(override val userMessage: String = "Data record tidak lolos validasi.") : AppError { override val code = "RECORD_INVALID" }
    data class DatabaseFailure(override val userMessage: String = "Kesalahan penyimpanan basis data lokal.") : AppError { override val code = "DB_FAILURE" }
    data class MigrationFailure(override val userMessage: String = "Migrasi basis data gagal; data lama dipertahankan.") : AppError { override val code = "DB_MIGRATION_FAILURE" }
    data class PortalAuthenticationRequired(override val userMessage: String = "Sesi Portal berakhir. Silakan masuk melalui browser resmi.") : AppError { override val code = "PORTAL_AUTH_REQUIRED" }
    data class PortalSelectorsNotVerified(override val userMessage: String = "Parser Portal belum terverifikasi.") : AppError { override val code = "PORTAL_UNVERIFIED" }
    data class PortalLayoutChanged(override val userMessage: String = "Struktur halaman Portal berubah; gunakan mode browser.") : AppError { override val code = "PORTAL_LAYOUT_CHANGED" }
    data class PortalParseFailure(override val userMessage: String = "Gagal memetakan tabel Portal.") : AppError { override val code = "PORTAL_PARSE_ERROR" }
    data class AttachmentUnavailable(override val userMessage: String = "Lampiran tidak tersedia.") : AppError { override val code = "ATTACHMENT_UNAVAILABLE" }
    data class AttachmentRestricted(override val userMessage: String = "Lampiran berstatus terbatas dan tidak dapat diunduh.") : AppError { override val code = "ATTACHMENT_RESTRICTED" }
    data class StorageInsufficient(override val userMessage: String = "Ruang penyimpanan perangkat tidak mencukupi.") : AppError { override val code = "STORAGE_FULL" }
    data class OperationCancelled(override val userMessage: String = "Operasi dibatalkan.") : AppError { override val code = "CANCELLED" }
    data class UnexpectedFailure(override val userMessage: String = "Terjadi kesalahan yang tidak terduga.") : AppError { override val code = "UNEXPECTED" }
}

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}
