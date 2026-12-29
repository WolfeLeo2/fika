package com.wolfeleo2.fika.data

import com.wolfeleo2.fika.auth.ShopStatus
import com.wolfeleo2.fika.orders.ShopInfo
import com.wolfeleo2.fika.orders.ShopRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private class TenantDto(
    val name: String,
    val phone: String? = null,
    @SerialName("till_number") val tillNumber: String? = null,
    @SerialName("paybill_number") val paybillNumber: String? = null,
    @SerialName("paybill_account") val paybillAccount: String? = null,
    @SerialName("shop_code") val shopCode: String? = null,
    val town: String? = null,
    val whatsapp: String? = null,
    @SerialName("logo_path") val logoPath: String? = null,
)

@Serializable
private class TenantStatusDto(val status: String)

class SupabaseShopRepository(private val supabase: SupabaseClient) : ShopRepository {
    /** RLS only lets a rider read their own shop's row, so no filter is needed. */
    override suspend fun myShop(): Result<ShopInfo> = try {
        val t = supabase.from("tenants")
            .select(Columns.list("name", "phone", "till_number", "paybill_number", "paybill_account", "shop_code", "town", "whatsapp", "logo_path"))
            .decodeList<TenantDto>().first()
        // The logo is a nice-to-have: a failed download must not fail loading the shop.
        val logo = t.logoPath?.let { path ->
            try {
                supabase.storage.from("logos").downloadPublic(path)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }
        Result.success(ShopInfo(t.name, t.phone, t.tillNumber, t.paybillNumber, t.paybillAccount, t.shopCode, t.town, t.whatsapp, logo))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun status(): Result<ShopStatus> = try {
        val row = supabase.from("tenants").select(Columns.list("status")).decodeList<TenantStatusDto>().first()
        Result.success(shopStatusFromDb(row.status))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
