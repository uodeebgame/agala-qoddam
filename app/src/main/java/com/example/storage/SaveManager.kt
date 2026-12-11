package com.egyphs.agalaqoddam.storage

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.egyphs.agalaqoddam.engine.GridCell
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.agalaDataStore by preferencesDataStore(name = "agala_qoddam_save")

data class ActiveLevelSnapshot(
    val levelNumber: Int,
    val positions: Map<String, GridCell>,
    val conditionalMovedIds: Set<String>,
    val moveCount: Int,
    val freeTacticalUndosRemaining: Int,
    val usedTier3AutoSolve: Boolean
)

data class LaneSaveData(
    val schemaVersion: Int = 1,
    val highestUnlockedLevel: Int = 1,
    val bestMovesByLevel: Map<Int, Int> = emptyMap(),
    val starsByLevel: Map<Int, Int> = emptyMap(),
    val activeLevelSnapshot: ActiveLevelSnapshot? = null,
    val dailyFreeHintDate: String = "",
    val dailyFreeHintsUsed: Int = 0,
    val isAdFreeUser: Boolean = false,
    val isFirstSessionCompleted: Boolean = false,
    val musicEnabled: Boolean = true,
    val ambienceEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val voicesEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val musicVolume: Float = 0.78f,
    val ambienceVolume: Float = 0.42f,
    val sfxVolume: Float = 0.90f,
    val voicesVolume: Float = 1.00f
)

class SaveManager(private val context: Context) {

    private val saveKey = stringPreferencesKey("lane_save_json_v1")

    val saveFlow: Flow<LaneSaveData> = context.agalaDataStore.data.map { prefs ->
        val raw = prefs[saveKey]
        if (raw.isNullOrBlank()) LaneSaveData() else decode(raw)
    }

    suspend fun load(): LaneSaveData = saveFlow.first()

    suspend fun update(transform: (LaneSaveData) -> LaneSaveData): LaneSaveData {
        var result = LaneSaveData()
        context.agalaDataStore.edit { prefs ->
            val current = prefs[saveKey]?.let { decode(it) } ?: LaneSaveData()
            result = transform(current)
            prefs[saveKey] = encode(result)
        }
        return result
    }

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    companion object {
        fun encode(data: LaneSaveData): String {
            val root = JSONObject()
            root.put("schemaVersion", data.schemaVersion)
            root.put("highestUnlockedLevel", data.highestUnlockedLevel)
            root.put("dailyFreeHintDate", data.dailyFreeHintDate)
            root.put("dailyFreeHintsUsed", data.dailyFreeHintsUsed)
            root.put("isAdFreeUser", data.isAdFreeUser)
            root.put("isFirstSessionCompleted", data.isFirstSessionCompleted)
            root.put("musicEnabled", data.musicEnabled)
            root.put("ambienceEnabled", data.ambienceEnabled)
            root.put("sfxEnabled", data.sfxEnabled)
            root.put("voicesEnabled", data.voicesEnabled)
            root.put("hapticsEnabled", data.hapticsEnabled)
            root.put("musicVolume", data.musicVolume.coerceIn(0f, 1f).toDouble())
            root.put("ambienceVolume", data.ambienceVolume.coerceIn(0f, 1f).toDouble())
            root.put("sfxVolume", data.sfxVolume.coerceIn(0f, 1f).toDouble())
            root.put("voicesVolume", data.voicesVolume.coerceIn(0f, 1f).toDouble())

            val bestObj = JSONObject()
            data.bestMovesByLevel.forEach { (k, v) -> bestObj.put(k.toString(), v) }
            root.put("bestMovesByLevel", bestObj)

            val starsObj = JSONObject()
            data.starsByLevel.forEach { (k, v) -> starsObj.put(k.toString(), v) }
            root.put("starsByLevel", starsObj)

            data.activeLevelSnapshot?.let { snap ->
                val snapObj = JSONObject()
                snapObj.put("levelNumber", snap.levelNumber)
                snapObj.put("moveCount", snap.moveCount)
                snapObj.put("freeTacticalUndosRemaining", snap.freeTacticalUndosRemaining)
                snapObj.put("usedTier3AutoSolve", snap.usedTier3AutoSolve)

                val posObj = JSONObject()
                snap.positions.forEach { (id, cell) ->
                    val cellObj = JSONObject()
                    cellObj.put("row", cell.row)
                    cellObj.put("col", cell.col)
                    posObj.put(id, cellObj)
                }
                snapObj.put("positions", posObj)

                val movedArr = JSONArray()
                snap.conditionalMovedIds.forEach { movedArr.put(it) }
                snapObj.put("conditionalMovedIds", movedArr)

                root.put("activeLevelSnapshot", snapObj)
            }
            return root.toString()
        }

        fun decode(raw: String): LaneSaveData {
            return try {
                val root = JSONObject(raw)
                val bestMap = HashMap<Int, Int>()
                root.optJSONObject("bestMovesByLevel")?.let { obj ->
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        k.toIntOrNull()?.let { lvl -> bestMap[lvl] = obj.optInt(k, 0) }
                    }
                }
                val starsMap = HashMap<Int, Int>()
                root.optJSONObject("starsByLevel")?.let { obj ->
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        k.toIntOrNull()?.let { lvl -> starsMap[lvl] = obj.optInt(k, 0) }
                    }
                }
                val snap = root.optJSONObject("activeLevelSnapshot")?.let { snapObj ->
                    val posMap = HashMap<String, GridCell>()
                    snapObj.optJSONObject("positions")?.let { posObj ->
                        val keys = posObj.keys()
                        while (keys.hasNext()) {
                            val id = keys.next()
                            posObj.optJSONObject(id)?.let { c ->
                                posMap[id] = GridCell(c.optInt("row"), c.optInt("col"))
                            }
                        }
                    }
                    val movedSet = HashSet<String>()
                    snapObj.optJSONArray("conditionalMovedIds")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            movedSet.add(arr.optString(i))
                        }
                    }
                    ActiveLevelSnapshot(
                        levelNumber = snapObj.optInt("levelNumber", 1),
                        positions = posMap,
                        conditionalMovedIds = movedSet,
                        moveCount = snapObj.optInt("moveCount", 0),
                        freeTacticalUndosRemaining = snapObj.optInt("freeTacticalUndosRemaining", 3),
                        usedTier3AutoSolve = snapObj.optBoolean("usedTier3AutoSolve", false)
                    )
                }
                fun optFloat(key: String, default: Float): Float {
                    val v = root.optDouble(key, default.toDouble())
                    return if (v.isNaN()) default else v.toFloat().coerceIn(0f, 1f)
                }
                LaneSaveData(
                    schemaVersion = root.optInt("schemaVersion", 1),
                    highestUnlockedLevel = root.optInt("highestUnlockedLevel", 1).coerceAtLeast(1),
                    bestMovesByLevel = bestMap,
                    starsByLevel = starsMap,
                    activeLevelSnapshot = snap,
                    dailyFreeHintDate = root.optString("dailyFreeHintDate", ""),
                    dailyFreeHintsUsed = root.optInt("dailyFreeHintsUsed", 0),
                    isAdFreeUser = root.optBoolean("isAdFreeUser", false),
                    isFirstSessionCompleted = root.optBoolean("isFirstSessionCompleted", false),
                    musicEnabled = root.optBoolean("musicEnabled", true),
                    ambienceEnabled = root.optBoolean("ambienceEnabled", true),
                    sfxEnabled = root.optBoolean("sfxEnabled", true),
                    voicesEnabled = root.optBoolean("voicesEnabled", true),
                    hapticsEnabled = root.optBoolean("hapticsEnabled", true),
                    musicVolume = optFloat("musicVolume", 0.78f),
                    ambienceVolume = optFloat("ambienceVolume", 0.42f),
                    sfxVolume = optFloat("sfxVolume", 0.90f),
                    voicesVolume = optFloat("voicesVolume", 1.00f)
                )
            } catch (_: Exception) {
                LaneSaveData()
            }
        }
    }
}
