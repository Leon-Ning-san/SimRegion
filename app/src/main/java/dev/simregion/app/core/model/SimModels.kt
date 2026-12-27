package dev.simregion.app.core.model

import org.json.JSONArray
import org.json.JSONObject

data class SimSlotSnapshot(
    val slotNumber: Int,
    val subId: Int,
    val carrierName: String,
    val simCountryIso: String,
    val networkCountryIso: String,
    val operatorNumeric: String,
    val mcc: String,
    val mnc: String,
    val inferredPhysicalIso: String?,
    val hasRestoreSnapshot: Boolean,
    val restoreTargetIso: String?,
    val isDefaultData: Boolean,
    val isReady: Boolean
) {
    val isOverridden: Boolean
        get() = hasRestoreSnapshot ||
            (restoreTargetIso != null && simCountryIso.isNotEmpty() &&
                !simCountryIso.equals(restoreTargetIso, ignoreCase = true))

    val slotCode: String
        get() = "SIM_%02d".format(slotNumber)

    fun toJson(): JSONObject = JSONObject().apply {
        put("slotNumber", slotNumber)
        put("slotCode", slotCode)
        put("subId", subId)
        put("carrierName", carrierName)
        put("simCountryIso", simCountryIso)
        put("networkCountryIso", networkCountryIso)
        put("operatorNumeric", operatorNumeric)
        put("mcc", mcc)
        put("mnc", mnc)
        put("inferredPhysicalIso", inferredPhysicalIso ?: JSONObject.NULL)
        put("hasRestoreSnapshot", hasRestoreSnapshot)
        put("restoreTargetIso", restoreTargetIso ?: JSONObject.NULL)
        put("isDefaultData", isDefaultData)
        put("isReady", isReady)
        put("isOverridden", isOverridden)
    }
}

enum class CheckState(val monoLabel: String, val zhLabel: String) {
    PASS("PASS", "通过"),
    WARN("WARN", "待确认"),
    FAIL("FAIL", "未就绪"),
    PENDING("IDLE", "未检测")
}

data class DiagnosticCheck(
    val code: String,
    val title: String,
    val detail: String,
    val metric: String,
    val state: CheckState
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("code", code)
        put("title", title)
        put("detail", detail)
        put("metric", metric)
        put("state", state.monoLabel)
    }
}

data class ProbeResult(
    val ok: Boolean,
    val instrumentationUid: Int,
    val carrierConfigMethod: String,
    val apiLevel: Int,
    val rawMessage: String,
    val error: String? = null
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("ok", ok)
        put("instrumentationUid", instrumentationUid)
        put("carrierConfigMethod", carrierConfigMethod)
        put("apiLevel", apiLevel)
        put("rawMessage", rawMessage)
        put("error", error ?: JSONObject.NULL)
    }
}

data class OperationOutcome(
    val ok: Boolean,
    val action: String,
    val subId: Int,
    val targetIso: String,
    val verifiedIso: String,
    val reloadObserved: Boolean,
    val message: String,
    val elapsedMs: Long
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("ok", ok)
        put("action", action)
        put("subId", subId)
        put("targetIso", targetIso)
        put("verifiedIso", verifiedIso)
        put("reloadObserved", reloadObserved)
        put("message", message)
        put("elapsedMs", elapsedMs)
    }
}

data class DiagnosticReport(
    val schemaVersion: String = "simregion.diag.v1",
    val packageName: String,
    val versionName: String,
    val versionCode: Int,
    val deviceModel: String,
    val androidRelease: String,
    val apiLevel: Int,
    val phonePermissionGranted: Boolean,
    val shizukuInstalled: Boolean,
    val shizukuRunning: Boolean,
    val shizukuPermissionGranted: Boolean,
    val shizukuUid: Int,
    val sims: List<SimSlotSnapshot>,
    val checks: List<DiagnosticCheck>,
    val probeResult: ProbeResult?,
    val generatedAtEpochMs: Long
) {
    val activeSimCount: Int get() = sims.size
    val overriddenCount: Int get() = sims.count { it.isOverridden }
    val snapshotCount: Int get() = sims.count { it.hasRestoreSnapshot }
    val isReadyForWrite: Boolean
        get() = phonePermissionGranted && shizukuRunning && shizukuPermissionGranted

    fun toJson(): JSONObject = JSONObject().apply {
        put("schemaVersion", schemaVersion)
        put("app", JSONObject().apply {
            put("packageName", packageName)
            put("versionName", versionName)
            put("versionCode", versionCode)
        })
        put("device", JSONObject().apply {
            put("model", deviceModel)
            put("androidRelease", androidRelease)
            put("apiLevel", apiLevel)
        })
        put("permissions", JSONObject().apply {
            put("readPhoneState", phonePermissionGranted)
            put("shizukuInstalled", shizukuInstalled)
            put("shizukuRunning", shizukuRunning)
            put("shizukuGranted", shizukuPermissionGranted)
            put("shizukuUid", shizukuUid)
            put("readyForWrite", isReadyForWrite)
        })
        put("summary", JSONObject().apply {
            put("activeSimCount", activeSimCount)
            put("overriddenCount", overriddenCount)
            put("snapshotCount", snapshotCount)
        })
        put("sims", JSONArray().apply { sims.forEach { put(it.toJson()) } })
        put("checks", JSONArray().apply { checks.forEach { put(it.toJson()) } })
        put("probe", probeResult?.toJson() ?: JSONObject.NULL)
        put("generatedAtEpochMs", generatedAtEpochMs)
    }

    fun toPrettyJson(): String = toJson().toString(2)
}
