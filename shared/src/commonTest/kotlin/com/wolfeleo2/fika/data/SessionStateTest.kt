package com.wolfeleo2.fika.data

import com.wolfeleo2.fika.auth.SessionState
import io.github.jan.supabase.auth.status.RefreshFailureCause
import io.github.jan.supabase.auth.status.SessionStatus
import kotlin.test.Test
import kotlin.test.assertEquals

class SessionStateTest {
    @Test
    fun losingTheNetworkDoesNotSignTheRiderOut() {
        val offline = SessionStatus.RefreshFailure(RefreshFailureCause.NetworkError(RuntimeException("offline")))
        assertEquals(SessionState.SignedIn, offline.toSessionState())
    }

    @Test
    fun aClearedSessionSignsOut() {
        assertEquals(SessionState.SignedOut, SessionStatus.NotAuthenticated(isSignOut = true).toSessionState())
        assertEquals(SessionState.Loading, SessionStatus.Initializing.toSessionState())
    }
}
