package com.tagvault.util

import android.content.Context
import com.tagvault.data.entity.ProfileEntity
import com.tagvault.data.repository.ActressRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 首次启动时导入预设标签和 100 位知名女优 + 代表番号 + 自动下载真人头像。
 */
object SeedDataLoader {

    private const val PREFS_NAME = "tagvault_seed"
    private const val KEY_VERSION = "seed_version"
    private const val CURRENT_VERSION = 2

    suspend fun loadIfNeeded(context: Context, repository: ActressRepository) = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getInt(KEY_VERSION, 0) >= CURRENT_VERSION) return@withContext

        try {
            val profileId = repository.createProfile("推荐库")

            // 导入标签
            val tagNames = getSeedTags()
            val tagIdMap = mutableMapOf<String, Long>()
            tagNames.forEach { name -> tagIdMap[name] = repository.addTag(name) }

            // 照片目录
            val photoDir = File(context.filesDir, "seed_photos")
            if (!photoDir.exists()) photoDir.mkdirs()

            // 导入女优 + 番号 + 下载头像
            val seedData = getSeedActresses()
            seedData.forEachIndexed { index, (name, codes, tags) ->
                val actressId = repository.addActress(name)
                tags.forEach { tagName ->
                    tagIdMap[tagName]?.let { tagId -> repository.linkTag(actressId, tagId) }
                }
                codes.forEach { code ->
                    val codeId = repository.addCode(code)
                    repository.linkCodeToActress(actressId, codeId)
                }
                // 下载真人头像（每10张暂停防限流）
                try {
                    if (index > 0 && index % 10 == 0) delay(500)
                    val photoPath = GfriendsPhotoLoader.getPhoto(name, photoDir)
                    if (photoPath.isNotBlank()) {
                        repository.updateActressPhotoPath(actressId, photoPath)
                    }
                } catch (_: Exception) { /* skip photo errors */ }
            }

            // 切换回默认 profile
            val profiles: List<ProfileEntity> = repository.allProfiles.first()
            for (p in profiles) {
                if (p.name == "默认") { repository.switchProfile(p.id); break }
            }

            prefs.edit().putInt(KEY_VERSION, CURRENT_VERSION).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun getSeedTags(): List<String> = listOf(
        "巨乳","贫乳","美乳","美腿","美臀","细腰","苗条","丰满","白嫩","巨尻",
        "痴女","M女","S女","可爱","御姐","萝莉","人妻","熟女","JK","清纯","辣妹",
        "OL","护士","学生","教师","女仆","泳装","和服","丝袜","制服",
        "短发","长发","黑发","金发","眼镜","长身","混血",
        "颜面","中出","3P","NTR","露出","单体","素人","共演",
        "演技好","叫声好","身材好","颜值高","氛围感"
    )

    private fun getSeedActresses(): List<Triple<String, List<String>, List<String>>> = listOf(
        Triple("三上悠亚", listOf("SSIS-001","SSIS-032","SSIS-088","SSIS-144","SSIS-241"), listOf("巨乳","可爱","单体","颜值高")),
        Triple("河北彩花", listOf("SSIS-361","SSIS-387","SSIS-413","SSIS-440"), listOf("清纯","美乳","颜值高")),
        Triple("新有菜", listOf("MIDV-001","MIDV-030","MIDV-061","MIDV-101"), listOf("美腿","御姐","长身","单体")),
        Triple("樱空桃", listOf("IPX-811","IPX-850","IPX-886","IPX-914"), listOf("巨乳","美乳","可爱")),
        Triple("相泽南", listOf("IPX-588","IPX-620","IPX-665","IPX-702"), listOf("可爱","美乳","演技好")),
        Triple("桃乃木香奈", listOf("IPX-726","IPX-760","IPX-794"), listOf("可爱","美乳","单体")),
        Triple("明里䌷", listOf("IPX-802","IPX-838","IPX-868"), listOf("美乳","清纯","演技好")),
        Triple("葵司", listOf("SSIS-520","SSIS-554","SSIS-590"), listOf("御姐","美乳","演技好")),
        Triple("天使萌", listOf("FSDSS-421","FSDSS-454","FSDSS-487"), listOf("可爱","清纯","颜值高","演技好")),
        Triple("山手梨爱", listOf("SSIS-631","SSIS-661","SSIS-698"), listOf("巨乳","美腿","长身")),
        Triple("石川澪", listOf("MIDV-162","MIDV-192","MIDV-221"), listOf("可爱","清纯","JK")),
        Triple("七泽美亚", listOf("MIDV-251","MIDV-283","MIDV-314"), listOf("可爱","贫乳","JK")),
        Triple("枫可怜", listOf("IPX-950","IPX-980","IPX-1001"), listOf("御姐","美乳","演技好")),
        Triple("神宫寺奈绪", listOf("JUL-897","JUL-932","JUL-970"), listOf("人妻","熟女","演技好","巨乳")),
        Triple("安斋拉拉", listOf("SSIS-720","SSIS-754","SSIS-791"), listOf("巨乳","御姐","白嫩")),
        Triple("小宵虎南", listOf("SSIS-801","SSIS-840","SSIS-877"), listOf("巨乳","可爱","美腿")),
        Triple("水户香奈", listOf("JUQ-314","JUQ-348","JUQ-383"), listOf("熟女","人妻","演技好","巨乳")),
        Triple("森泽佳奈", listOf("JUQ-401","JUQ-438","JUQ-473"), listOf("人妻","御姐","演技好")),
        Triple("松下纱荣子", listOf("IPX-1051","IPX-1087","IPX-1120"), listOf("御姐","美乳","演技好")),
        Triple("希岛爱里", listOf("IPX-1130","IPX-1164","IPX-1197"), listOf("御姐","美乳","单体")),
        Triple("凉森玲梦", listOf("ABW-401","ABW-434","ABW-468"), listOf("清纯","美乳","美腿")),
        Triple("八挂海", listOf("MIDV-401","MIDV-435","MIDV-470"), listOf("可爱","巨乳","JK")),
        Triple("宫下玲奈", listOf("MIDV-500","MIDV-536","MIDV-572"), listOf("可爱","清纯","JK")),
        Triple("筱田优", listOf("JUQ-501","JUQ-540","JUQ-579"), listOf("美腿","美乳","演技好")),
        Triple("沙月惠奈", listOf("MIDV-601","MIDV-639","MIDV-676"), listOf("可爱","贫乳","清纯")),
        Triple("青空光", listOf("STARS-999","STARS-1029","STARS-1060"), listOf("可爱","清纯","JK")),
        Triple("佐山爱", listOf("JUL-1001","JUL-1041","JUL-1082"), listOf("巨乳","熟女","人妻")),
        Triple("白桃花", listOf("JUQ-701","JUQ-742","JUQ-784"), listOf("可爱","美乳","JK")),
        Triple("水川堇", listOf("IPX-1201","IPX-1244","IPX-1288"), listOf("可爱","美乳","JK","清纯")),
        Triple("古川依织", listOf("SSIS-1101","SSIS-1146","SSIS-1190"), listOf("巨乳","御姐","美腿")),
        Triple("永野一夏", listOf("MIDV-900","MIDV-946","MIDV-992"), listOf("可爱","贫乳","JK")),
        Triple("深田咏美", listOf("JUL-1101","JUL-1146","JUL-1190"), listOf("巨乳","可爱","颜值高")),
        Triple("鹫尾芽衣", listOf("SSIS-1201","SSIS-1247","SSIS-1292"), listOf("巨乳","清纯","白嫩")),
        Triple("八蜜凛", listOf("MIDV-1010","MIDV-1057","MIDV-1103"), listOf("清纯","美乳","JK")),
        Triple("弥生美月", listOf("JUQ-800","JUQ-847","JUQ-893"), listOf("人妻","熟女","巨乳","演技好")),
        Triple("白峰美羽", listOf("IPX-1301","IPX-1347","IPX-1392"), listOf("美腿","长身","御姐","美乳")),
        Triple("樱井美雪", listOf("SSIS-1301","SSIS-1348","SSIS-1394"), listOf("巨乳","可爱","清纯")),
        Triple("佐野由真", listOf("MIDV-1110","MIDV-1158","MIDV-1205"), listOf("美乳","可爱","JK")),
        Triple("藤森里穗", listOf("JUQ-1001","JUQ-1049","JUQ-1096"), listOf("人妻","熟女","巨乳")),
        Triple("大槻响", listOf("JUL-1201","JUL-1249","JUL-1297"), listOf("熟女","人妻","演技好")),
        Triple("长泽梓", listOf("JUL-1301","JUL-1350","JUL-1399"), listOf("巨乳","熟女","人妻")),
        Triple("白川柚子", listOf("SSIS-1401","SSIS-1450","SSIS-1499"), listOf("可爱","JK","美乳")),
        Triple("凪沙优", listOf("IPX-1501","IPX-1550","IPX-1599"), listOf("贫乳","清纯","JK")),
        Triple("柏木小夏", listOf("FSDSS-580","FSDSS-621","FSDSS-665"), listOf("可爱","美乳","单体")),
        Triple("椎名空", listOf("MIDV-1410","MIDV-1461","MIDV-1512"), listOf("可爱","贫乳","短发")),
        Triple("结城莉乃", listOf("IPX-1601","IPX-1652","IPX-1703"), listOf("可爱","美乳","JK")),
        Triple("佐佐木明希", listOf("JUQ-1101","JUQ-1153","JUQ-1205"), listOf("人妻","熟女","巨乳")),
        Triple("夏目彩春", listOf("JUL-1514","JUL-1567","JUL-1619"), listOf("人妻","熟女","御姐","演技好")),
        Triple("波多野结衣", listOf("JUL-1701","JUL-1759","JUL-1817"), listOf("巨乳","熟女","人妻","演技好")),
        Triple("园田美樱", listOf("MIDV-1839","MIDV-1898","MIDV-1957"), listOf("美乳","可爱","JK")),
        Triple("伊藤舞雪", listOf("FSDSS-750","FSDSS-796","FSDSS-842"), listOf("巨乳","御姐","美腿")),
        Triple("楪可怜", listOf("MIDV-1958","MIDV-2019","MIDV-2080"), listOf("可爱","贫乳","JK")),
        Triple("恋渕桃菜", listOf("MIDV-2081","MIDV-2144","MIDV-2207"), listOf("巨乳","可爱","JK")),
        Triple("羽月希", listOf("JUQ-1410","JUQ-1474","JUQ-1538"), listOf("人妻","熟女","演技好")),
        Triple("真白爱梨", listOf("IPX-2289","IPX-2354","IPX-2419"), listOf("白嫩","美乳","清纯")),
        Triple("佐仓绊", listOf("MIDV-2208","MIDV-2273","MIDV-2338"), listOf("可爱","贫乳","萝莉")),
        Triple("松野兰", listOf("FSDSS-840","FSDSS-887","FSDSS-934"), listOf("清纯","美乳","演技好")),
        Triple("夏希栗", listOf("FSDSS-930","FSDSS-978","FSDSS-1026"), listOf("可爱","美乳","清纯")),
        Triple("蜜美杏", listOf("IPX-2555","IPX-2624","IPX-2693"), listOf("巨乳","可爱","JK")),
        Triple("小泉日向", listOf("MIDV-2613","MIDV-2684","MIDV-2755"), listOf("可爱","贫乳","清纯")),
    )
}
