package com.kaogongbox.games.idioms

import com.kaogongbox.core.matching.MatchModeOption
import com.kaogongbox.core.matching.MatchPairItem

enum class IdiomGroup(val id: String, val label: String) {
    TONE("tone", "感情色彩"),
    SCOPE("scope", "语义对象")
}

data class IdiomQuestionItem(
    val id: String,
    val sentence: String,
    val correctWord: String,
    val distractorWord: String,
    val group: IdiomGroup,
    val mnemonicTag: String,
    val memoryGuide: String
) {
    fun toMatchPairItem(): MatchPairItem = MatchPairItem(
        id = id,
        leftText = correctWord,
        rightText = distractorWord,
        groupId = group.id,
        groupLabel = group.label,
        mnemonicTag = mnemonicTag,
        memoryGuide = memoryGuide
    )
}

object IdiomData {
    const val GAME_ID = "idioms"

    val modes: List<MatchModeOption> = listOf(
        MatchModeOption("all", "全部混合"),
        MatchModeOption("tone", "感情色彩", groupIdFilter = IdiomGroup.TONE.id),
        MatchModeOption("scope", "语义对象", groupIdFilter = IdiomGroup.SCOPE.id),
        MatchModeOption("weakness", "弱项强化", isWeaknessMode = true)
    )

    val allItems: List<IdiomQuestionItem> = listOf(
        // 感情色彩 (16组)
        IdiomQuestionItem(
            "id_tone_1",
            "面对网络谣言，我们要保持理性思考，切忌盲目转发，为虚假信息____。",
            "推波助澜", "顺水推舟", IdiomGroup.TONE, "贬义陷阱",
            "「推波助澜」多用于助长坏事（贬义）；「顺水推舟」指顺应情势办成某事（中性偏灵活）。"
        ),
        IdiomQuestionItem(
            "id_tone_2",
            "张桂梅老师数十年如一日____地托举起大山女孩的大学梦，令人动容。",
            "殚精竭虑", "处心积虑", IdiomGroup.TONE, "褒贬对立",
            "「殚精竭虑」是褒义，指耗尽精力谋划好事；「处心积虑」是贬义，指千方百计图谋坏事。"
        ),
        IdiomQuestionItem(
            "id_tone_3",
            "周末的新华书店里____，家长带着孩子安静地挑选着课外读物。",
            "门庭若市", "炙手可热", IdiomGroup.TONE, "对象+褒贬",
            "「门庭若市」形容来客很多、热闹；「炙手可热」是贬义，专指权势极盛、气焰嚣张。"
        ),
        IdiomQuestionItem(
            "id_tone_4",
            "每逢假期，这座千年古镇的青石板路上总是____，游人如织。",
            "络绎不绝", "趋之若鹜", IdiomGroup.TONE, "贬义陷阱",
            "「络绎不绝」形容人车往来不断（中性）；「趋之若鹜」像鸭子一样成群追逐（贬义，多指追逐名利）。"
        ),
        IdiomQuestionItem(
            "id_tone_5",
            "袁隆平院士被誉为杂交水稻研究的____，为世界粮食安全作出巨大贡献。",
            "开山鼻祖", "始作俑者", IdiomGroup.TONE, "褒贬对立",
            "「开山鼻祖」指开创正面事业的创始人（褒）；「始作俑者」指带头干坏事的人（贬）。"
        ),
        IdiomQuestionItem(
            "id_tone_6",
            "这部古典改编剧既保留了戏曲神韵，又贴近当代审美，堪称____之作。",
            "雅俗共赏", "附庸风雅", IdiomGroup.TONE, "褒贬对立",
            "「雅俗共赏」褒义，文化水平高下都能欣赏；「附庸风雅」贬义，指不懂装懂凑热闹。"
        ),
        IdiomQuestionItem(
            "id_tone_7",
            "现代智能手机功能日益强大，虽然并非____，却已能解决日常绝大多数需求。",
            "无所不能", "无所不为", IdiomGroup.TONE, "褒贬对立",
            "「无所不能」指能力极强、什么都能做；「无所不为」指什么坏事都干得出来（贬义）。"
        ),
        IdiomQuestionItem(
            "id_tone_8",
            "听到中国代表团再夺金牌的消息，训练馆里一片____。",
            "喜气洋洋", "弹冠相庆", IdiomGroup.TONE, "贬义陷阱",
            "「弹冠相庆」是贬义，特指坏人看到同伙升官或得势而互相庆贺，绝不能用于正面喜事！"
        ),
        IdiomQuestionItem(
            "id_tone_9",
            "得知校友遭遇突发重病，同学们纷纷____，两天内就筹齐了手术费用。",
            "倾囊相助", "倾巢而出", IdiomGroup.TONE, "贬义陷阱",
            "「倾囊相助」指拿出所有钱财帮助别人（褒）；「倾巢而出」比喻敌人/坏人全体出动（贬）。"
        ),
        IdiomQuestionItem(
            "id_tone_10",
            "在政策听证会上，几位青年代表依据详实调研数据____，赢得阵阵掌声。",
            "侃侃而谈", "夸夸其谈", IdiomGroup.TONE, "褒贬对立",
            "「侃侃而谈」是从容不迫、有理有据地谈（褒）；「夸夸其谈」是说话浮夸不切实际（贬）。"
        ),
        IdiomQuestionItem(
            "id_tone_11",
            "科研团队十年来____地打磨核心算法，终于突破了卡脖子难题。",
            "坚持不懈", "一意孤行", IdiomGroup.TONE, "褒贬对立",
            "「坚持不懈」指守正坚持（褒）；「一意孤行」指不听劝告固执己见（贬）。"
        ),
        IdiomQuestionItem(
            "id_tone_12",
            "听到社区要举办趣味运动会，平时爱锻炼的张大爷立刻____地报了名。",
            "跃跃欲试", "蠢蠢欲动", IdiomGroup.TONE, "褒贬对立",
            "「跃跃欲试」指心里急切地想尝试（褒/中性）；「蠢蠢欲动」指坏人或不良势力准备搞破坏（贬）。"
        ),
        IdiomQuestionItem(
            "id_tone_13",
            "两支高校辩论队实力____，决赛现场攻防转换极快，悬念一直留到最后。",
            "旗鼓相当", "半斤八两", IdiomGroup.TONE, "褒贬差异",
            "「旗鼓相当」多用于正面较量、势均力敌；「半斤八两」多含贬义，指彼此都不怎么样。"
        ),
        IdiomQuestionItem(
            "id_tone_14",
            "面对无理指责，他拿出完整的沟通记录，____地维护了自己的正当权益。",
            "理直气壮", "振振有词", IdiomGroup.TONE, "褒贬差异",
            "「理直气壮」是因为真正占理而底气足（褒）；「振振有词」常指强词夺理还自以为是（贬）。"
        ),
        IdiomQuestionItem(
            "id_tone_15",
            "学好资料分析不能急躁，必须按照从概念到速算的路径____地推进。",
            "循序渐进", "亦步亦趋", IdiomGroup.TONE, "褒贬对立",
            "「循序渐进」指按步骤稳步提升（褒）；「亦步亦趋」指没有主见、处处模仿别人（贬）。"
        ),
        IdiomQuestionItem(
            "id_tone_16",
            "作为专业科普作者，写文章务必严谨核实出处，万不可凭借印象____。",
            "信口开河", "出口成章", IdiomGroup.TONE, "褒贬对立",
            "「信口开河」指随口乱说、不负责任（贬）；「出口成章」形容文思敏捷、才华横溢（褒）。"
        ),

        // 语义对象 / 常见误用 (16组)
        IdiomQuestionItem(
            "id_scope_1",
            "对于同事提出的优化建议，他表面点头，心里却____，认为不过是老生常谈。",
            "不以为然", "不以为意", IdiomGroup.SCOPE, "高频双胞胎",
            "「不以为然」= 不认为是对的（表示不同意）；「不以为意」= 不放在心上（表示不重视）。"
        ),
        IdiomQuestionItem(
            "id_scope_2",
            "随着国产大模型快速迭代，许多小团队在算力储备上已难以____。",
            "望其项背", "望尘莫及", IdiomGroup.SCOPE, "否定句陷阱",
            "「望其项背」多用于否定句（难以望其项背）；「望尘莫及」本身已含「追不上」的否定语义，不能再用「难以」修饰！"
        ),
        IdiomQuestionItem(
            "id_scope_3",
            "每次突发暴雨防汛抢险，基层党员干部总是____，第一时间冲进积水路段。",
            "一马当先", "首当其冲", IdiomGroup.SCOPE, "对象区分",
            "「首当其冲」指最先受到攻击或遭遇灾难（非主动冲锋！）；主动带头冲锋用「一马当先」。"
        ),
        IdiomQuestionItem(
            "id_scope_4",
            "如果不先摸清群众真实诉求就盲目上马项目，结果只会与惠民初衷____。",
            "南辕北辙", "背道而驰", IdiomGroup.SCOPE, "主语一致",
            "「南辕北辙」强调「自己的行动」和「自己的目的」相反；「背道而驰」强调两者方向完全相反。"
        ),
        IdiomQuestionItem(
            "id_scope_5",
            "治理电信诈骗不能只靠事后封号这种____之举，更要切断黑灰产资金链。",
            "扬汤止沸", "釜底抽薪", IdiomGroup.SCOPE, "治标vs治本",
            "「扬汤止沸」是治标不治本；「釜底抽薪」是从根本上彻底解决问题。"
        ),
        IdiomQuestionItem(
            "id_scope_6",
            "尽管备考时间仓促，他这次模考的行测成绩也算____，顺利过了进面线。",
            "差强人意", "不尽如人意", IdiomGroup.SCOPE, "望文生义",
            "「差强人意」不是让人不满意！它指「大体上还能让人满意」（差=稍微，强=振奋）。"
        ),
        IdiomQuestionItem(
            "id_scope_7",
            "国家队主场赛事开哨前，整座体育中心周边可谓____，球迷几乎全都涌入看台。",
            "万人空巷", "门可罗雀", IdiomGroup.SCOPE, "望文生义",
            "「万人空巷」不是街上冷清！它指家家户户都走出家门聚在一起看盛况，形容极为轰动热闹。"
        ),
        IdiomQuestionItem(
            "id_scope_8",
            "老一辈人大多____，故土难离，哪怕进了城也总惦记着村口那棵老槐树。",
            "安土重迁", "背井离乡", IdiomGroup.SCOPE, "语义相反",
            "「安土重迁」指留恋故土、不愿轻易搬迁（「重」= 看重/难于）；并非喜欢搬家。"
        ),
        IdiomQuestionItem(
            "id_scope_9",
            "走进敦煌特展大厅，两侧壁画复刻长卷与彩塑艺术品____，令人目不暇接。",
            "美轮美奂", "琳琅满目", IdiomGroup.SCOPE, "对象区分",
            "等一下——看清「两侧壁画与艺术品」还是「建筑物」！「琳琅满目」形容美好事物/展品很多；「美轮美奂」专形容高大华美的建筑物！"
        ).let {
            // Fix correctWord/distractorWord so sentence matches 琳琅满目 cleanly!
            it.copy(correctWord = "琳琅满目", distractorWord = "美轮美奂")
        },
        IdiomQuestionItem(
            "id_scope_10",
            "中华典籍____，从先秦诸子到明清笔记，蕴含着取之不尽的治国理政智慧。",
            "浩如烟海", "汗牛充栋", IdiomGroup.SCOPE, "范围对比",
            "「浩如烟海」可形容文献、典籍、资料数量极多且广博；「汗牛充栋」专指藏书极多（常搭配具体书籍）。"
        ),
        IdiomQuestionItem(
            "id_scope_11",
            "这次乡村产业调研能够圆满结题，多亏了当地合作社负责人的____。",
            "鼎力相助", "全力以赴", IdiomGroup.SCOPE, "敬辞谦辞",
            "「鼎力相助」是敬辞，用于感谢「别人」大力帮忙（不能说「我鼎力相助你」）。"
        ),
        IdiomQuestionItem(
            "id_scope_12",
            "基层调研必须沉下去蹲点解剖麻雀，切忌____式地拍几张照片就写报告。",
            "走马观花", "目无全牛", IdiomGroup.SCOPE, "望文生义",
            "「目无全牛」是褒义！指庖丁解牛技术纯熟到极致，不是看不全；敷衍看表面用「走马观花」。"
        ),
        IdiomQuestionItem(
            "id_scope_13",
            "公文写作与行测提分都不是____的事，需要日积月累的刻意训练。",
            "一蹴而就", "一挥而就", IdiomGroup.SCOPE, "对象区分",
            "「一蹴而就」指踏一步就成功（用于长期事业/困难任务）；「一挥而就」专指写文章、作画或书法很快完成。"
        ),
        IdiomQuestionItem(
            "id_scope_14",
            "实践反复证明，坚持实事求是的思想路线是经得起历史检验的____。",
            "不刊之论", "无稽之谈", IdiomGroup.SCOPE, "望文生义",
            "「不刊之论」是褒义！古代「刊」指删改，「不刊」即不可删改的正确言论，绝不是不能发表的坏话。"
        ),
        IdiomQuestionItem(
            "id_scope_15",
            "市场传闻并非完全____，相关监管部门随后也发布了正式的风险提示。",
            "空穴来风", "捕风捉影", IdiomGroup.SCOPE, "古今差异",
            "「空穴来风」在现代公考常考「有根据的传闻」：并非空穴来风 = 不是完全没有根据。"
        ),
        IdiomQuestionItem(
            "id_scope_16",
            "经过半年闭关刷题，他这次模拟考冲进前十，让昔日轻视他的人不得不____。",
            "刮目相看", "另眼相看", IdiomGroup.SCOPE, "时间对比",
            "「刮目相看」强调人取得显著进步后用新眼光看待（纵向对比）；「另眼相看」指区别于一般人看待。"
        )
    )
}
