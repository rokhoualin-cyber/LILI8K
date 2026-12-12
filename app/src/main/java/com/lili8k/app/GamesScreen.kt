package com.lili8k.app

import android.speech.tts.TextToSpeech
import kotlinx.coroutines.delay
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

private val GameBg = Color(0xFF081326)
private val GamePanel = Color(0xFF142744)
private val GameGold = Color(0xFFFFD36A)
private val GameBlue = Color(0xFF4C91FF)
private val GameWhite = Color(0xFFF5F7FC)

private data class GameTile(val id: String, val title: String, val subtitle: String, val symbol: String)
private data class MillionQuestion(val question: String, val answers: List<String>, val correct: Int, val note: String)

private val gameTiles = listOf(
    GameTile("million", "من سيربح المليون؟", "مسابقة تلفزيونية بالصوت والصورة وأربعة اختيارات", "★"),
    GameTile("crossword", "الكلمات المتقاطعة", "ألغاز أفقية وعمودية ومراحل متعددة", "▦"),
    GameTile("words", "ألعاب الكلمات", "ابحث عن الكلمة، ركّب الحروف وخمّن من الصورة", "ك"),
    GameTile("riddles", "ألغاز الذكاء", "فوازير وألغاز منطق وتفكير", "؟"),
    GameTile("memory", "لعبة الذاكرة", "اختبر التركيز وتذكّر الأزواج", "◈"),
    GameTile("math", "الحساب والذكاء", "عمليات وتحديات بمستويات", "＋"),
    GameTile("kids", "ألعاب الأطفال", "الحروف والأرقام والألوان والحيوانات", "☺"),
    GameTile("family", "العائلة والأصدقاء", "مسابقات وتحديات لأكثر من لاعب", "♟")
)

private val millionQuestions = listOf(
    MillionQuestion("ما عاصمة الجزائر؟", listOf("وهران", "الجزائر", "قسنطينة", "عنابة"), 1, "الجزائر العاصمة هي عاصمة البلاد."),
    MillionQuestion("كم عدد أيام الأسبوع؟", listOf("خمسة", "ستة", "سبعة", "ثمانية"), 2, "الأسبوع يتكوّن من سبعة أيام."),
    MillionQuestion("ما الكوكب المعروف بالكوكب الأحمر؟", listOf("المريخ", "الزهرة", "زحل", "عطارد"), 0, "المريخ يُعرف بلونه الأحمر."),
    MillionQuestion("ما الحيوان الملقب بسفينة الصحراء؟", listOf("الحصان", "الجمل", "الفيل", "الغزال"), 1, "الجمل مشهور بقدرته على تحمّل ظروف الصحراء."),
    MillionQuestion("كم يساوي 9 × 7؟", listOf("56", "63", "72", "69"), 1, "تسعة في سبعة تساوي ثلاثة وستين."),
    MillionQuestion("ما أكبر محيط على الأرض؟", listOf("الأطلسي", "الهندي", "المتجمد", "الهادئ"), 3, "المحيط الهادئ هو الأكبر مساحة."),
    MillionQuestion("ما اللغة الرسمية في البرازيل؟", listOf("الإسبانية", "البرتغالية", "الفرنسية", "الإنجليزية"), 1, "اللغة البرتغالية هي اللغة الرسمية في البرازيل."),
    MillionQuestion("كم عدد أضلاع المثلث؟", listOf("ثلاثة", "أربعة", "خمسة", "ستة"), 0, "للمثلث ثلاثة أضلاع.")
)

@Composable
fun GamesScreen(onBack: () -> Unit) {
    var activeGame by remember { mutableStateOf<String?>(null) }
    BackHandler { if (activeGame != null) activeGame = null else onBack() }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(GameBg, Color(0xFF101F3A)))).padding(22.dp)) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("قسم الألعاب", color = GameGold, fontSize = 27.sp, fontWeight = FontWeight.Black)
                    Text("اختر لعبتك وابدأ مباشرة", color = GameWhite.copy(alpha = .72f), fontSize = 13.sp)
                }
                GameActionButton("رجوع", onBack)
            }
            if (activeGame == null) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
                    items(gameTiles, key = { it.id }) { tile ->
                        GameTileCard(tile = tile, onClick = { activeGame = tile.id })
                    }
                }
            } else {
                when (activeGame) {
                    "million" -> MillionGame(onExit = { activeGame = null })
                    "crossword" -> WordPuzzleGame(title = "الكلمات المتقاطعة", prompt = "أكمل الكلمة: عاصمة الجزائر هي الـــ...", choices = listOf("جزائر", "وهران", "تونس", "مراكش"), correct = 0)
                    "words" -> WordPuzzleGame(title = "ألعاب الكلمات", prompt = "رتّب الحروف لتكوّن كلمة: ب ـ ا ـ ت ـ ك", choices = listOf("كتاب", "باب", "بيت", "كلب"), correct = 0)
                    "riddles" -> WordPuzzleGame(title = "ألغاز الذكاء", prompt = "شيء له أسنان ولا يعض، ما هو؟", choices = listOf("المشط", "الكرسي", "القلم", "الساعة"), correct = 0)
                    "memory" -> MemoryGame()
                    "math" -> WordPuzzleGame(title = "الحساب والذكاء", prompt = "كم يساوي 12 + 8 × 2؟", choices = listOf("40", "28", "32", "24"), correct = 1)
                    "kids" -> WordPuzzleGame(title = "ألعاب الأطفال", prompt = "أيّ هذه الحيوانات يقول مواء؟", choices = listOf("الكلب", "القطة", "الحصان", "البقرة"), correct = 1)
                    else -> FamilyGame()
                }
            }
        }
    }
}

@Composable
private fun GameTileCard(tile: GameTile, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 82.dp).onFocusChanged { focused = it.isFocused }
            .focusable().clickable(onClick = onClick)
            .background(if (focused) Color(0xFF244A79) else GamePanel, RoundedCornerShape(15.dp))
            .border(if (focused) 2.dp else 1.dp, if (focused) GameGold else Color.White.copy(alpha = .12f), RoundedCornerShape(15.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        Box(Modifier.size(48.dp).background(Color(0xFF203C62), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Text(tile.symbol, color = GameGold, fontSize = 25.sp, fontWeight = FontWeight.Black)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(tile.title, color = GameWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(tile.subtitle, color = GameWhite.copy(alpha = .68f), fontSize = 11.sp)
        }
        Text("ابدأ  ‹", color = GameGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
private fun GameActionButton(label: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(Modifier.onFocusChanged { focused = it.isFocused }.focusable().clickable(onClick = onClick)
        .background(Color(0xFF203C62), RoundedCornerShape(10.dp))
        .border(if (focused) 2.dp else 1.dp, if (focused) GameGold else GameBlue, RoundedCornerShape(10.dp))
        .padding(horizontal = 15.dp, vertical = 10.dp)) {
        Text(label, color = GameWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MillionGame(onExit: () -> Unit) {
    val context = LocalContext.current
    var questionIndex by remember { mutableIntStateOf(0) }
    var selected by remember { mutableIntStateOf(-1) }
    var locked by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var lifelines by remember { mutableStateOf(setOf("50:50", "الجمهور", "صديق")) }
    var hiddenAnswers by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var lifelineMessage by remember { mutableStateOf("") }
    val question = millionQuestions[questionIndex]
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember(context) { TextToSpeech(context) { status -> ttsReady = status == TextToSpeech.SUCCESS } }
    DisposableEffect(tts) { onDispose { tts.stop(); tts.shutdown() } }

    LaunchedEffect(questionIndex, finished, ttsReady) {
        if (!finished && ttsReady) {
            val language = tts.setLanguage(Locale("ar"))
            if (language != TextToSpeech.LANG_MISSING_DATA && language != TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.speak("السؤال رقم ${questionIndex + 1}. ${question.question}", TextToSpeech.QUEUE_FLUSH, null, "million-question")
            }
        }
    }
    Column(Modifier.fillMaxSize().background(Color(0xFF07152D), RoundedCornerShape(18.dp)).padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("من سيربح المليون؟", color = GameGold, fontSize = 21.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
            GameActionButton("خروج", onExit)
        }
        Text(if (finished) "انتهت المسابقة" else "السؤال ${questionIndex + 1} من ${millionQuestions.size}", color = GameWhite, fontSize = 13.sp)
        if (finished) {
            Text("أحسنت! أكملت المسابقة", color = GameGold, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            GameActionButton("العب من جديد", {
                questionIndex = 0; selected = -1; locked = false; finished = false
                lifelines = setOf("50:50", "الجمهور", "صديق")
                hiddenAnswers = emptySet(); lifelineMessage = ""
            })
        } else {
            Box(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xFF183B70), Color(0xFF245A9C))), RoundedCornerShape(16.dp)).padding(18.dp),
                contentAlignment = Alignment.Center) {
                Text(question.question, color = GameWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
            Text("اختر إجابتك بالأسهم ثم اضغط OK للتأكيد", color = GameWhite.copy(alpha = .75f), fontSize = 11.sp)
            question.answers.forEachIndexed { index, answer ->
                if (index !in hiddenAnswers) {
                    val active = selected == index
                    Row(Modifier.fillMaxWidth().heightIn(min = 43.dp)
                        .onFocusChanged { if (it.isFocused && !locked) selected = index }
                        .background(if (active) Color(0xFF315F9D) else GamePanel, RoundedCornerShape(10.dp))
                        .border(if (active) 2.dp else 1.dp, if (active) GameGold else Color.White.copy(alpha = .12f), RoundedCornerShape(10.dp))
                        .focusable().clickable(enabled = !locked) { selected = index }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(listOf("A", "B", "C", "D")[index], color = GameGold, fontWeight = FontWeight.Black)
                        Spacer(Modifier.width(12.dp))
                        Text(answer, color = GameWhite, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        if (active) Text("✓", color = GameGold, fontSize = 18.sp)
                    }
                }
            }
            if (lifelineMessage.isNotBlank()) Text(lifelineMessage, color = GameGold, fontSize = 12.sp, textAlign = TextAlign.Center)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                if ("50:50" in lifelines) GameActionButton("50:50") {
                    val wrong = question.answers.indices.filter { it != question.correct && it !in hiddenAnswers }.shuffled().take(2)
                    hiddenAnswers = hiddenAnswers + wrong
                    lifelines = lifelines - "50:50"
                    lifelineMessage = "تم حذف إجابتين غير صحيحتين."
                }
                if ("الجمهور" in lifelines) GameActionButton("الجمهور") {
                    val distribution = question.answers.indices.map { index ->
                        if (index == question.correct) (55..82).random() else (2..22).random()
                    }
                    val total = distribution.sum().coerceAtLeast(1)
                    val percentages = distribution.map { it * 100 / total }
                    lifelineMessage = "تصويت الجمهور: " + percentages.mapIndexed { i, p -> "${listOf("A","B","C","D")[i]} $p٪" }.joinToString(" • ")
                    lifelines = lifelines - "الجمهور"
                }
                if ("صديق" in lifelines) GameActionButton("صديق") {
                    val suggestion = if ((1..100).random() <= 78) question.correct else question.answers.indices.filter { it != question.correct }.random()
                    lifelineMessage = "صديقك يقول: أعتقد أن الإجابة هي ${listOf("A","B","C","D")[suggestion]}."
                    lifelines = lifelines - "صديق"
                }
                Spacer(Modifier.weight(1f))
                GameActionButton(if (locked) "التالي" else "تأكيد OK") {
                    if (!locked && selected >= 0 && selected !in hiddenAnswers) {
                        locked = true
                        val correct = selected == question.correct
                        if (ttsReady) tts.speak(if (correct) "إجابة صحيحة! أحسنت. ${question.note}" else "للأسف، الإجابة الصحيحة هي ${question.answers[question.correct]}. ${question.note}",
                            TextToSpeech.QUEUE_FLUSH, null, "million-result")
                    } else if (locked) {
                        if (selected != question.correct || questionIndex == millionQuestions.lastIndex) finished = true
                        else {
                            questionIndex++; selected = -1; locked = false
                            hiddenAnswers = emptySet(); lifelineMessage = ""
                        }
                    }
                }
            }
            if (locked) Text(if (selected == question.correct) "إجابة صحيحة!" else "إجابة غير صحيحة", color = if (selected == question.correct) Color(0xFF75E3A8) else Color(0xFFFF9B9B), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun WordPuzzleGame(title: String, prompt: String, choices: List<String>, correct: Int) {
    var selected by remember(title, prompt) { mutableIntStateOf(-1) }
    var answered by remember(title, prompt) { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(GamePanel, RoundedCornerShape(16.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(title, color = GameGold, fontSize = 22.sp, fontWeight = FontWeight.Black)
        Text(prompt, color = GameWhite, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        choices.forEachIndexed { index, value ->
            val active = selected == index
            Row(Modifier.fillMaxWidth().background(if (active) Color(0xFF315F9D) else GameBg, RoundedCornerShape(10.dp))
                .border(if (active) 2.dp else 1.dp, if (active) GameGold else Color.White.copy(alpha = .1f), RoundedCornerShape(10.dp))
                .clickable(enabled = !answered) { selected = index }.padding(13.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("${index + 1}.  $value", color = GameWhite, fontSize = 16.sp)
            }
        }
        GameActionButton(if (answered) "سؤال جديد" else "تأكيد الإجابة") {
            if (answered) { selected = -1; answered = false } else if (selected >= 0) answered = true
        }
        if (answered) Text(if (selected == correct) "إجابة صحيحة، أحسنت!" else "حاول مرة أخرى في السؤال القادم", color = GameGold, fontSize = 17.sp)
    }
}

@Composable
private fun MemoryGame() {
    val symbols = remember { listOf("قمر", "شمس", "نجم", "بحر", "قمر", "شمس", "نجم", "بحر").shuffled() }
    var opened by remember { mutableStateOf(setOf<Int>()) }
    var matched by remember { mutableStateOf(setOf<Int>()) }
    LaunchedEffect(opened) { if (opened.size == 2 && symbols[opened.first()] != symbols[opened.last()]) { delay(900); opened = emptySet() } }
    Column(Modifier.fillMaxSize().background(GamePanel, RoundedCornerShape(16.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("لعبة الذاكرة", color = GameGold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("افتح بطاقتين وحاول إيجاد الزوج المتشابه.", color = GameWhite)
        for (row in 0..1) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (col in 0..3) {
                val i = row * 4 + col
                Box(Modifier.weight(1f).height(85.dp).background(if (i in opened || i in matched) Color(0xFF315F9D) else GameBg, RoundedCornerShape(12.dp))
                    .focusable().clickable { if (matched.size < 8 && opened.size < 2 && i !in matched && i !in opened) {
                        val next = opened + i
                        opened = next
                        if (next.size == 2) { if (symbols[next.first()] == symbols[next.last()]) matched = matched + next; opened = if (symbols[next.first()] == symbols[next.last()]) emptySet() else next }
                    } },
                    contentAlignment = Alignment.Center) {
                    Text(if (i in opened || i in matched) symbols[i] else "؟", color = GameWhite, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        GameActionButton("إعادة اللعب") { opened = emptySet(); matched = emptySet() }
        if (matched.size == 8) Text("ممتاز! وجدت كل الأزواج.", color = GameGold)
    }
}

@Composable
private fun FamilyGame() {
    WordPuzzleGame("العائلة والأصدقاء", "من يستطيع الإجابة أولاً؟ ما ناتج 5 × 6؟", listOf("25", "30", "35", "40"), 1)
}
