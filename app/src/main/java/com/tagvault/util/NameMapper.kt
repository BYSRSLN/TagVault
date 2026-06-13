package com.tagvault.util

/**
 * 女优名字映射工具。
 *
 * 数据库存储简体中文名（用户输入），显示时优先日文汉字/假名，
 * 中文名不同时显示在括号中。复制时同时复制两个名字。
 */
object NameMapper {

    /** CN→JP 映射（简体中文 → 日文汉字/假名） */
    private val CN_TO_JP: Map<String, String> = mapOf(
        "三上悠亚" to "三上悠亜","桃乃木香奈" to "桃乃木かな",
        "明里䌷" to "明里つむぎ","天使萌" to "天使もえ",
        "山手梨爱" to "山手梨愛","小宵虎南" to "小宵こなん",
        "枫可怜" to "楓カレン","七泽美亚" to "七沢みあ",
        "宫下玲奈" to "宮下玲奈","筱田优" to "篠田ゆう",
        "沙月惠奈" to "沙月恵奈","青空光" to "青空ひかり",
        "八挂海" to "八掛うみ","鹫尾芽衣" to "鷲尾めい",
        "凪沙优" to "凪沙ゆう","凉森玲梦" to "涼森れむ",
        "永野一夏" to "永野いち夏","白桃花" to "白桃はな",
        "水川堇" to "水川スミレ","白川柚子" to "白川ゆず",
        "柏木小夏" to "柏木こなつ","椎名空" to "椎名そら",
        "结城莉乃" to "結城りの","藤田梢" to "藤田こずえ",
        "宫岛芽衣" to "宮島めい","蓝芽美月" to "藍芽みずき",
        "羽咲美晴" to "羽咲みはる","东条夏" to "東條なつ",
        "黑川堇" to "黒川すみれ","日向真凛" to "ひなたまりん",
        "波多野结衣" to "波多野結衣","园田美樱" to "園田みおん",
        "楪可怜" to "楪カレン","恋渕桃菜" to "恋渕ももな",
        "真白爱梨" to "真白愛梨","佐仓绊" to "佐倉絆",
        "松野兰" to "松野蘭","夏希栗" to "夏希まろん",
        "小泉日向" to "小泉ひなた",
        // 同字不同体的日文名（保持原样但标记为日文优先）
        "河北彩花" to "河北彩花","石川澪" to "石川澪",
        "伊藤舞雪" to "伊藤舞雪","八蜜凛" to "八蜜凛",
        "蜜美杏" to "蜜美杏",
    )

    /** JP→CN 反向映射（自动构建） */
    private val JP_TO_CN: Map<String, String> by lazy {
        val map = mutableMapOf<String, String>()
        for ((cn, jp) in CN_TO_JP) {
            if (cn != jp) map[jp] = cn
        }
        map
    }

    /**
     * 获取日文名（优先）。无映射时返回原名。
     */
    fun getJapaneseName(cnName: String): String {
        return CN_TO_JP[cnName] ?: cnName
    }

    /**
     * 获取显示名。
     * - 日文名 ≠ 中文名：显示 "日文名 (中文名)"
     * - 日文名 = 中文名：显示原名
     */
    fun getDisplayName(cnName: String): String {
        val jp = CN_TO_JP[cnName]
        return if (jp != null && jp != cnName) "$jp ($cnName)" else cnName
    }

    /**
     * 获取用于复制到剪贴板的文本。
     * - 有日文名且不同：返回 "日文名 中文名"
     * - 相同：返回原名
     */
    fun getCopyName(cnName: String): String {
        val jp = CN_TO_JP[cnName]
        return if (jp != null && jp != cnName) "$jp $cnName" else cnName
    }

    /**
     * 是否已知该女优（在映射表中）
     */
    fun isKnown(cnName: String): Boolean = cnName in CN_TO_JP
}
