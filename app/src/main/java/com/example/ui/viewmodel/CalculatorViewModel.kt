package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.math.BigDecimalExpressionEngine
import com.example.core.math.BitwiseOp
import com.example.core.math.NumberFormatter
import com.example.core.math.ProgrammerEngine
import com.example.core.model.AngleMode
import com.example.core.model.CalcMode
import com.example.core.model.EvalResult
import com.example.core.model.NumberFormatStyle
import com.example.core.model.ProgrammerBase
import com.example.core.model.ThemeMode
import com.example.core.model.UserPreferences
import com.example.core.model.WordSize
import com.example.data.local.CalcDatabase
import com.example.data.local.HistoryEntry
import com.example.data.local.PreferencesRepository
import com.example.data.local.UserConstant
import com.example.data.repository.CalcRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.MathContext

data class CalculatorUiState(
    val activeMode: CalcMode = CalcMode.STANDARD,
    val expressionField: TextFieldValue = TextFieldValue(""),
    val previewResult: String = "",
    val errorMessage: String? = null,
    val lastEvaluatedExpression: String = "",
    val justEvaluated: Boolean = false,
    val isSecondShift: Boolean = false,
    val memoryValue: BigDecimal? = null,
    // Programmer state
    val programmerValue: Long = 0L,
    val programmerAccumulator: Long? = null,
    val programmerPendingOp: BitwiseOp? = null,
    val programmerStartNewEntry: Boolean = true,
    val programmerError: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class CalculatorViewModel(application: Application) : AndroidViewModel(application) {

    private val database = CalcDatabase.getInstance(application)
    private val repository = CalcRepository(database.historyDao(), database.userConstantDao())
    private val prefsRepo = PreferencesRepository(application)

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences()
    )

    private val _historyQuery = MutableStateFlow("")
    val historyQuery: StateFlow<String> = _historyQuery.asStateFlow()

    val historyEntries: StateFlow<List<HistoryEntry>> = _historyQuery
        .flatMapLatest { repository.observeHistory(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val userConstants: StateFlow<List<UserConstant>> = repository.observeConstants().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    private fun constantMap(): Map<String, BigDecimal> {
        val map = mutableMapOf<String, BigDecimal>()
        for (c in userConstants.value) {
            val cleaned = c.valueText.trim().replace(',', '.')
            val bd = cleaned.toBigDecimalOrNull()
            if (bd != null) {
                map[c.name] = bd
            }
        }
        return map
    }

    fun selectMode(mode: CalcMode) {
        _uiState.update { it.copy(activeMode = mode, errorMessage = null, programmerError = null) }
    }

    fun toggleSecondShift() {
        _uiState.update { it.copy(isSecondShift = !it.isSecondShift) }
    }

    fun onExpressionFieldChange(newField: TextFieldValue) {
        // Accept cursor moves or manual edits cleanly
        val filteredText = newField.text
        _uiState.update {
            it.copy(
                expressionField = newField.copy(text = filteredText),
                justEvaluated = false,
                errorMessage = null
            )
        }
        recomputeLivePreview()
    }

    fun insertToken(token: String, replaceOnFreshResult: Boolean = false) {
        val current = _uiState.value
        val field = if (current.justEvaluated && replaceOnFreshResult) {
            TextFieldValue("", TextRange.Zero)
        } else {
            current.expressionField
        }

        val start = field.selection.min.coerceIn(0, field.text.length)
        val end = field.selection.max.coerceIn(0, field.text.length)
        val newText = field.text.replaceRange(start, end, token)
        val newCursor = start + token.length
        _uiState.update {
            it.copy(
                expressionField = TextFieldValue(newText, TextRange(newCursor)),
                justEvaluated = false,
                errorMessage = null
            )
        }
        recomputeLivePreview()
    }

    fun insertSmartParenthesis() {
        val text = _uiState.value.expressionField.text
        val cursor = _uiState.value.expressionField.selection.min.coerceIn(0, text.length)
        val before = text.substring(0, cursor)
        val openCount = before.count { it == '(' }
        val closeCount = before.count { it == ')' }
        val lastChar = before.lastOrNull()
        val shouldClose = openCount > closeCount &&
            lastChar != null &&
            (lastChar.isDigit() || lastChar == ')' || lastChar == 'π' || lastChar == 'e' || lastChar == '!' || lastChar == '%' || lastChar == '²' || lastChar == '³')
        insertToken(if (shouldClose) ")" else "(")
    }

    fun toggleSign() {
        val state = _uiState.value
        val text = state.expressionField.text
        if (text.isBlank()) {
            insertToken("−")
            return
        }
        val newText = if (text.startsWith("−") || text.startsWith("-")) {
            text.substring(1)
        } else {
            "−$text"
        }
        _uiState.update {
            it.copy(
                expressionField = TextFieldValue(newText, TextRange(newText.length)),
                justEvaluated = false,
                errorMessage = null
            )
        }
        recomputeLivePreview()
    }

    fun backspace() {
        val field = _uiState.value.expressionField
        val text = field.text
        if (text.isEmpty()) return
        val start = field.selection.min.coerceIn(0, text.length)
        val end = field.selection.max.coerceIn(0, text.length)
        val (newText, newCursor) = if (start != end) {
            text.removeRange(start, end) to start
        } else if (start > 0) {
            text.removeRange(start - 1, start) to (start - 1)
        } else {
            text to 0
        }
        _uiState.update {
            it.copy(
                expressionField = TextFieldValue(newText, TextRange(newCursor)),
                justEvaluated = false,
                errorMessage = null
            )
        }
        recomputeLivePreview()
    }

    fun clearAll() {
        _uiState.update {
            it.copy(
                expressionField = TextFieldValue("", TextRange.Zero),
                previewResult = "",
                errorMessage = null,
                lastEvaluatedExpression = "",
                justEvaluated = false
            )
        }
    }

    fun evaluateCurrent() {
        val state = _uiState.value
        val expr = state.expressionField.text.trim()
        if (expr.isEmpty()) return

        val prefs = preferences.value
        when (val result = BigDecimalExpressionEngine.evaluate(expr, prefs.angleMode, constantMap(), autoCloseParens = true)) {
            is EvalResult.Success -> {
                val formatted = NumberFormatter.format(result.value, prefs.numberFormatStyle, prefs.decimalPrecision)
                val plain = NumberFormatter.formatPlain(result.value, prefs.decimalPrecision.coerceAtLeast(12))
                _uiState.update {
                    it.copy(
                        expressionField = TextFieldValue(plain, TextRange(plain.length)),
                        lastEvaluatedExpression = expr,
                        previewResult = "",
                        errorMessage = null,
                        justEvaluated = true
                    )
                }
                viewModelScope.launch {
                    repository.saveHistory(expr, formatted, state.activeMode.name)
                }
            }
            is EvalResult.Error -> {
                _uiState.update {
                    it.copy(errorMessage = result.detail, previewResult = "")
                }
            }
        }
    }

    fun recomputeLivePreview() {
        val prefs = preferences.value
        if (!prefs.showLivePreview) {
            _uiState.update { it.copy(previewResult = "") }
            return
        }
        val expr = _uiState.value.expressionField.text.trim()
        if (expr.isEmpty() || _uiState.value.justEvaluated) {
            _uiState.update { it.copy(previewResult = "") }
            return
        }
        // Only preview if expression looks meaningful (not just a single literal number)
        if (expr.toBigDecimalOrNull() != null) {
            _uiState.update { it.copy(previewResult = "") }
            return
        }
        when (val result = BigDecimalExpressionEngine.evaluate(expr, prefs.angleMode, constantMap(), autoCloseParens = true)) {
            is EvalResult.Success -> {
                val formatted = NumberFormatter.format(result.value, prefs.numberFormatStyle, prefs.decimalPrecision)
                _uiState.update { it.copy(previewResult = formatted) }
            }
            is EvalResult.Error -> {
                _uiState.update { it.copy(previewResult = "") }
            }
        }
    }

    fun pasteExpression(text: String) {
        val sanitized = text.trim().replace(",", "").take(120)
        if (sanitized.isNotEmpty()) {
            insertToken(sanitized, replaceOnFreshResult = false)
            _toastMessages.tryEmit("Pasted from clipboard")
        }
    }

    // Memory keys: MC, MR, M+, M-, MS
    private fun currentNumericValueOrNull(): BigDecimal? {
        val expr = _uiState.value.expressionField.text.trim()
        if (expr.isEmpty()) return null
        return when (val r = BigDecimalExpressionEngine.evaluate(expr, preferences.value.angleMode, constantMap(), true)) {
            is EvalResult.Success -> r.value
            is EvalResult.Error -> null
        }
    }

    fun memoryClear() {
        _uiState.update { it.copy(memoryValue = null) }
        _toastMessages.tryEmit("Memory cleared")
    }

    fun memoryStore() {
        val v = currentNumericValueOrNull() ?: return
        _uiState.update { it.copy(memoryValue = v) }
        _toastMessages.tryEmit("Stored in memory")
    }

    fun memoryRecall() {
        val m = _uiState.value.memoryValue ?: return
        val plain = NumberFormatter.formatPlain(m, preferences.value.decimalPrecision)
        insertToken(plain, replaceOnFreshResult = true)
    }

    fun memoryAdd() {
        val v = currentNumericValueOrNull() ?: return
        _uiState.update { it.copy(memoryValue = (it.memoryValue ?: BigDecimal.ZERO).add(v, MathContext.DECIMAL128)) }
        _toastMessages.tryEmit("Added to memory")
    }

    fun memorySubtract() {
        val v = currentNumericValueOrNull() ?: return
        _uiState.update { it.copy(memoryValue = (it.memoryValue ?: BigDecimal.ZERO).subtract(v, MathContext.DECIMAL128)) }
        _toastMessages.tryEmit("Subtracted from memory")
    }

    // Programmer Mode Actions
    fun setProgrammerBase(base: ProgrammerBase) {
        viewModelScope.launch { prefsRepo.setProgrammerBase(base) }
    }

    fun setWordSize(wordSize: WordSize) {
        _uiState.update {
            it.copy(
                programmerValue = ProgrammerEngine.mask(it.programmerValue, wordSize),
                programmerAccumulator = it.programmerAccumulator?.let { acc -> ProgrammerEngine.mask(acc, wordSize) }
            )
        }
        viewModelScope.launch { prefsRepo.setWordSize(wordSize) }
    }

    fun onProgrammerDigit(digitChar: Char) {
        val prefs = preferences.value
        val base = prefs.programmerBase
        val wordSize = prefs.wordSize
        val currentText = if (_uiState.value.programmerStartNewEntry) {
            ""
        } else {
            ProgrammerEngine.formatCompact(_uiState.value.programmerValue, base, wordSize)
                .let { if (it == "0") "" else it }
        }
        val candidate = currentText + digitChar.uppercaseChar()
        val parsed = ProgrammerEngine.parseInput(candidate, base, wordSize) ?: return
        _uiState.update {
            it.copy(
                programmerValue = parsed,
                programmerStartNewEntry = false,
                programmerError = null
            )
        }
    }

    fun onProgrammerBackspace() {
        val prefs = preferences.value
        val text = ProgrammerEngine.formatCompact(_uiState.value.programmerValue, prefs.programmerBase, prefs.wordSize)
        val trimmed = if (text.length <= 1) "0" else text.dropLast(1)
        val parsed = ProgrammerEngine.parseInput(trimmed, prefs.programmerBase, prefs.wordSize) ?: 0L
        _uiState.update { it.copy(programmerValue = parsed, programmerError = null) }
    }

    fun onProgrammerClear() {
        _uiState.update {
            it.copy(
                programmerValue = 0L,
                programmerAccumulator = null,
                programmerPendingOp = null,
                programmerStartNewEntry = true,
                programmerError = null
            )
        }
    }

    fun onProgrammerBinaryOp(op: BitwiseOp) {
        val state = _uiState.value
        val wordSize = preferences.value.wordSize
        if (state.programmerAccumulator != null && state.programmerPendingOp != null && !state.programmerStartNewEntry) {
            ProgrammerEngine.applyBinary(state.programmerAccumulator, state.programmerValue, state.programmerPendingOp, wordSize)
                .onSuccess { res ->
                    _uiState.update {
                        it.copy(
                            programmerValue = res,
                            programmerAccumulator = res,
                            programmerPendingOp = op,
                            programmerStartNewEntry = true,
                            programmerError = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(programmerError = err.message ?: "Error") }
                }
        } else {
            _uiState.update {
                it.copy(
                    programmerAccumulator = state.programmerValue,
                    programmerPendingOp = op,
                    programmerStartNewEntry = true,
                    programmerError = null
                )
            }
        }
    }

    fun onProgrammerNot() {
        val wordSize = preferences.value.wordSize
        _uiState.update {
            it.copy(
                programmerValue = ProgrammerEngine.applyNot(it.programmerValue, wordSize),
                programmerStartNewEntry = true,
                programmerError = null
            )
        }
    }

    fun onProgrammerEquals() {
        val state = _uiState.value
        val op = state.programmerPendingOp ?: return
        val acc = state.programmerAccumulator ?: return
        val wordSize = preferences.value.wordSize
        ProgrammerEngine.applyBinary(acc, state.programmerValue, op, wordSize)
            .onSuccess { res ->
                val hexExpr = "${ProgrammerEngine.formatCompact(acc, ProgrammerBase.HEX, wordSize)} ${op.label} ${ProgrammerEngine.formatCompact(state.programmerValue, ProgrammerBase.HEX, wordSize)}"
                val hexRes = "0x${ProgrammerEngine.formatCompact(res, ProgrammerBase.HEX, wordSize)}"
                _uiState.update {
                    it.copy(
                        programmerValue = res,
                        programmerAccumulator = null,
                        programmerPendingOp = null,
                        programmerStartNewEntry = true,
                        programmerError = null
                    )
                }
                viewModelScope.launch { repository.saveHistory(hexExpr, hexRes, CalcMode.PROGRAMMER.name) }
            }
            .onFailure { err ->
                _uiState.update { it.copy(programmerError = err.message ?: "Error") }
            }
    }

    fun toggleProgrammerBit(bitIndex: Int) {
        val wordSize = preferences.value.wordSize
        _uiState.update {
            it.copy(
                programmerValue = ProgrammerEngine.toggleBit(it.programmerValue, bitIndex, wordSize),
                programmerError = null
            )
        }
    }

    // History Actions
    fun setHistoryQuery(query: String) {
        _historyQuery.value = query
    }

    fun reuseHistoryEntry(entry: HistoryEntry) {
        _uiState.update {
            it.copy(
                activeMode = if (it.activeMode == CalcMode.SCIENTIFIC) CalcMode.SCIENTIFIC else CalcMode.STANDARD,
                expressionField = TextFieldValue(entry.expression, TextRange(entry.expression.length)),
                justEvaluated = false,
                errorMessage = null
            )
        }
        recomputeLivePreview()
    }

    fun togglePin(entry: HistoryEntry) {
        viewModelScope.launch { repository.togglePin(entry) }
    }

    fun deleteHistory(id: Long) {
        viewModelScope.launch { repository.deleteHistory(id) }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllHistory()
            _toastMessages.tryEmit("History cleared")
        }
    }

    suspend fun getExportJson(): String = repository.exportHistoryJson()
    suspend fun getExportCsv(): String = repository.exportHistoryCsv()

    fun importHistoryJson(json: String) {
        viewModelScope.launch {
            val count = repository.importHistoryJson(json)
            _toastMessages.emit(
                if (count > 0) "Imported $count history items" else "No valid items found in file"
            )
        }
    }

    fun saveCustomEntryToHistory(expression: String, result: String, mode: String, note: String = "") {
        viewModelScope.launch { repository.saveHistory(expression, result, mode, note) }
    }

    // Constants Actions
    fun saveConstant(name: String, valueText: String, description: String) {
        val cleanName = name.trim().replace(" ", "_")
        if (cleanName.isEmpty() || !cleanName.first().isLetter()) {
            _toastMessages.tryEmit("Name must start with a letter")
            return
        }
        val numeric = valueText.trim().replace(',', '.').toBigDecimalOrNull()
        if (numeric == null) {
            _toastMessages.tryEmit("Enter a valid numeric value")
            return
        }
        viewModelScope.launch {
            repository.saveConstant(
                UserConstant(
                    name = cleanName,
                    valueText = numeric.stripTrailingZeros().toPlainString(),
                    description = description.trim()
                )
            )
            _toastMessages.emit("Saved constant '$cleanName'")
        }
    }

    fun deleteConstant(id: Long) {
        viewModelScope.launch { repository.deleteConstant(id) }
    }

    // Preferences Actions
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { prefsRepo.setDynamicColor(enabled) }
    fun setAngleMode(mode: AngleMode) {
        viewModelScope.launch {
            prefsRepo.setAngleMode(mode)
            recomputeLivePreview()
        }
    }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setHapticsEnabled(enabled) }
    fun setSoundEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setSoundEnabled(enabled) }
    fun setNumberFormatStyle(style: NumberFormatStyle) {
        viewModelScope.launch {
            prefsRepo.setNumberFormatStyle(style)
            recomputeLivePreview()
        }
    }
    fun setDecimalPrecision(precision: Int) {
        viewModelScope.launch {
            prefsRepo.setDecimalPrecision(precision)
            recomputeLivePreview()
        }
    }
    fun setShowLivePreview(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setShowLivePreview(enabled)
            recomputeLivePreview()
        }
    }
}
