package com.hermesandroid.relay.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 1.19.6: the Dashboard/Gateway surface moved to the canonical Webapp gateway (:9120). */
class ConnectionDashboardPortRemapTest {

    @Test
    fun remap_rewritesDeprecatedRelayPort() {
        assertEquals(
            "http://192.168.1.20:9120",
            Connection.remapDeprecatedDashboardPort("http://192.168.1.20:9119"),
        )
    }

    @Test
    fun remap_preservesSchemeAndIpv6() {
        assertEquals(
            "https://[fd00::10]:9120",
            Connection.remapDeprecatedDashboardPort("https://[fd00::10]:9119"),
        )
    }

    @Test
    fun remap_preservesExplicitOtherPorts() {
        assertEquals(
            "https://hermes.example.com:10443",
            Connection.remapDeprecatedDashboardPort("https://hermes.example.com:10443"),
        )
        assertEquals(
            "http://nas.lan:8080",
            Connection.remapDeprecatedDashboardPort("http://nas.lan:8080"),
        )
    }

    @Test
    fun remap_isIdempotentOnCanonicalPort() {
        assertEquals(
            "http://192.168.1.20:9120",
            Connection.remapDeprecatedDashboardPort("http://192.168.1.20:9120"),
        )
    }

    @Test
    fun remap_passesThroughNullAndUnparseable() {
        assertNull(Connection.remapDeprecatedDashboardPort(null))
        assertEquals("", Connection.remapDeprecatedDashboardPort(""))
        assertEquals("not a url", Connection.remapDeprecatedDashboardPort("not a url"))
    }

    @Test
    fun remap_leavesCredentialBearingOriginsUntouched() {
        // Rebuilding the URL would strip userInfo and launder an origin the
        // credential-free guard must still see and reject as-is.
        assertEquals(
            "http://user:pass@192.168.1.20:9119",
            Connection.remapDeprecatedDashboardPort("http://user:pass@192.168.1.20:9119"),
        )
    }

    @Test
    fun remap_leavesQueryAndFragmentCarryingUrlsUntouched() {
        assertEquals(
            "http://192.168.1.20:9119?token=untrusted",
            Connection.remapDeprecatedDashboardPort("http://192.168.1.20:9119?token=untrusted"),
        )
        assertEquals(
            "http://192.168.1.20:9119/relay#section",
            Connection.remapDeprecatedDashboardPort("http://192.168.1.20:9119/relay#section"),
        )
    }

    @Test
    fun remap_ignoresNonHttpSchemes() {
        assertEquals(
            "wss://192.168.1.20:9119/transport",
            Connection.remapDeprecatedDashboardPort("wss://192.168.1.20:9119/transport"),
        )
        assertEquals(
            "ftp://192.168.1.20:9119",
            Connection.remapDeprecatedDashboardPort("ftp://192.168.1.20:9119"),
        )
    }

    @Test
    fun defaults_areStableAcrossRepeatedLoads() {
        val legacy = Connection(
            id = "conn-twice",
            label = "local",
            apiServerUrl = "http://192.168.1.20:8642",
            relayUrl = "ws://192.168.1.20:8767",
            tokenStoreKey = "hermes_auth_twice",
            dashboardUrl = "http://192.168.1.20:9119",
        )
        val once = legacy.withDashboardDefaults()
        val twice = once.withDashboardDefaults()
        assertEquals(once, twice)
        assertEquals("http://192.168.1.20:9120", twice.dashboardUrl)
    }

    @Test
    fun defaults_migrateStoredRelayPortEverywhere() {
        val legacy = Connection(
            id = "conn-legacy",
            label = "local",
            apiServerUrl = "http://192.168.1.20:8642",
            relayUrl = "ws://192.168.1.20:8767",
            tokenStoreKey = "hermes_auth_legacy",
            dashboardUrl = "http://192.168.1.20:9119",
            dashboardHttpConsentOrigins = setOf("http://192.168.1.20:9119"),
            authenticatedDashboardOrigin = "http://192.168.1.20:9119",
            routeCandidates = listOf(
                EndpointCandidate(
                    role = "lan",
                    priority = 0,
                    dashboard = DashboardEndpoint(url = "http://192.168.1.20:9119"),
                ),
            ),
        )
        val migrated = legacy.withDashboardDefaults()
        assertEquals("http://192.168.1.20:9120", migrated.dashboardUrl)
        assertEquals("http://192.168.1.20:9120", migrated.configuredDashboardUrl)
        assertEquals("http://192.168.1.20:9120", migrated.resolvedDashboardUrl)
        assertEquals(setOf("http://192.168.1.20:9120"), migrated.dashboardHttpConsentOrigins)
        assertEquals(1, migrated.routeCandidates.size)
        assertEquals(
            "http://192.168.1.20:9120",
            migrated.routeCandidates.single().dashboard?.url,
        )
    }

    @Test
    fun defaults_leaveCanonicalStoredRoutesAlone() {
        val modern = Connection(
            id = "conn-modern",
            label = "local",
            apiServerUrl = "http://192.168.1.20:8642",
            relayUrl = "ws://192.168.1.20:8767",
            tokenStoreKey = "hermes_auth_modern",
            dashboardUrl = "http://192.168.1.20:9120",
        )
        val migrated = modern.withDashboardDefaults()
        assertEquals("http://192.168.1.20:9120", migrated.dashboardUrl)
        assertEquals("http://192.168.1.20:9120", migrated.resolvedDashboardUrl)
    }
}
