package com.wolfeleo2.fika.orders

import com.wolfeleo2.fika.auth.AuthRepository
import com.wolfeleo2.fika.auth.SessionState
import com.wolfeleo2.fika.auth.ShopLookup
import com.wolfeleo2.fika.auth.ShopStatus
import com.wolfeleo2.fika.auth.SignInResult
import com.wolfeleo2.fika.tracking.FakeTracker
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

private class GateShops(var status: Result<ShopStatus>) : ShopRepository {
    override suspend fun myShop() = Result.failure<ShopInfo>(IllegalStateException("not used"))
    override suspend fun status() = status
}

private class GateAuth : AuthRepository {
    var signedOut = false
    override val sessionState = flowOf(SessionState.SignedIn)
    override suspend fun lookupShop(shopCode: String) = ShopLookup.NotFound
    override suspend fun signIn(shopCode: String, phone254: String, pin: String) = SignInResult.Unknown
    override suspend fun signOut() { signedOut = true }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ShopGateViewModelTest {
    private val shops = GateShops(Result.success(ShopStatus.Active))
    private val auth = GateAuth()
    private val tracker = FakeTracker()

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun suspensionPausesTheAppAndStopsTracking() {
        val vm = ShopGateViewModel(shops, auth, tracker)
        tracker.start("o1", "Ann")
        vm.check()
        assertFalse(vm.paused.value)
        shops.status = Result.success(ShopStatus.Suspended)
        vm.check()
        assertTrue(vm.paused.value)
        assertFalse(tracker.isTracking.value)
    }

    @Test
    fun aStoppedTrackerPromptsACheck() {
        val vm = ShopGateViewModel(shops, auth, tracker)
        tracker.start("o1", "Ann")
        shops.status = Result.success(ShopStatus.Suspended)
        tracker.stop()
        assertTrue(vm.paused.value)
    }

    @Test
    fun offlineKeepsTheLastAnswerAndReactivationLiftsIt() {
        shops.status = Result.success(ShopStatus.Suspended)
        val vm = ShopGateViewModel(shops, auth, tracker).apply { check() }
        shops.status = Result.failure(RuntimeException("offline"))
        vm.check()
        assertTrue(vm.paused.value)
        shops.status = Result.success(ShopStatus.Active)
        vm.check()
        assertFalse(vm.paused.value)
    }

    @Test
    fun signOutClearsThePauseForTheNextAccount() {
        shops.status = Result.success(ShopStatus.Suspended)
        val vm = ShopGateViewModel(shops, auth, tracker).apply { check() }
        vm.signOut()
        assertEquals(true, auth.signedOut)
        assertFalse(vm.paused.value)
    }
}
