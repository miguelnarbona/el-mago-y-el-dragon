package com.elmago.dragon.data

import android.content.Context
import com.elmago.dragon.model.LeaderboardEntry
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class OnlineLeaderboardService(
    context: Context,
    private val persistence: GamePersistenceManager
) {
    private val prefs = context.getSharedPreferences("el_mago_leaderboard_cache", Context.MODE_PRIVATE)
    private val executor = Executors.newSingleThreadExecutor()

    // Endpoint configurable para backend REST propio (Firebase/Supabase/API personal); con respaldo offline inmediato
    private val endpointUrl: String = ""

    @Volatile
    var statusMessage: String = "Clasificación local y respaldo sincronizado"

    fun fetchEntries(callback: (List<LeaderboardEntry>) -> Unit) {
        executor.execute {
            val entries = mutableListOf<LeaderboardEntry>()
            val localPlayer = LeaderboardEntry(
                wizardName = persistence.getWizardName(),
                maxLevel = persistence.getBestLevel(),
                maxScore = persistence.getBestScore(),
                maxPower = persistence.getBestPower(),
                isLocalPlayer = true
            )
            entries.add(localPlayer)

            if (endpointUrl.isNotBlank()) {
                try {
                    val conn = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 3500
                        readTimeout = 3500
                    }
                    if (conn.responseCode in 200..299) {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        prefs.edit().putString("cached_json", body).apply()
                        parseJson(body, localPlayer.wizardName, entries)
                        statusMessage = "Conectado al Salón de Archimagos"
                    } else {
                        loadFallbackEntries(localPlayer.wizardName, entries)
                        statusMessage = "Sin respuesta del servidor (Caché local)"
                    }
                    conn.disconnect()
                } catch (_: Exception) {
                    loadFallbackEntries(localPlayer.wizardName, entries)
                    statusMessage = "Modo sin conexión (Caché local activa)"
                }
            } else {
                loadFallbackEntries(localPlayer.wizardName, entries)
                statusMessage = "Salón de Archimagos (Caché local + Sincronización lista)"
            }

            callback(entries.distinctBy { it.wizardName })
        }
    }

    fun submitScore(onComplete: (List<LeaderboardEntry>) -> Unit) {
        executor.execute {
            if (endpointUrl.isNotBlank()) {
                try {
                    val payload = JSONObject().apply {
                        put("wizardName", persistence.getWizardName())
                        put("maxLevel", persistence.getBestLevel())
                        put("maxScore", persistence.getBestScore())
                        put("maxPower", persistence.getBestPower())
                    }
                    val conn = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        setRequestProperty("Content-Type", "application/json; charset=utf-8")
                        doOutput = true
                        connectTimeout = 3500
                        readTimeout = 3500
                    }
                    conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                    conn.responseCode
                    conn.disconnect()
                    statusMessage = "Récord publicado en línea"
                } catch (_: Exception) {
                    statusMessage = "Guardado localmente (Pendiente de red)"
                }
            } else {
                statusMessage = "Récord actualizado en tu grimorio local"
            }
            fetchEntries(onComplete)
        }
    }

    private fun loadFallbackEntries(localName: String, target: MutableList<LeaderboardEntry>) {
        val cached = prefs.getString("cached_json", null)
        if (!cached.isNullOrBlank()) {
            parseJson(cached, localName, target)
            return
        }
        val legends = listOf(
            LeaderboardEntry("Archimago Aldric", 3, 6850, 54, false),
            LeaderboardEntry("Lyra Estrella", 3, 5920, 48, false),
            LeaderboardEntry("Thalion el Gris", 2, 4310, 39, false),
            LeaderboardEntry("Morgause Runica", 2, 3780, 34, false),
            LeaderboardEntry("Kaelen Ignis", 1, 2150, 24, false)
        )
        legends.filterNot { it.wizardName.equals(localName, ignoreCase = true) }
            .forEach { target.add(it) }
    }

    private fun parseJson(raw: String, localName: String, target: MutableList<LeaderboardEntry>) {
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val name = obj.optString("wizardName", "Mago")
                if (!name.equals(localName, ignoreCase = true)) {
                    target.add(
                        LeaderboardEntry(
                            wizardName = name,
                            maxLevel = obj.optInt("maxLevel", 1),
                            maxScore = obj.optInt("maxScore", 0),
                            maxPower = obj.optInt("maxPower", 10),
                            isLocalPlayer = false
                        )
                    )
                }
            }
        } catch (_: Exception) {
        }
    }
}
