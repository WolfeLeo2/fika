package com.wolfeleo2.fika.data

import com.wolfeleo2.fika.profile.ProfileRepository
import com.wolfeleo2.fika.profile.RiderProfile
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
private class ProfileDto(
    @SerialName("full_name") val fullName: String? = null,
    val phone: String? = null,
    @SerialName("avatar_path") val avatarPath: String? = null,
)

class SupabaseProfileRepository(private val supabase: SupabaseClient) : ProfileRepository {
    override suspend fun riderName(): String? =
        riderProfile().getOrNull()?.fullName

    override suspend fun riderProfile(): Result<RiderProfile?> = try {
        val dto = supabase.from("profiles")
            .select(Columns.list("full_name", "phone", "avatar_path"))
            .decodeList<ProfileDto>()
            .firstOrNull()
        val path = dto?.avatarPath
        val url = path?.let { supabase.storage.from("avatars").publicUrl(it) }
        Result.success(dto?.let { RiderProfile(it.fullName, it.phone, it.avatarPath, url) })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateAvatar(bytes: ByteArray): Result<String> = try {
        val uid = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
        val path = "$uid/avatar.jpg"
        val bucket = supabase.storage.from("avatars")
        bucket.upload(path, bytes) {
            upsert = true
        }
        supabase.from("profiles").update(buildJsonObject { put("avatar_path", path) }) {
            filter { eq("id", uid) }
        }
        Result.success(bucket.publicUrl(path))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun loadAvatarBytes(path: String): Result<ByteArray> = try {
        Result.success(supabase.storage.from("avatars").downloadPublic(path))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
