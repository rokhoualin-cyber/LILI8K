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
    GameTile("family", "العائلة والأصدقاء", "مسابقات جماعية بالتناوب على نفس الجهاز", "♟"),
    GameTile("wordsearch", "ابحث عن الكلمة", "شبكة حروف للبحث عن كلمات مخفية", "⌕"),
    GameTile("picture", "خمن من الصورة", "ألغاز مصورة باستخدام رموز وأشكال", "▧"),
    GameTile("differences", "اكتشف الاختلاف", "لاحظ الاختلاف بين الصورتين", "◉"),
    GameTile("shapes", "الأشكال والألوان", "تعلم الأشكال والألوان للأطفال", "●")
)

private val millionQuestions = listOf(
    MillionQuestion("ما عاصمة الجزائر؟", listOf("وهران", "الجزائر", "قسنطينة", "عنابة"), 1, "الجزائر العاصمة هي عاصمة البلاد."),
    MillionQuestion("كم عدد أيام الأسبوع؟", listOf("خمسة", "ستة", "سبعة", "ثمانية"), 2, "الأسبوع يتكوّن من سبعة أيام."),
    MillionQuestion("ما الكوكب المعروف بالكوكب الأحمر؟", listOf("المريخ", "الزهرة", "زحل", "عطارد"), 0, "المريخ يُعرف بلونه الأحمر."),
    MillionQuestion("ما الحيوان الملقب بسفينة الصحراء؟", listOf("الحصان", "الجمل", "الفيل", "الغزال"), 1, "الجمل مشهور بقدرته على تحمّل ظروف الصحراء."),
    MillionQuestion("كم يساوي 9 × 7؟", listOf("56", "63", "72", "69"), 1, "تسعة في سبعة تساوي ثلاثة وستين."),
    MillionQuestion("ما أكبر محيط على الأرض؟", listOf("الأطلسي", "الهندي", "المتجمد", "الهادئ"), 3, "المحيط الهادئ هو الأكبر مساحة."),
    MillionQuestion("ما اللغة الرسمية في البرازيل؟", listOf("الإسبانية", "البرتغالية", "الفرنسية", "الإنجليزية"), 1, "اللغة البرتغالية هي اللغة الرسمية في البرازيل."),
    MillionQuestion("كم عدد أضلاع المثلث؟", listOf("ثلاثة", "أربعة", "خمسة", "ستة"), 0, "للمثلث ثلاثة أضلاع."),
    MillionQuestion("ما عاصمة اليابان؟", listOf("بكين", "طوكيو", "سيول", "بانكوك"), 1, "طوكيو هي عاصمة اليابان."),
    MillionQuestion("ما الغاز الذي تمتصه النباتات؟", listOf("الأكسجين", "النيتروجين", "ثاني أكسيد الكربون", "الهيدروجين"), 2, "تمتص النباتات ثاني أكسيد الكربون في عملية البناء الضوئي."),
    MillionQuestion("كم عدد قارات العالم؟", listOf("خمس", "ست", "سبع", "ثمان"), 2, "التقسيم الشائع للعالم يتضمن سبع قارات."),
    MillionQuestion("من رسم لوحة الموناليزا؟", listOf("بيكاسو", "ليوناردو دافنشي", "فان غوخ", "مونيه"), 1, "رسم ليوناردو دافنشي لوحة الموناليزا."),
    MillionQuestion("ما العنصر الكيميائي الذي رمزه O؟", listOf("الذهب", "الحديد", "الأكسجين", "الفضة"), 2, "الرمز O يشير إلى عنصر الأكسجين."),
    MillionQuestion("في أي قارة تقع الجزائر؟", listOf("آسيا", "أفريقيا", "أوروبا", "أمريكا الجنوبية"), 1, "تقع الجزائر في شمال أفريقيا."),
    MillionQuestion("كم دقيقة في ساعتين؟", listOf("60", "90", "120", "180"), 2, "الساعتان تساويان 120 دقيقة.")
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
                    "crossword" -> CrosswordGame()
                    "words" -> WordPuzzleGame(title = "ألعاب الكلمات", prompt = "رتّب الحروف لتكوّن كلمة: ب ـ ا ـ ت ـ ك", choices = listOf("كتاب", "باب", "بيت", "كلب"), correct = 0)
                    "riddles" -> WordPuzzleGame(title = "ألغاز الذكاء", prompt = "شيء له أسنان ولا يعض، ما هو؟", choices = listOf("المشط", "الكرسي", "القلم", "الساعة"), correct = 0)
                    "memory" -> MemoryGame()
                    "wordsearch" -> WordSearchGame()
                    "picture" -> WordPuzzleGame(title = "خمن من الصورة", prompt = "🐪 🏜️ ☀️ — ما الحيوان المقصود؟", choices = listOf("الجمل", "الدب", "الحوت", "النمر"), correct = 0)
                    "differences" -> DifferenceGame()
                    "shapes" -> WordPuzzleGame(title = "الأشكال والألوان", prompt = "أي شكل له أربعة أضلاع متساوية؟", choices = listOf("دائرة", "مربع", "مثلث", "بيضاوي"), correct = 1)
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
    var won by remember { mutableStateOf(false) }
    var lifelines by remember { mutableStateOf(setOf("50:50", "الجمهور", "صديق")) }
    var hiddenAnswers by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var lifelineMessage by remember { mutableStateOf("") }
    val question = millionQuestions[questionIndex]
    val prizeLadder = listOf("1,000", "2,000", "5,000", "10,000", "20,000", "40,000", "80,000", "160,000", "320,000", "640,000", "1,250,000", "2,500,000", "5,000,000", "7,500,000", "10,000,000")
    val guaranteedPrize = when {
        questionIndex >= 10 -> prizeLadder[9]
        questionIndex >= 5 -> prizeLadder[4]
        else -> "0"
    }
    var ttsReady by remember { mutableStateOf(false) }
    var hostIntroduced by remember { mutableStateOf(false) }
    var ttsArabicAvailable by remember { mutableStateOf(true) }
    val tts = remember(context) { TextToSpeech(context) { status -> ttsReady = status == TextToSpeech.SUCCESS } }
    DisposableEffect(tts) { onDispose { tts.stop(); tts.shutdown() } }

    LaunchedEffect(questionIndex, finished, ttsReady) {
        if (!finished && ttsReady) {
            val language = tts.setLanguage(Locale("ar"))
            ttsArabicAvailable = language != TextToSpeech.LANG_MISSING_DATA && language != TextToSpeech.LANG_NOT_SUPPORTED
            if (ttsArabicAvailable) {
                if (!hostIntroduced) {
                    tts.speak("مرحباً بكم في مسابقة من سيربح المليون. أنا مقدمكم الافتراضي، استعدوا للسؤال الأول. السؤال رقم ${questionIndex + 1}. ${question.question}",
                        TextToSpeech.QUEUE_FLUSH, null, "million-intro")
                    hostIntroduced = true
                } else {
                    tts.speak("السؤال رقم ${questionIndex + 1}. ${question.question}", TextToSpeech.QUEUE_FLUSH, null, "million-question")
                }
            }
        }
    }
    Column(Modifier.fillMaxSize().background(Color(0xFF07152D), RoundedCornerShape(18.dp)).padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("من سيربح المليون؟", color = GameGold, fontSize = 21.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
            GameActionButton("خروج", onExit)
        }
        Text(if (finished) "انتهت المسابقة" else "السؤال ${questionIndex + 1} من ${millionQuestions.size} · الجائزة: ${prizeLadder[questionIndex]}", color = GameWhite, fontSize = 13.sp)
        if (ttsReady && !ttsArabicAvailable) {
            Text("الصوت العربي غير متوفر على هذا الجهاز. ثبّت محرك نطق يدعم العربية لتفعيل صوت المقدم.",
                color = Color(0xFFFFD36A), fontSize = 11.sp, textAlign = TextAlign.Center)
        }
        if (!finished) {
            Row(Modifier.fillMaxWidth().background(Color(0xFF182F50), RoundedCornerShape(12.dp)).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("🎙️", fontSize = 28.sp)
                Column {
                    Text("المقدم الافتراضي", color = GameGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("أهلاً بكم! فكر جيداً واختر إجابتك.", color = GameWhite.copy(alpha = .8f), fontSize = 11.sp)
                }
            }
        }
        if (finished) {
            Text(if (won) "مبروك! ربحت الجائزة الكبرى" else "انتهت المسابقة",
                color = GameGold, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(if (won) "10,000,000" else "الجائزة المضمونة: $guaranteedPrize",
                color = GameWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            GameActionButton("العب من جديد", {
                questionIndex = 0; selected = -1; locked = false; finished = false; won = false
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
                        if (selected != question.correct) finished = true
                        else if (questionIndex == millionQuestions.lastIndex) { finished = true; won = true }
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
    val questions = remember(title, prompt, choices, correct) {
        val extras = when (title) {
            "الحساب والذكاء" -> listOf(
                Triple("كم يساوي 15 + 7؟", listOf("20", "21", "22", "23"), 2),
                Triple("كم يساوي 9 × 8؟", listOf("72", "81", "64", "78"), 0),
                Triple("نصف العدد 46 هو؟", listOf("21", "22", "23", "24"), 2),
                Triple("كم يساوي 100 ÷ 4؟", listOf("20", "25", "30", "40"), 1)
            )
            "ألعاب الأطفال" -> listOf(
                Triple("ما لون العشب غالبًا؟", listOf("أزرق", "أخضر", "أحمر", "أسود"), 1),
                Triple("كم عدد أرجل القطة؟", listOf("اثنتان", "ثلاث", "أربع", "خمس"), 2),
                Triple("أي شكل له ثلاثة أضلاع؟", listOf("دائرة", "مربع", "مثلث", "مستطيل"), 2),
                Triple("أي حرف تبدأ به كلمة أسد؟", listOf("أ", "ب", "ت", "م"), 0)
            )
            "ألغاز الذكاء" -> listOf(
                Triple("ما الشيء الذي كلما أخذت منه كبر؟", listOf("الحفرة", "البحر", "الكتاب", "الظل"), 0),
                Triple("له عين ولا يرى، ما هو؟", listOf("الإنسان", "الإبرة", "القط", "النسر"), 1),
                Triple("ما الشيء الذي يكتب ولا يقرأ؟", listOf("القلم", "الكتاب", "الطالب", "المعلم"), 0),
                Triple("ما الذي يمشي بلا قدمين؟", listOf("الوقت", "الحصان", "الطفل", "الطائر"), 0)
            )
            "ألعاب الكلمات" -> listOf(
                Triple("رتّب الحروف: س ـ ر ـ د ـ م", listOf("مدرس", "مرسد", "سمدر", "درس"), 0),
                Triple("ما ضد كلمة طويل؟", listOf("عريض", "قصير", "كبير", "بعيد"), 1),
                Triple("اختر الكلمة الصحيحة: ك ـ ت ـ ا ـ ب", listOf("كتاب", "كاتب", "كباب", "كبت"), 0),
                Triple("ما جمع كلمة كتاب؟", listOf("كاتب", "كتابة", "كتب", "مكتبة"), 2)
            )
            "الكلمات المتقاطعة" -> listOf(
                Triple("أفقي: عاصمة الجزائر؟", listOf("الجزائر", "وهران", "عنابة", "تلمسان"), 0),
                Triple("عمودي: كوكب نعيش عليه؟", listOf("المريخ", "الأرض", "زحل", "عطارد"), 1),
                Triple("أفقي: عكس الليل؟", listOf("المساء", "الصباح", "النهار", "الغروب"), 2),
                Triple("عمودي: حيوان يُلقّب بملك الغابة؟", listOf("النمر", "الفيل", "الأسد", "الذئب"), 2)
            )
            else -> listOf(
                Triple("ما عاصمة تونس؟", listOf("صفاقس", "تونس", "سوسة", "قابس"), 1),
                Triple("كم عدد حروف اللغة العربية؟", listOf("26", "27", "28", "29"), 2),
                Triple("ما أكبر قارة في العالم؟", listOf("أفريقيا", "أوروبا", "آسيا", "أستراليا"), 2),
                Triple("كم يساوي 6 × 6؟", listOf("30", "36", "42", "48"), 1)
            )
        }
        listOf(Triple(prompt, choices, correct)) + extras
    }
    var questionIndex by remember(title, prompt) { mutableIntStateOf(0) }
    var selected by remember(title, prompt) { mutableIntStateOf(-1) }
    var focusedIndex by remember(title, prompt) { mutableIntStateOf(-1) }
    var answered by remember(title, prompt) { mutableStateOf(false) }
    var score by remember(title, prompt) { mutableIntStateOf(0) }
    val question = questions[questionIndex]
    Column(Modifier.fillMaxSize().background(GamePanel, RoundedCornerShape(16.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, color = GameGold, fontSize = 22.sp, fontWeight = FontWeight.Black)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("السؤال ${questionIndex + 1} / ${questions.size}", color = GameWhite.copy(alpha = .75f), fontSize = 12.sp)
            Text("النقاط: $score", color = GameGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Text(question.first, color = GameWhite, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        question.second.forEachIndexed { index, value ->
            val active = selected == index || focusedIndex == index
            Row(Modifier.fillMaxWidth().background(if (active) Color(0xFF315F9D) else GameBg, RoundedCornerShape(10.dp))
                .border(if (active) 2.dp else 1.dp, if (active) GameGold else Color.White.copy(alpha = .1f), RoundedCornerShape(10.dp))
                .onFocusChanged { if (it.isFocused) { focusedIndex = index; if (!answered) selected = index } }
                .focusable().clickable(enabled = !answered) { selected = index; focusedIndex = index }
                .padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${index + 1}.  $value", color = GameWhite, fontSize = 16.sp)
            }
        }
        GameActionButton(if (answered) "السؤال التالي" else "تأكيد الإجابة") {
            if (answered) {
                if (questionIndex == questions.lastIndex) {
                    questionIndex = 0
                    score = 0
                } else questionIndex++
                selected = -1
                focusedIndex = -1
                answered = false
            } else if (selected >= 0) {
                if (selected == question.third) score++
                answered = true
            }
        }
        if (answered) Text(if (selected == question.third) "إجابة صحيحة، أحسنت!" else "الإجابة الصحيحة: ${question.second[question.third]}",
            color = if (selected == question.third) Color(0xFF75E3A8) else GameGold, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}


@Composable
private fun CrosswordGame() {
    var across by remember { mutableStateOf("") }
    var down by remember { mutableStateOf("") }
    var checked by remember { mutableStateOf(false) }
    val acrossOk = across.trim().replace("أ", "ا").replace("إ", "ا") == "قلم"
    val downOk = down.trim().replace("أ", "ا").replace("إ", "ا") == "موز"
    Column(Modifier.fillMaxSize().background(GamePanel, RoundedCornerShape(16.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("الكلمات المتقاطعة", color = GameGold, fontSize = 22.sp, fontWeight = FontWeight.Black)
        Text("املأ الكلمتين المتقاطعتين ثم تحقق من الحل.", color = GameWhite, fontSize = 13.sp)
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                CrosswordCell("ق"); CrosswordCell("ل"); CrosswordCell("م")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                CrosswordCell(""); CrosswordCell(""); CrosswordCell("و")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                CrosswordCell(""); CrosswordCell(""); CrosswordCell("ز")
            }
        }
        Text("١ أفقي: أداة نكتب بها.", color = GameGold, fontWeight = FontWeight.Bold)
        OutlinedTextField(value = across, onValueChange = { across = it; checked = false },
            modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("الكلمة الأفقية") })
        Text("٢ عمودي: فاكهة صفراء يحبها القرد.", color = GameGold, fontWeight = FontWeight.Bold)
        OutlinedTextField(value = down, onValueChange = { down = it; checked = false },
            modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("الكلمة العمودية") })
        GameActionButton(if (checked) "إعادة المحاولة" else "تحقق من الشبكة") {
            if (checked) { across = ""; down = ""; checked = false } else checked = true
        }
        if (checked) Text(
            if (acrossOk && downOk) "أحسنت! أكملت الكلمات المتقاطعة." else "راجع التعريفين وحاول مجددًا.",
            color = if (acrossOk && downOk) Color(0xFF75E3A8) else GameGold,
            fontSize = 15.sp, fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun CrosswordCell(letter: String) {
    Box(Modifier.size(48.dp).background(Color(0xFF244A79), RoundedCornerShape(5.dp))
        .border(1.dp, GameGold, RoundedCornerShape(5.dp)), contentAlignment = Alignment.Center) {
        Text(letter, color = GameWhite, fontSize = 21.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun WordSearchGame() {
    val rows = listOf("ش م س ق ر", "ب ح ر ن و", "ق ل م ك ت", "و ر د ة س", "ن ج م ب ا")
    val targets = listOf("شمس", "بحر", "قلم", "وردة", "نجم")
    var found by remember { mutableStateOf(setOf<String>()) }
    Column(Modifier.fillMaxSize().background(GamePanel, RoundedCornerShape(16.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("ابحث عن الكلمات", color = GameGold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("اختر الكلمات التي وجدتها في شبكة الحروف.", color = GameWhite, fontSize = 13.sp)
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                row.split(" ").forEach { letter ->
                    Box(Modifier.padding(3.dp).size(43.dp).background(GameBg, RoundedCornerShape(7.dp))
                        .border(1.dp, GameBlue, RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
                        Text(letter, color = GameWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        targets.forEach { word ->
            val active = word in found
            GameActionButton((if (active) "✓ " else "＋ ") + word) {
                found = if (active) found - word else found + word
            }
        }
        Text("وجدت ${found.size} من ${targets.size} كلمات", color = GameGold, fontWeight = FontWeight.Bold)
        if (found.size == targets.size) Text("رائع! اكتشفت كل الكلمات.", color = Color(0xFF75E3A8))
        GameActionButton("إعادة اللعب") { found = emptySet() }
    }
}

@Composable
private fun DifferenceGame() {
    val pairs = listOf(
        Triple("🐱 🐶 🐰 🐼", "🐱 🐶 🦊 🐼", "الحيوان المختلف هو الثعلب."),
        Triple("🍎 🍐 🍌 🍇", "🍎 🍐 🍋 🍇", "الفاكهة المختلفة هي الليمون."),
        Triple("🚗 🚕 🚌 🚲", "🚗 🚕 🚑 🚲", "المركبة المختلفة هي سيارة الإسعاف.")
    )
    var index by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(GamePanel, RoundedCornerShape(16.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("اكتشف الاختلاف", color = GameGold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("قارن السطرين وحدد الرمز الذي تغيّر.", color = GameWhite)
        Text(pairs[index].first, color = GameWhite, fontSize = 27.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text(pairs[index].second, color = GameGold, fontSize = 27.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        GameActionButton(if (revealed) "اللغز التالي" else "إظهار الحل") {
            if (revealed) { index = (index + 1) % pairs.size; revealed = false } else revealed = true
        }
        if (revealed) Text(pairs[index].third, color = Color(0xFF75E3A8), fontWeight = FontWeight.Bold)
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
    val questions = listOf(
        Triple("ما ناتج 5 × 6؟", listOf("25", "30", "35", "40"), 1),
        Triple("ما عاصمة الجزائر؟", listOf("وهران", "الجزائر", "عنابة", "سطيف"), 1),
        Triple("كم عدد ألوان قوس قزح؟", listOf("خمسة", "ستة", "سبعة", "ثمانية"), 2),
        Triple("ما أكبر كوكب؟", listOf("الأرض", "المريخ", "المشتري", "الزهرة"), 2),
        Triple("ما الحيوان الذي يلقب بسفينة الصحراء؟", listOf("الجمل", "الحصان", "الفيل", "الغزال"), 0)
    )
    var playerCount by remember { mutableIntStateOf(2) }
    var names by remember { mutableStateOf(listOf("اللاعب 1", "اللاعب 2", "اللاعب 3", "اللاعب 4")) }
    var scores by remember { mutableStateOf(listOf(0, 0, 0, 0)) }
    var turn by remember { mutableIntStateOf(0) }
    var questionIndex by remember { mutableIntStateOf(0) }
    var selected by remember { mutableIntStateOf(-1) }
    var answered by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(GamePanel, RoundedCornerShape(16.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("العائلة والأصدقاء", color = GameGold, fontSize = 22.sp, fontWeight = FontWeight.Black)
        if (finished) {
            Text("انتهت الجولة!", color = GameGold, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            val winner = scores.take(playerCount).indices.maxByOrNull { scores[it] } ?: 0
            Text("الفائز: ${names[winner]} · ${scores[winner]} نقطة", color = GameWhite, fontSize = 18.sp)
            GameActionButton("جولة جديدة") { scores = listOf(0,0,0,0); turn = 0; questionIndex = 0; selected = -1; answered = false; finished = false }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("عدد اللاعبين", color = GameWhite)
                listOf(2,3,4).forEach { count ->
                    GameActionButton(if (playerCount == count) "✓ $count" else "$count") {
                        playerCount = count; turn = 0; scores = listOf(0,0,0,0); questionIndex = 0; selected = -1; answered = false
                    }
                }
            }
            Text("الدور الآن: ${names[turn]}", color = GameGold, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (0 until playerCount).forEach { i ->
                    Text("${names[i]}: ${scores[i]}", color = if (i == turn) GameGold else GameWhite, fontSize = 11.sp)
                }
            }
            Text("السؤال ${questionIndex + 1} / ${questions.size}", color = GameWhite.copy(alpha = .7f))
            Text(questions[questionIndex].first, color = GameWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            questions[questionIndex].second.forEachIndexed { index, answer ->
                val active = selected == index
                Row(Modifier.fillMaxWidth().background(if (active) Color(0xFF315F9D) else GameBg, RoundedCornerShape(9.dp))
                    .border(if (active) 2.dp else 1.dp, if (active) GameGold else Color.White.copy(alpha = .1f), RoundedCornerShape(9.dp))
                    .onFocusChanged { if (it.isFocused && !answered) selected = index }.focusable()
                    .clickable(enabled = !answered) { selected = index }.padding(12.dp)) {
                    Text("${listOf("A","B","C","D")[index]} · $answer", color = GameWhite)
                }
            }
            GameActionButton(if (answered) "التالي" else "تأكيد الإجابة") {
                if (answered) {
                    questionIndex++
                    if (questionIndex >= questions.size) finished = true
                    else { turn = (turn + 1) % playerCount; selected = -1; answered = false }
                } else if (selected >= 0) {
                    if (selected == questions[questionIndex].third) scores = scores.toMutableList().also { it[turn] = it[turn] + 1 }
                    answered = true
                }
            }
            if (answered) Text(if (selected == questions[questionIndex].third) "إجابة صحيحة!" else "الإجابة الصحيحة: ${questions[questionIndex].second[questions[questionIndex].third]}",
                color = if (selected == questions[questionIndex].third) Color(0xFF75E3A8) else GameGold, fontWeight = FontWeight.Bold)
        }
    }
}
