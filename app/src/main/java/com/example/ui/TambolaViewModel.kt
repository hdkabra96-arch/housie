package com.example.ui

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GamePrize
import com.example.data.GameSession
import com.example.data.TambolaDatabase
import com.example.data.TambolaRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

class TambolaViewModel(application: Application) : AndroidViewModel(application), TextToSpeech.OnInitListener {

  private val database = TambolaDatabase.getDatabase(application, viewModelScope)
  private val repository = TambolaRepository(database.tambolaDao())

  // Database-backed state flows
  val prizes: StateFlow<List<GamePrize>> = repository.allPrizes
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val sessions: StateFlow<List<GameSession>> = repository.allSessions
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  // Navigation Tab: "Play", "Scan" (Verify), "History", "Settings"
  private val _currentTab = MutableStateFlow("Play")
  val currentTab: StateFlow<String> = _currentTab.asStateFlow()

  // App settings saved in SharedPreferences
  private val prefs = application.getSharedPreferences("tambola_party_prefs", Context.MODE_PRIVATE)

  private val _themeSetting = MutableStateFlow(prefs.getString("theme", "System") ?: "System")
  val themeSetting: StateFlow<String> = _themeSetting.asStateFlow()

  private val _voiceEnabled = MutableStateFlow(prefs.getBoolean("voice_enabled", true))
  val voiceEnabled: StateFlow<Boolean> = _voiceEnabled.asStateFlow()

  private val _soundEffectsEnabled = MutableStateFlow(prefs.getBoolean("sound_effects_enabled", true))
  val soundEffectsEnabled: StateFlow<Boolean> = _soundEffectsEnabled.asStateFlow()

  private val _speechSpeed = MutableStateFlow(prefs.getFloat("speech_speed", 1.2f))
  val speechSpeed: StateFlow<Float> = _speechSpeed.asStateFlow()

  private val _autoPlaySpeed = MutableStateFlow(prefs.getString("auto_play_speed", "5s") ?: "5s")
  val autoPlaySpeed: StateFlow<String> = _autoPlaySpeed.asStateFlow()

  // User Stats
  private val _userCoins = MutableStateFlow(prefs.getInt("user_coins", 1240))
  val userCoins: StateFlow<Int> = _userCoins.asStateFlow()

  private val _userRank = MutableStateFlow(prefs.getString("user_rank", "Pro Bingo Master") ?: "Pro Bingo Master")
  val userRank: StateFlow<String> = _userRank.asStateFlow()

  // Live Game Board State Variables
  private val _gameInProgress = MutableStateFlow(false)
  val gameInProgress: StateFlow<Boolean> = _gameInProgress.asStateFlow()

  private val _hasActiveSavedGame = MutableStateFlow(false)
  val hasActiveSavedGame: StateFlow<Boolean> = _hasActiveSavedGame.asStateFlow()

  // Called in chronological order (First called is first, latest is at the end)
  private val _calledNumbers = MutableStateFlow<List<Int>>(emptyList())
  val calledNumbers: StateFlow<List<Int>> = _calledNumbers.asStateFlow()

  private val _currentNumber = MutableStateFlow<Int?>(null)
  val currentNumber: StateFlow<Int?> = _currentNumber.asStateFlow()

  private val _autoPlayActive = MutableStateFlow(false)
  val autoPlayActive: StateFlow<Boolean> = _autoPlayActive.asStateFlow()

  private val _miniBoardExpanded = MutableStateFlow(false)
  val miniBoardExpanded: StateFlow<Boolean> = _miniBoardExpanded.asStateFlow()

  private val _potCoins = MutableStateFlow(1250)
  val potCoins: StateFlow<Int> = _potCoins.asStateFlow()

  // Keypad & Verify Screen States
  val selectedVerifyPrize = mutableStateOf<GamePrize?>(null)
  val keyEntryInput = mutableStateOf("")
  val enteredClaimNumbers = mutableStateOf<List<Int>>(emptyList())
  val winnerNameInput = mutableStateOf("")
  val showScanningCameraDialog = mutableStateOf(false)
  
  // Custom dialog modals
  val showAddPrizeDialog = mutableStateOf(false)
  val verifyFeedbackSuccess = mutableStateOf<Boolean?>(null) // null = not verified, true = valid, false = invalid
  val verifyFeedbackMessage = mutableStateOf("")
  val verifyUnrecognizedNumbers = mutableStateOf<List<Int>>(emptyList())

  // TextToSpeech Object
  private var tts: TextToSpeech? = null
  private var ttsInitialized = false

  // Tone Generator for sound effects
  private var toneGen: ToneGenerator? = null

  private var autoPlayJob: Job? = null

  init {
    // Initialize TTS
    try {
      val attributionCtx = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
        application.createAttributionContext("default")
      } else {
        application
      }
      tts = TextToSpeech(attributionCtx, this)
      toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 80)
    } catch (e: Exception) {
      Log.e("TambolaViewModel", "Error creating TTS/ToneGenerator: ${e.message}")
    }

    // Load active ongoing game state from Room database if it exists
    viewModelScope.launch {
      try {
        repository.getActiveGameState()?.let { activeState ->
          if (activeState.gameInProgress) {
            _calledNumbers.value = if (activeState.calledNumbersCsv.isNotEmpty()) {
              activeState.calledNumbersCsv.split(",").map { it.toInt() }
            } else {
              emptyList()
            }
            _currentNumber.value = activeState.currentNumber
            _potCoins.value = activeState.potCoins
            _hasActiveSavedGame.value = true
          }
        }
      } catch (e: Exception) {
        Log.e("TambolaViewModel", "Error restoring active game state: ${e.message}")
      }
    }
  }

  override fun onInit(status: Int) {
    if (status == TextToSpeech.SUCCESS) {
      tts?.let { speechEngine ->
        val result = speechEngine.setLanguage(Locale.US)
        if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
          ttsInitialized = true
          speechEngine.setSpeechRate(_speechSpeed.value)
        }
      }
    }
  }

  // App Tab switcher
  fun setTab(tab: String) {
    _currentTab.value = tab
  }

  // Set Theme
  fun setTheme(theme: String) {
    _themeSetting.value = theme
    prefs.edit().putString("theme", theme).apply()
  }

  // Toggle Voice Announcements
  fun setVoiceEnabled(enabled: Boolean) {
    _voiceEnabled.value = enabled
    prefs.edit().putBoolean("voice_enabled", enabled).apply()
  }

  // Toggle Sound Effects
  fun setSoundEffectsEnabled(enabled: Boolean) {
    _soundEffectsEnabled.value = enabled
    prefs.edit().putBoolean("sound_effects_enabled", enabled).apply()
  }

  // Speech Speed Configuration
  fun setSpeechSpeed(speed: Float) {
    _speechSpeed.value = speed
    prefs.edit().putFloat("speech_speed", speed).apply()
    if (ttsInitialized) {
      tts?.setSpeechRate(speed)
    }
  }

  // AutoPlay Calling Speeds
  fun setAutoPlaySpeed(speed: String) {
    _autoPlaySpeed.value = speed
    prefs.edit().putString("auto_play_speed", speed).apply()
  }

  // Start New Game Arena Session
  fun startNewGame() {
    stopAutoPlay()
    _calledNumbers.value = emptyList()
    _currentNumber.value = null
    _potCoins.value = 1250 // reset pot
    _gameInProgress.value = true
    _currentTab.value = "Play"
    playBeep(440, 200)
    persistActiveState()
  }

  // Resume Existing Session
  fun resumeSession() {
    _gameInProgress.value = true
    _currentTab.value = "Play"
    playBeep(440, 100)
    persistActiveState()
  }

  // Draw Next Number
  fun drawNextNumber() {
    val currentCalled = _calledNumbers.value
    if (currentCalled.size >= 90) {
      // Game Board Full
      playBeep(300, 400)
      stopAutoPlay()
      return
    }

    // Get non-called numbers
    val remaining = (1..90).filter { it !in currentCalled }
    if (remaining.isNotEmpty()) {
      val next = remaining.random()
      _currentNumber.value = next
      val newList = currentCalled + next
      _calledNumbers.value = newList
      _potCoins.value = 1250 + (newList.size * 10) // dynamically increment pot value to look alive!

      playBeep(880, 100)
      speakNumber(next)
      persistActiveState()
    }
  }

  // Undo Last Called Number
  fun undoLastCall() {
    val currentCalled = _calledNumbers.value
    if (currentCalled.isNotEmpty()) {
      val removed = currentCalled.last()
      val newList = currentCalled.dropLast(1)
      _calledNumbers.value = newList
      _currentNumber.value = newList.lastOrNull()
      _potCoins.value = 1250 + (newList.size * 10)
      playBeep(350, 150)
      persistActiveState()
    }
  }

  private fun persistActiveState() {
    viewModelScope.launch {
      try {
        val calledCsv = _calledNumbers.value.joinToString(",")
        repository.saveActiveGameState(
          com.example.data.ActiveGameState(
            gameInProgress = _gameInProgress.value,
            calledNumbersCsv = calledCsv,
            currentNumber = _currentNumber.value,
            potCoins = _potCoins.value
          )
        )
        _hasActiveSavedGame.value = _gameInProgress.value
      } catch (e: Exception) {
        Log.e("TambolaViewModel", "Error persisting active state: ${e.message}")
      }
    }
  }

  // Toggle AutoPlay Coroutine
  fun toggleAutoPlay() {
    if (_autoPlayActive.value) {
      stopAutoPlay()
    } else {
      startAutoPlay()
    }
  }

  private fun startAutoPlay() {
    _autoPlayActive.value = true
    val delayMs = when (_autoPlaySpeed.value) {
      "3s" -> 3000L
      "10s" -> 10000L
      else -> 5000L
    }

    autoPlayJob = viewModelScope.launch {
      while (_autoPlayActive.value) {
        if (_calledNumbers.value.size >= 90) {
          stopAutoPlay()
          break
        }
        drawNextNumber()
        delay(delayMs)
      }
    }
  }

  private fun stopAutoPlay() {
    _autoPlayActive.value = false
    autoPlayJob?.cancel()
    autoPlayJob = null
  }

  fun toggleMiniBoardExpanded() {
    _miniBoardExpanded.value = !_miniBoardExpanded.value
  }

  fun playBeep(frequencyHz: Int, durationMs: Int) {
    if (_soundEffectsEnabled.value) {
      viewModelScope.launch {
        try {
          toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, durationMs)
        } catch (e: Exception) {
          Log.e("TambolaViewModel", "Beep error: ${e.message}")
        }
      }
    }
  }

  private fun speakNumber(num: Int) {
    if (_voiceEnabled.value && ttsInitialized) {
      val firstDigit = num / 10
      val secondDigit = num % 10
      val textToSpeak = if (num < 10) {
        "Single number $num, only $num"
      } else if (secondDigit == 0) {
        "Number $num, $firstDigit, Zero"
      } else {
        "Number $num! $firstDigit, $secondDigit"
      }
      tts?.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, null)
    }
  }

  // Prize Management & Adding Custom prizes in Room Db!
  fun addNewPrize(name: String, amountCoins: Int) {
    viewModelScope.launch {
      repository.insertPrize(GamePrize(name = name, amountCoins = amountCoins, isCustom = true))
      playBeep(600, 200)
    }
  }

  fun deletePrize(prize: GamePrize) {
    viewModelScope.launch {
      repository.deletePrize(prize)
    }
  }

  // Verify Claim Keys handler
  fun pressKey(key: String) {
    if (keyEntryInput.value.length < 2) {
      keyEntryInput.value = keyEntryInput.value + key
      playBeep(700, 50)
    }
  }

  fun clearKeyEntry() {
    keyEntryInput.value = ""
    playBeep(450, 50)
  }

  fun addKeyEntryToClaimNumbers() {
    val input = keyEntryInput.value
    if (input.isNotEmpty()) {
      val num = input.toInt()
      if (num in 1..90) {
        if (num !in enteredClaimNumbers.value) {
          enteredClaimNumbers.value = (enteredClaimNumbers.value + num).sorted()
          playBeep(900, 100)
        }
      }
      keyEntryInput.value = ""
    }
  }

  fun removeClaimNumber(num: Int) {
    enteredClaimNumbers.value = enteredClaimNumbers.value.filter { it != num }
    playBeep(400, 80)
  }

  fun verifyClaim() {
    val selectedPrizeObj = selectedVerifyPrize.value ?: prizes.value.firstOrNull { it.name == "Top Line" }
    val claimList = enteredClaimNumbers.value
    val calledSet = _calledNumbers.value.toSet()

    if (selectedPrizeObj == null) {
      verifyFeedbackSuccess.value = false
      verifyFeedbackMessage.value = "Please select a prize to verify against."
      verifyUnrecognizedNumbers.value = emptyList()
      return
    }

    if (claimList.isEmpty()) {
      verifyFeedbackSuccess.value = false
      verifyFeedbackMessage.value = "Please enter ticket numbers using the keypad to verify."
      verifyUnrecognizedNumbers.value = emptyList()
      return
    }

    // 1. Check for unrecognized called numbers
    val unrecognized = claimList.filter { it !in calledSet }

    if (unrecognized.isNotEmpty()) {
      verifyFeedbackSuccess.value = false
      verifyFeedbackMessage.value = "INVALID CLAIM\nUncalled numbers detected!"
      verifyUnrecognizedNumbers.value = unrecognized
      playBeep(250, 300)
      return
    }

    // 2. Perform game rules validations
    when (selectedPrizeObj.name) {
      "Early Five" -> {
        if (claimList.size < 5) {
          verifyFeedbackSuccess.value = false
          verifyFeedbackMessage.value = "INVALID CLAIM\nNeed at least 5 called numbers for Early Five!"
          verifyUnrecognizedNumbers.value = emptyList()
          playBeep(250, 300)
          return
        }
      }
      "Full House" -> {
        if (claimList.size < 15) {
          verifyFeedbackSuccess.value = false
          verifyFeedbackMessage.value = "INVALID CLAIM\nNeed 15 called numbers for a valid Full House!"
          verifyUnrecognizedNumbers.value = emptyList()
          playBeep(250, 300)
          return
        }
      }
      else -> {
        // Standard lines or other default lines need at least 5 numbers
        if (claimList.size < 5) {
          verifyFeedbackSuccess.value = false
          verifyFeedbackMessage.value = "INVALID CLAIM\nClaim for ${selectedPrizeObj.name} requires at least 5 numbers!"
          verifyUnrecognizedNumbers.value = emptyList()
          playBeep(250, 300)
          return
        }
      }
    }

    // 3. Success Valid Winner!
    verifyFeedbackSuccess.value = true
    verifyFeedbackMessage.value = "VALID CLAIM!\n${selectedPrizeObj.name.uppercase()} SECURED!"
    verifyUnrecognizedNumbers.value = emptyList()
    playBeep(1200, 400)
  }

  fun confirmWinner() {
    val selectedPrizeObj = selectedVerifyPrize.value ?: prizes.value.firstOrNull() ?: GamePrize(name = "Top Line", amountCoins = 100)
    val sessionCalledCsv = _calledNumbers.value.joinToString(",")
    val finalWinner = winnerNameInput.value.ifBlank { "Host" }

    viewModelScope.launch {
      // Save session to past history
      repository.insertSession(
        GameSession(
          timestamp = System.currentTimeMillis(),
          calledNumbersCsv = sessionCalledCsv,
          mainWinnerPrizeName = selectedPrizeObj.name,
          potCoinsClaimed = selectedPrizeObj.amountCoins,
          winnerName = finalWinner
        )
      )

      // Delete active game state since game is fully completed
      try {
        repository.deleteActiveGameState()
      } catch (e: Exception) {
        Log.e("TambolaViewModel", "Error deleting active game state: ${e.message}")
      }
      _hasActiveSavedGame.value = false
      _gameInProgress.value = false

      // Add prize coins to user balance/scores
      val currentCoins = _userCoins.value
      val newCoins = currentCoins + selectedPrizeObj.amountCoins
      _userCoins.value = newCoins
      prefs.edit().putInt("user_coins", newCoins).apply()

      // Reset verify variables
      verifyFeedbackSuccess.value = null
      verifyFeedbackMessage.value = ""
      enteredClaimNumbers.value = emptyList()
      keyEntryInput.value = ""
      winnerNameInput.value = ""

      // Route to history screen
      _currentTab.value = "History"
      playBeep(1000, 200)
    }
  }

  fun resetVerifyState() {
    verifyFeedbackSuccess.value = null
    verifyFeedbackMessage.value = ""
    enteredClaimNumbers.value = emptyList()
    keyEntryInput.value = ""
    winnerNameInput.value = ""
  }

  fun exitGame() {
    stopAutoPlay()
    _gameInProgress.value = false
  }

  fun clearAllSessions() {
    viewModelScope.launch {
      repository.clearAllSessions()
      _userCoins.value = 1240
      prefs.edit().putInt("user_coins", 1240).apply()
    }
  }

  // Generate dynamic user tickets for the simulation scanner based on current called numbers.
  fun getSimulatedTicketsForScan(): List<SimulatedTicket> {
    val currentDrawn = _calledNumbers.value
    val allNumbers = (1..90).toList()
    val uncalled = allNumbers.filter { it !in currentDrawn }

    // Ticket 1: 5 drawn numbers (Early 5 valid claim)
    val winNumbers = mutableListOf<Int>()
    if (currentDrawn.size >= 5) {
      winNumbers.addAll(currentDrawn.shuffled().take(5))
    } else {
      winNumbers.addAll(currentDrawn)
      val needed = 5 - currentDrawn.size
      if (uncalled.isNotEmpty()) {
        winNumbers.addAll(uncalled.shuffled().take(needed))
      }
    }
    winNumbers.sort()

    // Ticket 2: 3 drawn numbers, 2 uncalled numbers (Partial claim - fails validation)
    val partialNumbers = mutableListOf<Int>()
    if (currentDrawn.size >= 3) {
      partialNumbers.addAll(currentDrawn.shuffled().take(3))
    } else {
      partialNumbers.addAll(currentDrawn)
    }
    val partialNeeded = 5 - partialNumbers.size
    if (partialNeeded > 0 && uncalled.isNotEmpty()) {
      partialNumbers.addAll(uncalled.shuffled().take(partialNeeded))
    }
    partialNumbers.sort()

    // Ticket 3: 5 completely uncalled numbers (Bogus claim)
    val bogusNumbers = mutableListOf<Int>()
    if (uncalled.size >= 5) {
      bogusNumbers.addAll(uncalled.shuffled().take(5))
    } else {
      bogusNumbers.addAll(listOf(14, 25, 39, 66, 85))
    }
    bogusNumbers.sort()

    return listOf(
      SimulatedTicket(playerName = "Rahul (Perfect Winning Ticket)", numbers = winNumbers, status = "Matches called numbers!"),
      SimulatedTicket(playerName = "Priya (Invalid Ticket - 2 uncalled)", numbers = partialNumbers, status = "Contains 3 called, 2 uncalled"),
      SimulatedTicket(playerName = "Amit (COMPLETELY BOGUS)", numbers = bogusNumbers, status = "All 5 numbers are uncalled")
    )
  }

  override fun onCleared() {
    super.onCleared()
    stopAutoPlay()
    tts?.let { speechEngine ->
      speechEngine.stop()
      speechEngine.shutdown()
    }
  }
}

data class SimulatedTicket(
  val playerName: String,
  val numbers: List<Int>,
  val status: String
)
