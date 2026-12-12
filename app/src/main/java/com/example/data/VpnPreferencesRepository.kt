package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vpnDataStore: DataStore<Preferences> by preferencesDataStore(name = "one1111_vpn_prefs")

class VpnPreferencesRepository(private val context: Context) {

    private object Keys {
        val SELECTED_SERVER_ID = stringPreferencesKey("selected_server_id")
        val PROTOCOL = stringPreferencesKey("protocol")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val DNS_LEAK_PROTECTION = booleanPreferencesKey("dns_leak_protection")
        val GAMING_MODE = booleanPreferencesKey("gaming_mode")
        val BATTERY_EFFICIENT = booleanPreferencesKey("battery_efficient")
    }

    val settingsFlow: Flow<UserSettings> = context.vpnDataStore.data.map { prefs ->
        val protocolName = prefs[Keys.PROTOCOL] ?: VpnProtocol.DOH_ENCRYPTED_TUNNEL.name
        val protocol = runCatching { VpnProtocol.valueOf(protocolName) }
            .getOrDefault(VpnProtocol.DOH_ENCRYPTED_TUNNEL)

        UserSettings(
            selectedServerId = prefs[Keys.SELECTED_SERVER_ID] ?: VpnCatalog.AUTO_SERVER_ID,
            protocol = protocol,
            autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
            dnsLeakProtection = prefs[Keys.DNS_LEAK_PROTECTION] ?: true,
            gamingModeEnabled = prefs[Keys.GAMING_MODE] ?: false,
            batteryEfficientMode = prefs[Keys.BATTERY_EFFICIENT] ?: true,
        )
    }

    suspend fun setSelectedServer(serverId: String) {
        context.vpnDataStore.edit { it[Keys.SELECTED_SERVER_ID] = serverId }
    }

    suspend fun setProtocol(protocol: VpnProtocol) {
        context.vpnDataStore.edit { it[Keys.PROTOCOL] = protocol.name }
    }

    suspend fun setAutoReconnect(enabled: Boolean) {
        context.vpnDataStore.edit { it[Keys.AUTO_RECONNECT] = enabled }
    }

    suspend fun setDnsLeakProtection(enabled: Boolean) {
        context.vpnDataStore.edit { it[Keys.DNS_LEAK_PROTECTION] = enabled }
    }

    suspend fun setGamingMode(enabled: Boolean) {
        context.vpnDataStore.edit { it[Keys.GAMING_MODE] = enabled }
    }

    suspend fun setBatteryEfficientMode(enabled: Boolean) {
        context.vpnDataStore.edit { it[Keys.BATTERY_EFFICIENT] = enabled }
    }
}
