package com.kanedasec.flashcards

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kanedasec.flashcards.domain.ReviewMode
import com.kanedasec.flashcards.domain.ReviewRating
import com.kanedasec.flashcards.ui.SecurityFlashcardsTheme

private val NeonCyan = Color(0xFF00F6FF)
private val NeonPink = Color(0xFFFF2AA1)
private val NeonYellow = Color(0xFFFFE54D)
private val NeonBlue = Color(0xFF35A8FF)
private val CyberBgTop = Color(0xFF0A0720)
private val CyberBgMid = Color(0xFF120A2E)
private val CyberBgBottom = Color(0xFF060510)
private val PanelDark = Color(0xD9151233)
private val PanelDarkAlt = Color(0xCC1F1645)

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SecurityFlashcardsTheme {
                App(vm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun App(vm: MainViewModel) {
    var tab by remember { mutableStateOf("Browse") }
    val filter by vm.filter.collectAsStateWithLifecycle()
    val topics by vm.topics.collectAsStateWithLifecycle()
    val roles by vm.roles.collectAsStateWithLifecycle()
    val reviewTopic by vm.reviewTopic.collectAsStateWithLifecycle()
    val reviewRole by vm.reviewRole.collectAsStateWithLifecycle()
    val reviewMode by vm.reviewMode.collectAsStateWithLifecycle()
    val reviewStarted by vm.reviewStarted.collectAsStateWithLifecycle()
    val topicScores by vm.topicScores.collectAsStateWithLifecycle()
    val roleScores by vm.roleScores.collectAsStateWithLifecycle()
    val review by vm.reviewUi.collectAsStateWithLifecycle()
    val total by vm.totalCards.collectAsStateWithLifecycle()
    val cards by vm.cards.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CyberBgTop, CyberBgMid, CyberBgBottom)))
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 14.dp, top = 20.dp)
                .width(120.dp)
                .height(3.dp)
                .background(NeonCyan)
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 14.dp, top = 28.dp)
                .width(68.dp)
                .height(3.dp)
                .background(NeonPink)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 24.dp)
                .width(96.dp)
                .height(3.dp)
                .background(NeonYellow)
        )

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("SECURITY // INTERVIEW", color = NeonCyan, fontWeight = FontWeight.Black) },
                    actions = {
                        TextButton(onClick = { tab = "Browse" }) { Text("Browse", color = if (tab == "Browse") NeonPink else NeonCyan) }
                        TextButton(onClick = { tab = "Review" }) { Text("Review", color = if (tab == "Review") NeonPink else NeonCyan) }
                        TextButton(onClick = { tab = "Score" }) { Text("Score", color = if (tab == "Score") NeonPink else NeonCyan) }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .padding(12.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CyberPanel {
                    Text(
                        "Cards: $total  |  Queue: ${review.dueCount}",
                        color = NeonYellow,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (tab == "Browse") {
                    BrowseSection(
                        query = filter.query,
                        topics = topics,
                        roles = roles,
                        selectedTopic = filter.topic,
                        selectedRole = filter.role,
                        onQueryChange = vm::updateQuery,
                        onTopicChange = vm::updateTopic,
                        onRoleChange = vm::updateRole,
                        onAddQuestion = vm::addQuestion,
                        onEditQuestion = vm::editQuestion,
                        cards = cards,
                    )
                } else if (tab == "Review") {
                    ReviewSection(
                        state = review,
                        topics = topics,
                        roles = roles,
                        selectedTopic = reviewTopic,
                        selectedRole = reviewRole,
                        reviewMode = reviewMode,
                        reviewStarted = reviewStarted,
                        onTopicChange = vm::updateReviewTopic,
                        onRoleChange = vm::updateReviewRole,
                        onModeChange = vm::updateReviewMode,
                        onStartReview = vm::startReview,
                        onRepeatReview = vm::repeatReview,
                        onReveal = vm::toggleAnswer,
                        onReload = vm::loadNextDueCard,
                        onRate = vm::rateCurrent,
                    )
                } else {
                    ScoreSection(
                        topicScores = topicScores,
                        roleScores = roleScores,
                        onClearScores = vm::clearScores,
                    )
                }
            }
        }
    }
}

@Composable
private fun CyberPanel(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PanelDark),
        border = androidx.compose.foundation.BorderStroke(1.dp, NeonBlue.copy(alpha = 0.6f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(PanelDarkAlt, PanelDark)))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
private fun NeonButton(text: String, active: Boolean = false, onClick: () -> Unit) {
    val bg = if (active) NeonPink else Color(0xFF22204A)
    val fg = if (active) Color.Black else NeonCyan
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = bg, contentColor = fg)
    ) { Text(text, fontWeight = FontWeight.Bold) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrowseSection(
    query: String,
    topics: List<String>,
    roles: List<String>,
    selectedTopic: String,
    selectedRole: String,
    onQueryChange: (String) -> Unit,
    onTopicChange: (String) -> Unit,
    onRoleChange: (String) -> Unit,
    onAddQuestion: (question: String, answer: String, topic: String, role: String) -> Unit,
    onEditQuestion: (cardId: String, question: String, answer: String, topic: String, role: String) -> Unit,
    cards: List<com.kanedasec.flashcards.data.FlashcardEntity>,
) {
    var topicExpanded by remember { mutableStateOf(false) }
    var roleExpanded by remember { mutableStateOf(false) }
    var editCardId by remember { mutableStateOf<String?>(null) }
    var formQuestion by remember { mutableStateOf("") }
    var formAnswer by remember { mutableStateOf("") }
    var formTopic by remember { mutableStateOf("") }
    var formRole by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CyberPanel {
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = query,
                onValueChange = onQueryChange,
                label = { Text("Search", color = NeonBlue) },
                singleLine = true,
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(
                    expanded = topicExpanded,
                    onExpandedChange = { topicExpanded = !topicExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = selectedTopic,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Topic", color = NeonBlue) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = topicExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    DropdownMenu(expanded = topicExpanded, onDismissRequest = { topicExpanded = false }) {
                        topics.forEach {
                            DropdownMenuItem(text = { Text(it) }, onClick = {
                                onTopicChange(it)
                                topicExpanded = false
                            })
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = roleExpanded,
                    onExpandedChange = { roleExpanded = !roleExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = selectedRole,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Role", color = NeonBlue) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roleExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    DropdownMenu(expanded = roleExpanded, onDismissRequest = { roleExpanded = false }) {
                        roles.forEach {
                            DropdownMenuItem(text = { Text(it) }, onClick = {
                                onRoleChange(it)
                                roleExpanded = false
                            })
                        }
                    }
                }
            }

            Text("Results: ${cards.size}", color = NeonYellow, style = MaterialTheme.typography.titleSmall)

            NeonButton(if (editCardId == null) "Add New Question" else "Cancel Edit") {
                if (editCardId == null) {
                    editCardId = "__new__"
                    formQuestion = ""
                    formAnswer = ""
                    formTopic = selectedTopic.takeIf { it != "All" } ?: ""
                    formRole = selectedRole.takeIf { it != "All" } ?: ""
                    formError = ""
                } else {
                    editCardId = null
                    formError = ""
                }
            }

            if (editCardId != null) {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = formQuestion,
                    onValueChange = { formQuestion = it },
                    label = { Text("Question") },
                )
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = formAnswer,
                    onValueChange = { formAnswer = it },
                    label = { Text("Answer") },
                )
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = formTopic,
                    onValueChange = { formTopic = it },
                    label = { Text("Topic (required)") },
                    singleLine = true,
                )
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = formRole,
                    onValueChange = { formRole = it },
                    label = { Text("Role (required)") },
                    singleLine = true,
                )
                if (formError.isNotBlank()) {
                    Text(formError, color = NeonPink)
                }
                NeonButton(if (editCardId == "__new__") "Save New Question" else "Save Changes", active = true) {
                    if (formQuestion.isBlank() || formAnswer.isBlank() || formTopic.isBlank() || formRole.isBlank()) {
                        formError = "Question, answer, topic, and role are required."
                    } else if (formTopic == "All" || formRole == "All") {
                        formError = "Please provide a specific topic and role (not 'All')."
                    } else {
                        if (editCardId == "__new__") {
                            onAddQuestion(formQuestion, formAnswer, formTopic, formRole)
                        } else {
                            onEditQuestion(editCardId!!, formQuestion, formAnswer, formTopic, formRole)
                        }
                        editCardId = null
                        formError = ""
                    }
                }
            }
        }

        cards.take(200).forEach { card ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = PanelDarkAlt),
                border = androidx.compose.foundation.BorderStroke(1.dp, NeonPink.copy(alpha = 0.45f)),
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(card.question, color = NeonCyan, fontWeight = FontWeight.SemiBold)
                    Text(card.answer, color = Color(0xFFEAE6FF))
                    Text("${card.topicPrimary} • ${card.rolesCsv}", color = NeonYellow, style = MaterialTheme.typography.labelSmall)
                    Text("id: ${card.id}", color = Color(0xFFB6B4D8), style = MaterialTheme.typography.labelSmall)
                    Text("difficulty: ${card.difficulty}", color = Color(0xFFB6B4D8), style = MaterialTheme.typography.labelSmall)
                    Text("repo_name: ${card.sourceRepoName}", color = Color(0xFFB6B4D8), style = MaterialTheme.typography.labelSmall)
                    Text("repo_url: ${card.sourceRepoPath}", color = Color(0xFFB6B4D8), style = MaterialTheme.typography.labelSmall)
                    NeonButton("Edit") {
                        editCardId = card.id
                        formQuestion = card.question
                        formAnswer = card.answer
                        formTopic = card.topicPrimary
                        formRole = card.rolesCsv
                        formError = ""
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReviewSection(
    state: ReviewUiState,
    topics: List<String>,
    roles: List<String>,
    selectedTopic: String,
    selectedRole: String,
    reviewMode: ReviewMode,
    reviewStarted: Boolean,
    onTopicChange: (String) -> Unit,
    onRoleChange: (String) -> Unit,
    onModeChange: (ReviewMode) -> Unit,
    onStartReview: () -> Unit,
    onRepeatReview: () -> Unit,
    onReveal: () -> Unit,
    onReload: () -> Unit,
    onRate: (ReviewRating) -> Unit,
) {
    var topicExpanded by remember { mutableStateOf(false) }
    var roleExpanded by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.verticalScroll(rememberScrollState())
    ) {
        CyberPanel {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(
                    expanded = topicExpanded,
                    onExpandedChange = { topicExpanded = !topicExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = selectedTopic,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Review Topic", color = NeonBlue) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = topicExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    DropdownMenu(expanded = topicExpanded, onDismissRequest = { topicExpanded = false }) {
                        topics.forEach {
                            DropdownMenuItem(text = { Text(it) }, onClick = {
                                onTopicChange(it)
                                topicExpanded = false
                            })
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = roleExpanded,
                    onExpandedChange = { roleExpanded = !roleExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = selectedRole,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Review Role", color = NeonBlue) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roleExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    DropdownMenu(expanded = roleExpanded, onDismissRequest = { roleExpanded = false }) {
                        roles.forEach {
                            DropdownMenuItem(text = { Text(it) }, onClick = {
                                onRoleChange(it)
                                roleExpanded = false
                            })
                        }
                    }
                }
            }
        }

        CyberPanel {
            Text("Review Mode", color = NeonYellow, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeonButton("Full", active = reviewMode == ReviewMode.FULL) { onModeChange(ReviewMode.FULL) }
                NeonButton("Random 5", active = reviewMode == ReviewMode.RANDOM) { onModeChange(ReviewMode.RANDOM) }
                NeonButton("Strengthen", active = reviewMode == ReviewMode.STRENGTHEN) { onModeChange(ReviewMode.STRENGTHEN) }
            }
            NeonButton("Start Review", active = true) { onStartReview() }
            Text(
                when (reviewMode) {
                    ReviewMode.FULL -> "All cards in set, randomized each cycle"
                    ReviewMode.RANDOM -> "5-card spam set only"
                    ReviewMode.STRENGTHEN -> "Lowest mastery first"
                },
                color = NeonCyan,
                style = MaterialTheme.typography.labelSmall
            )
            Text("Queue for current set: ${state.dueCount}", color = NeonYellow, style = MaterialTheme.typography.labelSmall)
        }

        if (state.sessionCompleted) {
            CyberPanel {
                Text("Session completed.", color = NeonPink, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonButton("Repeat Same Set", active = true) { onRepeatReview() }
                    NeonButton("Start New Set") { onStartReview() }
                }
            }
            return@Column
        }

        if (!reviewStarted) {
            CyberPanel {
                Text("Set topic/role/mode and press Start Review.", color = NeonPink)
                Text("Queue: ${state.dueCount}", color = NeonYellow)
            }
            return@Column
        }

        if (state.emptyQueue) {
            CyberPanel {
                Text("No cards available in this mode/filter", color = NeonPink)
                NeonButton("Refresh") { onReload() }
            }
            return@Column
        }

        CyberPanel {
            Text("QUESTION", color = NeonYellow, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text("Score: ${state.questionScore}/100", color = NeonPink, style = MaterialTheme.typography.labelSmall)
            Text(state.question, color = NeonCyan, fontWeight = FontWeight.SemiBold)
            NeonButton(if (state.showAnswer) "Hide Answer" else "Show Answer", active = true) { onReveal() }
            if (state.showAnswer) {
                Text("ANSWER", color = NeonYellow, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(state.answer, color = Color(0xFFECE9FF))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onRate(ReviewRating.AGAIN) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4E2AE6), contentColor = Color.White)) { Text("Again") }
                    Button(onClick = { onRate(ReviewRating.HARD) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2570F0), contentColor = Color.White)) { Text("Hard") }
                    Button(onClick = { onRate(ReviewRating.GOOD) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C9A7), contentColor = Color.Black)) { Text("Good") }
                    Button(onClick = { onRate(ReviewRating.EASY) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE54D), contentColor = Color.Black)) { Text("Easy") }
                }
            }
        }
    }
}

@Composable
private fun ScoreSection(
    topicScores: List<com.kanedasec.flashcards.data.TopicScoreRow>,
    roleScores: List<com.kanedasec.flashcards.data.RoleScoreRow>,
    onClearScores: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.verticalScroll(rememberScrollState())
    ) {
        CyberPanel {
            Text("Score Controls", color = NeonYellow, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            NeonButton("Clear Scores", active = true) { onClearScores() }
        }

        CyberPanel {
            Text("All Topic Scores", color = NeonYellow, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (topicScores.isEmpty()) {
                Text("No topic scores yet.", color = NeonPink)
            } else {
                topicScores.forEach { row ->
                    val pct = if (row.avgScore.isNaN()) 0 else row.avgScore.toInt()
                    Text("${row.topic}: $pct/100 (${row.totalReviews} reviews)", color = NeonCyan)
                }
            }
        }

        CyberPanel {
            Text("All Role Scores", color = NeonYellow, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (roleScores.isEmpty()) {
                Text("No role scores yet.", color = NeonPink)
            } else {
                roleScores.forEach { row ->
                    val pct = if (row.avgScore.isNaN()) 0 else row.avgScore.toInt()
                    Text("${row.role}: $pct/100 (${row.totalReviews} reviews)", color = NeonCyan)
                }
            }
        }
    }
}
