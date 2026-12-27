package dev.simregion.app.core.data

enum class RegionGroup(val zhLabel: String, val monoCode: String) {
    ALL("全部", "ALL"),
    ASIA("亚太", "APAC"),
    EUROPE("欧洲", "EUR"),
    AMERICAS("美洲", "AMER"),
    MEA("中东非洲", "MEA")
}

data class RegionPreset(
    val serial: String,
    val code: String,
    val zhName: String,
    val enName: String,
    val group: RegionGroup,
    val primaryMcc: String
)

object RegionCatalog {
    val presets: List<RegionPreset> = listOf(
        RegionPreset("R_01", "JP", "日本", "Japan", RegionGroup.ASIA, "440"),
        RegionPreset("R_02", "US", "美国", "United States", RegionGroup.AMERICAS, "310"),
        RegionPreset("R_03", "SG", "新加坡", "Singapore", RegionGroup.ASIA, "525"),
        RegionPreset("R_04", "TW", "中国台湾", "Taiwan", RegionGroup.ASIA, "466"),
        RegionPreset("R_05", "HK", "中国香港", "Hong Kong", RegionGroup.ASIA, "454"),
        RegionPreset("R_06", "KR", "韩国", "South Korea", RegionGroup.ASIA, "450"),
        RegionPreset("R_07", "GB", "英国", "United Kingdom", RegionGroup.EUROPE, "234"),
        RegionPreset("R_08", "DE", "德国", "Germany", RegionGroup.EUROPE, "262"),
        RegionPreset("R_09", "FR", "法国", "France", RegionGroup.EUROPE, "208"),
        RegionPreset("R_10", "AU", "澳大利亚", "Australia", RegionGroup.ASIA, "505"),
        RegionPreset("R_11", "CA", "加拿大", "Canada", RegionGroup.AMERICAS, "302"),
        RegionPreset("R_12", "CN", "中国大陆", "China Mainland", RegionGroup.ASIA, "460"),
        RegionPreset("R_13", "MO", "中国澳门", "Macao", RegionGroup.ASIA, "455"),
        RegionPreset("R_14", "MY", "马来西亚", "Malaysia", RegionGroup.ASIA, "502"),
        RegionPreset("R_15", "TH", "泰国", "Thailand", RegionGroup.ASIA, "520"),
        RegionPreset("R_16", "VN", "越南", "Vietnam", RegionGroup.ASIA, "452"),
        RegionPreset("R_17", "ID", "印度尼西亚", "Indonesia", RegionGroup.ASIA, "510"),
        RegionPreset("R_18", "PH", "菲律宾", "Philippines", RegionGroup.ASIA, "515"),
        RegionPreset("R_19", "IN", "印度", "India", RegionGroup.ASIA, "404"),
        RegionPreset("R_20", "NZ", "新西兰", "New Zealand", RegionGroup.ASIA, "530"),
        RegionPreset("R_21", "NL", "荷兰", "Netherlands", RegionGroup.EUROPE, "204"),
        RegionPreset("R_22", "CH", "瑞士", "Switzerland", RegionGroup.EUROPE, "228"),
        RegionPreset("R_23", "IT", "意大利", "Italy", RegionGroup.EUROPE, "222"),
        RegionPreset("R_24", "ES", "西班牙", "Spain", RegionGroup.EUROPE, "214"),
        RegionPreset("R_25", "PT", "葡萄牙", "Portugal", RegionGroup.EUROPE, "268"),
        RegionPreset("R_26", "SE", "瑞典", "Sweden", RegionGroup.EUROPE, "240"),
        RegionPreset("R_27", "NO", "挪威", "Norway", RegionGroup.EUROPE, "242"),
        RegionPreset("R_28", "FI", "芬兰", "Finland", RegionGroup.EUROPE, "244"),
        RegionPreset("R_29", "PL", "波兰", "Poland", RegionGroup.EUROPE, "260"),
        RegionPreset("R_30", "IE", "爱尔兰", "Ireland", RegionGroup.EUROPE, "272"),
        RegionPreset("R_31", "TR", "土耳其", "Turkey", RegionGroup.EUROPE, "286"),
        RegionPreset("R_32", "BR", "巴西", "Brazil", RegionGroup.AMERICAS, "724"),
        RegionPreset("R_33", "MX", "墨西哥", "Mexico", RegionGroup.AMERICAS, "334"),
        RegionPreset("R_34", "AR", "阿根廷", "Argentina", RegionGroup.AMERICAS, "722"),
        RegionPreset("R_35", "AE", "阿联酋", "United Arab Emirates", RegionGroup.MEA, "424"),
        RegionPreset("R_36", "ZA", "南非", "South Africa", RegionGroup.MEA, "655")
    )

    fun findByCode(code: String): RegionPreset? =
        presets.firstOrNull { it.code.equals(code, ignoreCase = true) }

    fun displayNameFor(code: String): String {
        val normalized = code.trim().uppercase()
        if (normalized.isEmpty()) return "未指定"
        return findByCode(normalized)?.zhName ?: "自定义地区"
    }
}
