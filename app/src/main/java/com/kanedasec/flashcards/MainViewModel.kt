package com.kanedasec.flashcards

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kanedasec.flashcards.data.AppDatabase
import com.kanedasec.flashcards.data.DueCandidateRow
import com.kanedasec.flashcards.data.FlashcardEntity
import com.kanedasec.flashcards.data.FlashcardRepository
import com.kanedasec.flashcards.data.RoleScoreRow
import com.kanedasec.flashcards.data.SearchFilter
import com.kanedasec.flashcards.data.TopicScoreRow
import com.kanedasec.flashcards.domain.ReviewMode
import com.kanedasec.flashcards.domain.ReviewRating
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReviewUiState(
    val question: String = "",
    val answer: String = "",
    val cardId: String = "",
    val dueCount: Int = 0,
    val questionScore: Int = 0,
    val showAnswer: Boolean = false,
    val emptyQueue: Boolean = false,
    val sessionCompleted: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FlashcardRepository(AppDatabase.get(application))

    private val _filter = MutableStateFlow(SearchFilter())
    val filter: StateFlow<SearchFilter> = _filter.asStateFlow()

    private val _topics = MutableStateFlow(listOf("All"))
    val topics: StateFlow<List<String>> = _topics.asStateFlow()

    private val _roles = MutableStateFlow(listOf("All"))
    val roles: StateFlow<List<String>> = _roles.asStateFlow()

    private val _totalCards = MutableStateFlow(0)
    val totalCards: StateFlow<Int> = _totalCards.asStateFlow()

    private val _reviewUi = MutableStateFlow(ReviewUiState())
    val reviewUi: StateFlow<ReviewUiState> = _reviewUi.asStateFlow()

    private val _reviewTopic = MutableStateFlow("All")
    val reviewTopic: StateFlow<String> = _reviewTopic.asStateFlow()

    private val _reviewRole = MutableStateFlow("All")
    val reviewRole: StateFlow<String> = _reviewRole.asStateFlow()

    private val _reviewMode = MutableStateFlow(ReviewMode.FULL)
    val reviewMode: StateFlow<ReviewMode> = _reviewMode.asStateFlow()

    private val _reviewStarted = MutableStateFlow(false)
    val reviewStarted: StateFlow<Boolean> = _reviewStarted.asStateFlow()

    private val _topicScores = MutableStateFlow<List<TopicScoreRow>>(emptyList())
    val topicScores: StateFlow<List<TopicScoreRow>> = _topicScores.asStateFlow()

    private val _roleScores = MutableStateFlow<List<RoleScoreRow>>(emptyList())
    val roleScores: StateFlow<List<RoleScoreRow>> = _roleScores.asStateFlow()

    private var reviewQueue: List<String> = emptyList()
    private var reviewIndex: Int = 0

    val cards: StateFlow<List<FlashcardEntity>> = _filter
        .flatMapLatest { repository.search(it) }
        .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.importFromAssetsIfEmpty(getApplication())
            repository.normalizeUnansweredScores()
            _totalCards.value = repository.totalCards()
            _topics.value = repository.defaultTopicOptions()
            _roles.value = listOf("All") + repository.roles()
            refreshPreviewQueueCount()
            loadScores()
        }
    }

    fun updateQuery(query: String) {
        _filter.value = _filter.value.copy(query = query)
    }

    fun updateTopic(topic: String) {
        _filter.value = _filter.value.copy(topic = topic)
    }

    fun updateRole(role: String) {
        _filter.value = _filter.value.copy(role = role)
    }

    fun toggleAnswer() {
        _reviewUi.value = _reviewUi.value.copy(showAnswer = !_reviewUi.value.showAnswer)
    }

    fun startReview() {
        viewModelScope.launch {
            reloadQueue(resetIndex = true)
            if (reviewQueue.isEmpty()) {
                _reviewStarted.value = false
                _reviewUi.value = ReviewUiState(dueCount = 0, emptyQueue = true)
                return@launch
            }
            _reviewStarted.value = true
            loadCurrentCard()
        }
    }

    fun repeatReview() {
        viewModelScope.launch {
            if (reviewQueue.isEmpty()) {
                startReview()
                return@launch
            }
            reviewIndex = 0
            _reviewStarted.value = true
            _reviewUi.value = _reviewUi.value.copy(sessionCompleted = false, showAnswer = false)
            loadCurrentCard()
        }
    }

    fun loadNextDueCard() {
        viewModelScope.launch {
            if (!_reviewStarted.value) return@launch
            loadCurrentCard()
        }
    }

    fun rateCurrent(rating: ReviewRating) {
        val cardId = _reviewUi.value.cardId
        if (cardId.isBlank() || !_reviewStarted.value) return
        viewModelScope.launch {
            repository.review(cardId, rating)
            reviewIndex += 1
            if (reviewIndex >= reviewQueue.size) {
                _reviewStarted.value = false
                _reviewUi.value = ReviewUiState(dueCount = 0, sessionCompleted = true)
            } else {
                loadCurrentCard()
            }
            loadScores()
        }
    }

    fun updateReviewTopic(topic: String) {
        viewModelScope.launch {
            _reviewTopic.value = topic
            resetSessionState()
            refreshPreviewQueueCount()
        }
    }

    fun updateReviewRole(role: String) {
        viewModelScope.launch {
            _reviewRole.value = role
            resetSessionState()
            refreshPreviewQueueCount()
        }
    }

    fun updateReviewMode(mode: ReviewMode) {
        viewModelScope.launch {
            _reviewMode.value = mode
            resetSessionState()
            refreshPreviewQueueCount()
        }
    }

    fun clearScores() {
        viewModelScope.launch {
            repository.clearScores()
            loadScores()
            if (_reviewStarted.value) {
                loadCurrentCard()
            } else {
                refreshPreviewQueueCount()
            }
        }
    }

    fun addQuestion(question: String, answer: String, topic: String, role: String) {
        viewModelScope.launch {
            repository.addCustomCard(
                question = question.trim(),
                answer = answer.trim(),
                topic = topic.trim(),
                role = role.trim(),
            )
            _totalCards.value = repository.totalCards()
            loadScores()
            refreshPreviewQueueCount()
        }
    }

    fun editQuestion(cardId: String, question: String, answer: String, topic: String, role: String) {
        viewModelScope.launch {
            repository.editCard(
                cardId = cardId,
                question = question.trim(),
                answer = answer.trim(),
                topic = topic.trim(),
                role = role.trim(),
            )
            _totalCards.value = repository.totalCards()
            loadScores()
            refreshPreviewQueueCount()
            if (_reviewStarted.value && _reviewUi.value.cardId == cardId) {
                loadCurrentCard()
            }
        }
    }

    private fun resetSessionState() {
        _reviewStarted.value = false
        reviewQueue = emptyList()
        reviewIndex = 0
        _reviewUi.value = ReviewUiState()
    }

    private suspend fun refreshPreviewQueueCount() {
        val candidates = currentCandidates()
        val queueCount = when (_reviewMode.value) {
            ReviewMode.FULL -> candidates.size
            ReviewMode.RANDOM -> minOf(5, candidates.size)
            ReviewMode.STRENGTHEN -> candidates.size
        }
        _reviewUi.value = ReviewUiState(dueCount = queueCount, emptyQueue = queueCount == 0)
    }

    private suspend fun currentCandidates(): List<DueCandidateRow> {
        return repository.reviewCandidates(topic = _reviewTopic.value, role = _reviewRole.value)
    }

    private suspend fun reloadQueue(resetIndex: Boolean) {
        val candidates = currentCandidates()
        reviewQueue = when (_reviewMode.value) {
            ReviewMode.FULL -> candidates.shuffled().map { it.cardId }
            ReviewMode.RANDOM -> candidates.shuffled().take(5).map { it.cardId }
            ReviewMode.STRENGTHEN -> candidates
                .sortedWith(compareBy<DueCandidateRow> { it.masteryScore }.thenByDescending { it.totalReviews })
                .map { it.cardId }
        }
        if (resetIndex || reviewIndex >= reviewQueue.size) {
            reviewIndex = 0
        }
    }

    private suspend fun loadCurrentCard() {
        if (reviewQueue.isEmpty() || reviewIndex >= reviewQueue.size) {
            _reviewStarted.value = false
            _reviewUi.value = ReviewUiState(dueCount = 0, sessionCompleted = true)
            return
        }

        val card = repository.reviewCardById(reviewQueue[reviewIndex]) ?: run {
            _reviewStarted.value = false
            _reviewUi.value = ReviewUiState(dueCount = 0, emptyQueue = true)
            return
        }

        _reviewUi.value = ReviewUiState(
            question = card.flashcard.question,
            answer = card.flashcard.answer,
            cardId = card.flashcard.id,
            dueCount = reviewQueue.size - reviewIndex,
            questionScore = card.state.masteryScore.roundToInt(),
            showAnswer = false,
            emptyQueue = false,
            sessionCompleted = false,
        )
    }

    private suspend fun loadScores() {
        _topicScores.value = repository.topicScores()
        _roleScores.value = repository.roleScores()
    }
}
