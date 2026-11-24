package com.wolfeleo2.fika.profile

data class RiderProfile(
    val fullName: String?,
    val phone: String?,
    val avatarPath: String?,
    val avatarUrl: String? = null,
)

interface ProfileRepository {
    suspend fun riderName(): String?
    suspend fun riderProfile(): Result<RiderProfile?>
    suspend fun updateAvatar(bytes: ByteArray): Result<String>
    suspend fun loadAvatarBytes(path: String): Result<ByteArray>
}
