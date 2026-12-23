package io.github.cyf112233.rdcafe.ui.component

import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebView
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.cyf112233.rdcafe.R
import cafe.rdcafe.core.model.ApprovalStatus
import cafe.rdcafe.core.model.RDLevel
import io.github.cyf112233.rdcafe.ui.LoadError
import io.github.cyf112233.rdcafe.ui.asString
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Music
import top.yukonga.miuix.kmp.icon.extended.Report
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import java.util.Locale

private val WEBVIEW_VERSION_TOKEN = Regex("""Version/\d+(\.\d+)*\s*""")

private const val FALLBACK_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

private fun browserUserAgent(platformUserAgent: String?): String {
    val stripped = platformUserAgent
        ?.replace("; wv", "")
        ?.replace(WEBVIEW_VERSION_TOKEN, "")
        ?.replace(Regex(" {2,}"), " ")
        ?.trim()
    return stripped?.takeIf { it.contains("Chrome/") } ?: FALLBACK_USER_AGENT
}

/**
 * Discord's login page collapses to a blank screen in Android WebView unless the
 * view has MATCH_PARENT layout params and the WebView-only user agent tokens
 * (`; wv`, `Version/4.0`) are stripped. Also seed the pending OAuth session
 * cookies so the callback's allauth state check can succeed.
 */
fun WebView.prepareLoginWebView(cookieHeader: String?) {
    layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
    )
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    settings.userAgentString = browserUserAgent(settings.userAgentString)
    val cookies = CookieManager.getInstance()
    cookies.setAcceptThirdPartyCookies(this, true)
    cookieHeader
        ?.split("; ")
        ?.filter { it.contains('=') }
        ?.forEach { cookies.setCookie("https://rhythm.cafe", "$it; Path=/") }
    cookies.flush()
}

@Composable
fun LazyItemScope.StateBox(content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = Modifier.fillParentMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}

@Composable
fun LoadingState() {
    InfiniteProgressIndicator(color = MiuixTheme.colorScheme.primary)
}

@Composable
fun InfiniteProgressIndicatorCompat(
    size: androidx.compose.ui.unit.Dp = 20.dp,
    color: Color = MiuixTheme.colorScheme.primary,
) {
    InfiniteProgressIndicator(
        color = color,
        size = size,
    )
}

@Composable
fun CenteredSection(content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
            content = content,
        )
    }
}

@Composable
fun ColumnScope.ErrorState(
    error: LoadError,
    onRetry: () -> Unit,
    title: String = stringResource(R.string.home_error_title),
) {
    Icon(
        imageVector = MiuixIcons.Report,
        contentDescription = null,
        modifier = Modifier.size(48.dp),
        tint = MiuixTheme.colorScheme.error,
    )
    Spacer(Modifier.height(12.dp))
    Text(
        text = title,
        style = MiuixTheme.textStyles.headline1,
        color = MiuixTheme.colorScheme.onBackground,
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = error.asString(),
        style = MiuixTheme.textStyles.footnote1,
        color = MiuixTheme.colorScheme.onBackgroundVariant,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(16.dp))
    Button(
        onClick = onRetry,
        colors = ButtonDefaults.buttonColors(
            color = MiuixTheme.colorScheme.primary,
            contentColor = MiuixTheme.colorScheme.onPrimary,
        ),
    ) {
        Text(stringResource(R.string.common_retry))
    }
}

@Composable
fun ColumnScope.EmptyState(
    icon: ImageVector,
    title: String,
    description: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(48.dp),
        tint = MiuixTheme.colorScheme.onBackgroundVariant,
    )
    Spacer(Modifier.height(12.dp))
    Text(
        text = title,
        style = MiuixTheme.textStyles.body1,
        color = MiuixTheme.colorScheme.onBackgroundVariant,
        textAlign = TextAlign.Center,
    )
    if (!description.isNullOrBlank()) {
        Spacer(Modifier.height(4.dp))
        Text(
            text = description,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onBackgroundVariant,
            textAlign = TextAlign.Center,
        )
    }
    if (actionText != null && onAction != null) {
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onAction,
            colors = ButtonDefaults.buttonColors(
                color = MiuixTheme.colorScheme.primary,
                contentColor = MiuixTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(actionText)
        }
    }
}

@Composable
fun NetworkImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    Box(
        modifier = modifier.background(MiuixTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = contentDescription,
                modifier = Modifier.matchParentSize(),
                contentScale = contentScale,
            )
        } else {
            Icon(
                imageVector = MiuixIcons.Music,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
fun LevelCard(
    level: RDLevel,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val cardColors = CardDefaults.defaultColors(
        color = if (highlighted) colors.tertiaryContainer else colors.surfaceContainer,
        contentColor = colors.onSurface,
    )
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
        colors = cardColors,
        onClick = onClick,
        pressFeedbackType = PressFeedbackType.Sink,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NetworkImage(
                url = level.thumbUrl.ifBlank { level.imageUrl },
                contentDescription = null,
                modifier = Modifier
                    .size(width = 96.dp, height = 60.dp)
                    .squircleClip(12.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = level.song,
                    style = MiuixTheme.textStyles.headline1,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                val secondary: Color = if (highlighted) {
                    colors.onSurfaceSecondary
                } else {
                    colors.onSurfaceVariantSummary
                }
                Text(
                    text = buildString {
                        append(level.artist)
                        if (level.authors.isNotEmpty()) {
                            append(" · ")
                            append(level.authors.joinToString(", "))
                        }
                    },
                    style = MiuixTheme.textStyles.body2,
                    color = secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = difficultyLabel(level.difficulty),
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurface,
                    )
                    Text(
                        text = bpmLabel(level),
                        style = MiuixTheme.textStyles.footnote1,
                        color = secondary,
                    )
                    playersLabel(level)?.let { players ->
                        Text(
                            text = players,
                            style = MiuixTheme.textStyles.footnote1,
                            color = secondary,
                        )
                    }
                }
                if (level.tags.isNotEmpty()) {
                    val tagText = buildList {
                        for (tag in level.tags.take(4)) add(tagLabel(tag))
                    }.joinToString(" · ")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tagText,
                        style = MiuixTheme.textStyles.footnote2,
                        color = secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun difficultyLabel(difficulty: Int): String = stringResource(
    when (difficulty) {
        0 -> R.string.difficulty_easy
        1 -> R.string.difficulty_medium
        2 -> R.string.difficulty_tough
        3 -> R.string.difficulty_very_tough
        else -> R.string.difficulty_tough
    },
)

@Composable
fun isChineseLanguage(): Boolean {
    val locales = LocalConfiguration.current.locales
    if (locales.isEmpty) return false
    return locales[0].language.startsWith("zh", ignoreCase = true)
}

@Composable
fun tagLabel(tag: String): String {
    if (!isChineseLanguage()) return tag
    return chineseTagLabels[tag.trim().lowercase(Locale.ROOT)] ?: tag
}

suspend fun LazyListState.animateScrollToTop() {
    // animateScrollToItem runs at Default priority and gets cancelled while a user fling
    // is still active; take the scroll lock first to stop any in-progress fling.
    scroll(MutatePriority.UserInput) { }
    animateScrollToItem(0)
}

private fun portLevelUrl(level: RDLevel): String =
    level.rdzipUrl.ifBlank { "https://rhythm.cafe/levels/${level.id}/download/" }

/** Lets RDAndroid download and install [level] through its notification flow. */
fun portImportUri(level: RDLevel): String = Uri.Builder()
    .scheme("rdandroid")
    .authority("silent")
    .appendQueryParameter("url", portLevelUrl(level))
    .appendQueryParameter("id", level.id)
    .build()
    .toString()

/** Opens [level] in the RDAndroid editor. */
fun portEditorUri(level: RDLevel): String = Uri.Builder()
    .scheme("rdandroid")
    .authority("open")
    .appendQueryParameter("url", portLevelUrl(level))
    .build()
    .toString()

private val chineseTagLabels = mapOf(
    "1p" to "单人",
    "2p" to "双人",
    "oneshots" to "二拍",
    "oneshot" to "二拍",
    "one shot" to "二拍",
    "freezeshots" to "冻结拍",
    "freezeshot" to "冻结拍",
    "burnshots" to "燃烧拍",
    "burnshot" to "燃烧拍",
    "skipshots" to "跳过拍",
    "skipshot" to "跳过拍",
    "holdshots" to "按住拍",
    "holdshot" to "按住拍",
    "holds" to "按住拍",
    "hold" to "按住拍",
    "classics" to "经典",
    "classic" to "经典",
    "syncopation" to "切分音",
    "synco" to "切分音",
    "fast" to "快",
    "slow" to "慢",
    "swing" to "摇摆",
    "subdivisions" to "细分拍",
    "irregular oneshots" to "不规则二拍",
    "irregular time" to "不规则拍号",
    "irregular time signature" to "不规则拍号",
    "temporal shift" to "时移",
    "polyrhythm" to "复合节奏",
    "8-beat" to "8 拍",
    "5-beat" to "5 拍",
    "freetimes" to "自由拍",
    "freetime" to "自由拍",
    "window dance" to "窗口舞",
    "windowdance" to "窗口舞",
    "custom character" to "自定义角色",
    "custom gimmick" to "自定义机制",
    "gimmick" to "机制",
    "meme" to "梗",
    "shitpost" to "整活",
    "joke" to "搞笑",
    "short" to "短曲",
    "long" to "长曲",
    "tutorial" to "教程",
    "lyrics" to "歌词",
    "vocals" to "人声",
    "narration" to "旁白",
    "narration support" to "旁白支持",
    "vfx" to "特效",
    "vanilla vfx" to "原版特效",
    "vanilla" to "原版",
    "grayscale" to "灰度",
    "reduced flashing mode support" to "支持减弱闪烁模式",
    "glitch" to "故障",
    "auto" to "自动",
    "quick" to "快速",
    "update" to "更新",
    "high quality" to "高质量",
    "easy" to "简单",
    "medium" to "中等",
    "tough" to "困难",
    "unbeatable" to "无敌",
    "notrd" to "非 RD",
    "birds" to "鸟",
    "doctor" to "医生",
    "owl" to "猫头鹰",
    "miner" to "矿工",
    "knee" to "膝盖",
    "palpitations" to "心悸",
    "insomniac" to "失眠",
    "winter" to "冬",
    "pink" to "粉",
    "blue" to "蓝",
    "yellow" to "黄",
    "zero" to "零",
    "row x" to "X 行",
    "x rows" to "X 行",
    "applesauce 2" to "苹果酱 2",
    "compo 23" to "作曲赛 23",
    "kasane teto" to "重音 Teto",
    "teto" to "重音 Teto",
    "hatsune miku" to "初音未来",
    "miku" to "初音未来",
    "kaai yuki" to "歌爱雪",
    "kagamine rin" to "镜音铃",
    "deltarune" to "三角符文",
    "undertale" to "传说之下",
    "touhou" to "东方 Project",
    "rhythm heaven" to "节奏天国",
    "fnf" to "周五夜放克",
    "friday night funkin" to "周五夜放克",
    "friday night funkin'" to "周五夜放克",
    "adofai" to "冰与火之舞",
    "pokemon" to "宝可梦",
    "kirby" to "星之卡比",
    "zelda" to "塞尔达传说",
    "yo-kai watch" to "妖怪手表",
    "nintendo" to "任天堂",
    "chopin" to "肖邦",
    "video game" to "电子游戏",
    "vgm" to "游戏音乐",
    "ost" to "原声带",
    "jpop" to "日系流行",
    "anime" to "动画",
    "japanese" to "日语",
    "english" to "英语",
    "electronic" to "电子",
    "electric" to "电子",
    "electro" to "电子",
    "edm" to "电子舞曲",
    "dubstep" to "回响贝斯",
    "rock" to "摇滚",
    "pop" to "流行",
    "jazz" to "爵士",
    "metal" to "金属",
    "piano" to "钢琴",
    "guitar" to "吉他",
    "chiptune" to "芯片音乐",
    "chill" to "休闲",
    "calm" to "平静",
    "upbeat" to "欢快",
    "dance" to "舞曲",
    "remix" to "混音",
    "mashup" to "混搭",
    "parody" to "恶搞",
    "rhythm" to "节奏",
    "lofi" to "低保真",
    "lo-fi" to "低保真",
    "gaming" to "游戏",
    "night shift" to "夜班",
    "april fools" to "愚人节",
    "weird" to "怪诞",
    "whimsy" to "奇想",
    "alternative" to "另类",
    "indie" to "独立",
    "blast beats" to "爆裂鼓点",
    "held beats" to "长按拍",
    "quintuplets" to "五连音",
    "quiz" to "问答",
    "samurai" to "武士",
    "rap" to "说唱",
    "window" to "窗口",
    "applesauce jam" to "苹果酱创作活动",
    "applesauce jam 2" to "苹果酱创作活动 2",
    "applesauce jam: pumpkin spiced" to "苹果酱创作活动：南瓜香料",
    "smol jam" to "迷你创作活动",
    "vanilla jam" to "原版创作活动",
    "odd jam" to "奇数创作活动",
    "internet jam" to "网络创作活动",
    "workshop jam" to "工坊创作活动",
    "font jam" to "字体创作活动",
    "crafty jam" to "手作创作活动",
    "8beat" to "8 拍",
    "8 beat" to "8 拍",
    "5beat" to "5 拍",
    "5 beat" to "5 拍",
    "6beat" to "6 拍",
    "6 beat" to "6 拍",
    "7beat" to "7 拍",
    "7 beat" to "7 拍",
    "4beat" to "4 拍",
    "4 beat" to "4 拍",
    "3beat" to "3 拍",
    "3 beat" to "3 拍",
    "2beat" to "2 拍",
    "2 beat" to "2 拍",
    "9beat" to "9 拍",
    "9 beat" to "9 拍",
    "competition 23" to "作曲赛 23",
    "subdivision" to "细分拍",
    "offbeat subdivision" to "切分细分拍",
    "offbeat" to "切分",
    "freezeticks" to "冻结拍",
    "freezebeats" to "冻结拍",
    "burnbeats" to "燃烧拍",
    "burnbeat" to "燃烧拍",
    "holdbeats" to "按住拍",
    "holdbeat" to "按住拍",
    "skipbeats" to "跳过拍",
    "skipbeat" to "跳过拍",
    "clockticks" to "钟表拍",
    "parrot swing" to "鹦鹉摇摆",
    "vocaloid" to "虚拟歌手",
    "funk" to "放克",
    "christmas" to "圣诞节",
    "festival" to "节日",
    "movie" to "电影",
    "apple" to "苹果",
    "applesauce" to "苹果酱",
    "janitor" to "清洁工",
    "awesome" to "太棒了",
    "revolution" to "革命",
    "bloom" to "绽放",
    "beat" to "节拍",
    "beans" to "豆子",
    "orange" to "橙色",
    "green" to "绿色",
    "baby" to "宝贝",
    "volume warning" to "音量警告",
    "steven universe" to "宇宙小子",
    "mlp" to "小马宝莉",
    "furry" to "兽人",
    "rhythm nurse" to "节奏护士",
    "jam" to "创作活动",
    "game jam" to "创作活动",
    "competition" to "比赛",
    "contest" to "比赛",
    "collab" to "合作",
    "collaboration" to "合作",
    "instrumental" to "纯音乐",
    "vocal" to "人声",
    "cover" to "翻唱",
    "medley" to "串烧",
    "original" to "原创",
    "song" to "歌曲",
    "hard" to "困难",
    "normal" to "普通",
    "beginner" to "新手",
    "expert" to "专家",
    "master" to "大师",
    "insane" to "疯狂",
    "very hard" to "非常困难",
    "very easy" to "非常简单",
    "chaos" to "混沌",
    "funny" to "有趣",
    "comedy" to "喜剧",
    "story" to "剧情",
    "horror" to "恐怖",
    "scary" to "恐怖",
    "halloween" to "万圣节",
    "summer" to "夏天",
    "spring" to "春天",
    "autumn" to "秋天",
    "fall" to "秋天",
    "night" to "夜晚",
    "day" to "白天",
    "sunset" to "日落",
    "rain" to "雨",
    "snow" to "雪",
    "fire" to "火",
    "water" to "水",
    "space" to "太空",
    "ocean" to "海洋",
    "sky" to "天空",
    "star" to "星星",
    "moon" to "月亮",
    "sun" to "太阳",
    "love" to "爱",
    "heart" to "心",
    "happy" to "快乐",
    "sad" to "悲伤",
    "angry" to "愤怒",
    "fun" to "有趣",
    "cute" to "可爱",
    "kawaii" to "可爱",
    "epic" to "史诗",
    "relax" to "放松",
    "relaxing" to "放松",
    "energetic" to "活力",
    "intense" to "激烈",
    "speed" to "速度",
    "practice" to "练习",
    "multiplayer" to "多人",
    "single player" to "单人",
    "1 player" to "单人",
    "one player" to "单人",
    "two player" to "双人",
    "2 player" to "双人",
    "co-op" to "合作",
    "vs" to "对战",
    "battle" to "战斗",
    "boss" to "首领",
    "final" to "最终",
    "bonus" to "奖励",
    "secret" to "隐藏",
    "hidden" to "隐藏",
    "unlock" to "解锁",
    "dlc" to "追加内容",
    "demo" to "试玩",
    "beta" to "测试版",
    "old" to "旧",
    "new" to "新",
    "retro" to "复古",
    "arcade" to "街机",
    "console" to "主机",
    "pc" to "电脑",
    "mobile" to "手机",
    "vr" to "虚拟现实",
    "pixel" to "像素",
    "pixel art" to "像素画",
    "hand drawn" to "手绘",
    "animated" to "动画",
    "animation" to "动画",
    "video" to "视频",
    "audio" to "音频",
    "sound" to "声音",
    "music" to "音乐",
    "melody" to "旋律",
    "chord" to "和弦",
    "drum" to "鼓",
    "drums" to "鼓",
    "bass" to "贝斯",
    "synth" to "合成器",
    "synthesizer" to "合成器",
    "orchestra" to "管弦乐",
    "classical" to "古典",
    "trance" to "迷幻舞曲",
    "house" to "浩室",
    "techno" to "科技舞曲",
    "hardcore" to "硬核",
    "breakcore" to "碎拍核",
    "drum and bass" to "鼓打贝斯",
    "dnb" to "鼓打贝斯",
    "future bass" to "未来贝斯",
    "trap" to "陷阱音乐",
    "hip hop" to "嘻哈",
    "hiphop" to "嘻哈",
    "r&b" to "节奏布鲁斯",
    "soul" to "灵魂乐",
    "blues" to "蓝调",
    "country" to "乡村",
    "folk" to "民谣",
    "ballad" to "抒情",
    "ambient" to "氛围",
    "experimental" to "实验",
    "noise" to "噪音",
    "nightcore" to "夜核",
    "speedcore" to "速核",
    "vtuber" to "虚拟主播",
    "idol" to "偶像",
    "kpop" to "韩流",
    "cpop" to "华语流行",
    "punk" to "朋克",
    "emo" to "情绪摇滚",
    "disco" to "迪斯科",
    "samba" to "桑巴",
    "bossa nova" to "波萨诺瓦",
    "latin" to "拉丁",
    "reggae" to "雷鬼",
    "ska" to "斯卡",
    "bluegrass" to "蓝草",
    "gospel" to "福音",
    "opera" to "歌剧",
    "musical" to "音乐剧",
    "marching band" to "行进乐队",
    "8-bit" to "8 位",
    "16-bit" to "16 位",
    "chinese" to "中文",
    "korean" to "韩语",
    "spanish" to "西班牙语",
    "french" to "法语",
    "german" to "德语",
    "super mario" to "超级马里奥",
    "mario" to "马里奥",
    "grand theft auto" to "侠盗猎车手",
    "gta" to "侠盗猎车手",
    "world of warcraft" to "魔兽世界",
    "wow" to "魔兽世界",
    "mass effect" to "质量效应",
    "scribblenauts" to "涂鸦冒险家",
    "portal" to "传送门",
    "final fantasy" to "最终幻想",
    "battlefield" to "战地",
    "halo" to "光环",
    "left 4 dead" to "求生之路",
    "candy crush" to "糖果传奇",
    "spiderman" to "蜘蛛侠",
    "cut the rope" to "割绳子",
    "borderlands" to "无主之地",
    "minecraft" to "我的世界",
    "roblox" to "罗布乐思",
    "among us" to "太空狼人杀",
    "geometry dash" to "几何冲刺",
    "beat saber" to "节奏光剑",
    "celeste" to "蔚蓝",
    "hollow knight" to "空洞骑士",
    "cuphead" to "茶杯头",
    "sonic" to "索尼克",
    "splatoon" to "斯普拉遁",
    "rhythm doctor" to "节奏医生",
    "limbus company" to "边狱公司",
    "hyperpop" to "超流行",
    "swung holds" to "摇摆按住拍",
    "swung" to "摇摆",
    "vhs" to "录像带",
)

@Composable
fun bpmLabel(level: RDLevel): String =
    if (level.minBpm != level.maxBpm && level.minBpm > 0) {
        stringResource(R.string.level_meta_bpm_range, level.minBpm, level.maxBpm)
    } else {
        stringResource(R.string.level_meta_bpm, level.maxBpm)
    }

@Composable
fun playersLabel(level: RDLevel): String? = when {
    level.singlePlayer && level.twoPlayer -> stringResource(R.string.level_players_both)
    level.singlePlayer -> stringResource(R.string.level_players_single)
    level.twoPlayer -> stringResource(R.string.level_players_two)
    else -> null
}

@Composable
fun approvalLabel(status: ApprovalStatus): String = stringResource(
    when (status) {
        ApprovalStatus.APPROVED -> R.string.approval_approved
        ApprovalStatus.PENDING -> R.string.approval_pending
        ApprovalStatus.REJECTED -> R.string.approval_rejected
    },
)
