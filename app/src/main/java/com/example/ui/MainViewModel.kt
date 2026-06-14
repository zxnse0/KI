package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.TaskEntity
import com.example.data.TaskRepository
import com.example.network.Content
import com.example.network.GenerateContentRequest
import com.example.network.GenerationConfig
import com.example.network.Part
import com.example.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChatMessage(
    val sender: String, // "user" or "kan"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

class MainViewModel(private val repository: TaskRepository) : ViewModel() {

    // Localization context Language Code: "en", "ko", "es", "ja", "zh"
    private val _language = MutableStateFlow("ko")
    val language: StateFlow<String> = _language.asStateFlow()

    // Screen State: "dashboard", "assistant", "tasks", "settings"
    private val _currentScreen = MutableStateFlow("dashboard")
    val currentScreen: StateFlow<String> = _currentScreen.asStateFlow()

    // Room tasks flow
    val tasks: StateFlow<List<TaskEntity>> = repository.allTasks
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Chat Logs for Voice/Text interactions
    private val _chatLogs = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage("kan", "안녕하세요! 저는 지능형 비서 KI 챗봇입니다. 무엇이든 편하게 입력하거나 말씀해 보세요!")
        )
    )
    val chatLogs: StateFlow<List<ChatMessage>> = _chatLogs.asStateFlow()

    // Loading / Thinking status
    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    // Active mic recording status
    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    // Trigger TTS Event
    private val _speakEvent = MutableSharedFlow<String>()
    val speakEvent: SharedFlow<String> = _speakEvent.asSharedFlow()

    // Sound alert trigger flow (like "di di")
    private val _soundEvent = MutableSharedFlow<Unit>()
    val soundEvent: SharedFlow<Unit> = _soundEvent.asSharedFlow()

    // Feedback message (Toast/Snackbar info)
    private val _statusMessage = MutableStateFlow("")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    fun setLanguage(langCode: String) {
        _language.value = langCode
        updateWelcomeGreetings(langCode)
    }

    fun setScreen(screen: String) {
        _currentScreen.value = screen
    }

    fun setListening(listening: Boolean) {
        _isListening.value = listening
    }

    private fun updateWelcomeGreetings(langCode: String) {
        val helloText = when (langCode) {
            "ko" -> "안녕하세요! 저는 지능형 비서 KI 챗봇입니다. 무엇이든 편하게 입력하거나 말씀해 보세요!"
            "es" -> "¡Hola! Soy KI, tu asistente de chat inteligente. ¡Comencemos!"
            "ja" -> "こんにちは！私はKIチャットボットです。なんでもお尋ねください！"
            "zh" -> "你好！我是智能助手 KI。随时可以打字 or 语音与我对话！"
            else -> "Hello! I am KI, your intelligent AI chatbot task companion. How can I help today?"
        }
        _chatLogs.value = listOf(ChatMessage("kan", helloText))
    }

    // Interactive add task via UI directly
    fun addNewTask(rawTitle: String, category: String) {
        val title = java.text.Normalizer.normalize(rawTitle, java.text.Normalizer.Form.NFC)
        viewModelScope.launch {
            repository.insertTask(TaskEntity(title = title, category = category))
            _statusMessage.value = "Task created: $title"
        }
    }

    fun toggleTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.updateCompletionStatus(task.id, !task.isCompleted)
        }
    }

    fun deleteTask(id: Int) {
        viewModelScope.launch {
            repository.deleteTask(id)
        }
    }

    fun deleteCompleted() {
        viewModelScope.launch {
            repository.deleteCompletedTasks()
        }
    }

    fun clearStatus() {
        _statusMessage.value = ""
    }

    // Process recognized speech command
    fun processVoiceInput(rawInput: String) {
        if (rawInput.isBlank()) return
        val input = java.text.Normalizer.normalize(rawInput, java.text.Normalizer.Form.NFC)

        // 1. Log the user command visually
        val logs = _chatLogs.value.toMutableList()
        logs.add(ChatMessage("user", input))
        _chatLogs.value = logs

        // 2. Play alert sound "di di" when voice command is successfully input or trigger is hit
        viewModelScope.launch {
            _soundEvent.emit(Unit)
        }

        // 3. Switch to the Assistant screen automatically for cohesive UX during voice flow
        _currentScreen.value = "assistant"

        // 4. Processing flow (either real Gemini or robust local backup)
        _isThinking.value = true
        viewModelScope.launch(Dispatchers.IO) {
            val apiKey = com.example.BuildConfig.GEMINI_API_KEY
            val isKeyMissing = apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY"

            if (isKeyMissing) {
                // Key is missing: Use Local Backup Parser
                val localResult = parseCommandLocally(input, _language.value, tasks.value)
                withContext(Dispatchers.Main) {
                    _isThinking.value = false
                    if (localResult != null) {
                        executeParsedCommand(localResult)
                    } else {
                        // Show elegant setup guidelines
                        val setupGuide = when (_language.value) {
                            "ko" -> "안녕하세요! 저는 지능형 비서 KI 챗봇입니다. 현재 Gemini API 키가 활성화되지 않아 일상적인 대화 기능은 준비 중이지만, '마트 가기 추가', '업무 회의 추가', '1번 완료', '2번 제거' 같은 할 일 목록 관리 명령은 로컬 스마트 엔진을 통해 바로 수행할 수 있습니다! 💡\n\n(AI Studio 우측 상단의 Secrets 패널에 'GEMINI_API_KEY'를 등록하고 다시 빌드하시면 Gemini의 우수한 자유 대화와 인공지능 분석이 모두 기기에서 구동됩니다!)"
                            "es" -> "¡Hola! Soy KI, tu asistente. La clave de API de Gemini no está configurada, por lo que el chat libre está en preparación. Sin embargo, ¡puedes usar comandos locales como 'añadir comprar leche', 'completar 1' o 'eliminar 2'! 💡\n\n(Configura 'GEMINI_API_KEY' en el panel de Secrets en AI Studio para activar la IA completa)"
                            "ja" -> "こんにちは！私はKIアシスタントです。現在Gemini APIキーが設定されていないためフリートークはお使いいただけませんが、「買い物追加」「1番完了」「2番削除」などのタスク管理コマンドはローカルエンジンで動作可能です！💡\n\n(AI Studio右上のSecretsパネルに'GEMINI_API_KEY'を設定すると完璧なAIアシスタントに切り替わります)"
                            "zh" -> "您好！我是智能助手 KI。当前 Gemini API 密钥未配置，自由闲聊功能暂时不可用。但您依然可以使用本地智能指令，例如“添加买牛奶”、“完成 1”或“删除 2”！💡\n\n(请在 AI Studio 右上角的 Secrets 控制台中配置 'GEMINI_API_KEY' 以解锁完整 AI 体验)"
                            else -> "Hello! I am KI, your chatbot. Currently, the Gemini API Key is not configured for open-ended conversation. However, you can manage tasks offline right now using command shortcuts like 'add study', 'complete 1', or 'delete 2'! 💡\n\n(Configure 'GEMINI_API_KEY' in the Secrets panel in AI Studio to activate full AI cognition!)"
                        }
                        appendAssistantReply(setupGuide)
                        _speakEvent.emit(setupGuide)
                    }
                }
                return@launch
            }

            // Real Gemini Execution
            val currentTasks = tasks.value
            val tasksContext = if (currentTasks.isEmpty()) {
                "No active tasks."
            } else {
                currentTasks.joinToString("\n") { task ->
                    "ID: ${task.id} | Title: '${task.title}' | Category: '${task.category}' | Completed: ${task.isCompleted}"
                }
            }

            val systemLanguageGuide = when (_language.value) {
                "ko" -> "Speak and respond in Korean."
                "es" -> "Speak and respond in Spanish."
                "ja" -> "Speak and respond in Japanese."
                "zh" -> "Speak and respond in Chinese."
                else -> "Speak and respond in English."
            }

            val promptSystem = """
                You are KI, an intelligent conversational AI chatbot and task manager. 
                Your task is to analyze the user's chat input or spoken command and decide what actions to perform on their local task database, while formulating a crisp, friendly conversational reply.
                $systemLanguageGuide
                
                You MUST respond strictly with a valid JSON object matching the following fields and format. Do NOT wrap your answer in any additional introduction or conversational conversational elements. Output only pure JSON.
                
                Moshi Schema:
                {
                  "action": "CREATE" / "DELETE" / "COMPLETE" / "CLEAR_COMPLETED" / "NONE",
                  "title": "Clean task name" (set only if action is CREATE),
                  "category": "Work" / "Personal" / "Shopping" / "Ideas" (choose fits best, default is Personal, set only if action is CREATE),
                  "taskId": Int (the exact numerical ID of the task from the database context list below, set only if action is COMPLETE or DELETE),
                  "speech_reply": "Friendly vocal response to speak back in the user's language confirming the action"
                }

                Important logic guidelines:
                1. If user says 'add' or 'create' or similar hal-il command, set action to CREATE. Detect appropriate category from: Work (업무/trabajo/仕事/工作), Personal (개인/personal/個人/个人), Shopping (쇼핑/compras/買い物/购物), Ideas (아이디어/ideas/アイデア/想法).
                2. If user mentions number (e.g., 'Delete task 3' or '완료해줘 5번'), identify taskId cleanly from the task context list.
                3. If user says 'delete all' or 'complete task' but doesn't specify a valid ID, try to match by title from the task context list, otherwise ask they specify ID or name.
                4. Always synthesize a friendly and short conversational 'speech_reply' in the language requested. Keep it concise since it is read aloud! E.g. "I've added your grocery task." or "완료했습니다!".
                
                Current SQLite Room Database Context:
                $tasksContext
            """.trimIndent()

            val request = GenerateContentRequest(
                contents = listOf(
                    Content(
                        parts = listOf(Part(text = "User command: \"$input\""))
                    )
                ),
                systemInstruction = Content(
                    parts = listOf(Part(text = promptSystem))
                ),
                generationConfig = GenerationConfig(
                    temperature = 0.4f,
                    responseMimeType = "application/json"
                )
            )

            try {
                val response = RetrofitClient.service.generateContent(apiKey, request)
                val responseText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                
                withContext(Dispatchers.Main) {
                    _isThinking.value = false
                    if (responseText != null) {
                        val parsedCmd = RetrofitClient.parseVoiceCommand(responseText)
                        if (parsedCmd != null) {
                            executeParsedCommand(parsedCmd)
                        } else {
                            // Raw text fallback if JSON parsing failed
                            appendAssistantReply(responseText)
                            _speakEvent.emit(responseText)
                        }
                    } else {
                        // Network success but null response -> run local parser
                        val localResult = parseCommandLocally(input, _language.value, tasks.value)
                        if (localResult != null) {
                            executeParsedCommand(localResult)
                        } else {
                            val fallback = "No response from Gemini. Trying offline..."
                            appendAssistantReply(fallback)
                            _speakEvent.emit(fallback)
                        }
                    }
                }
            } catch (e: Exception) {
                // Network or API Call failed: automatically fall back to local parser so user has uninterrupted experience!
                val localResult = parseCommandLocally(input, _language.value, tasks.value)
                withContext(Dispatchers.Main) {
                    _isThinking.value = false
                    if (localResult != null) {
                        val originalSpeech = localResult.speechReply
                        val modifiedWithWarning = when (_language.value) {
                            "ko" -> "【로컬 백업 엔진 ⚠️】일시적인 네트워크 지연으로 로컬 분석을 실행했습니다: $originalSpeech"
                            "es" -> "【Local Backup ⚠️】Ejecutado con motor sin conexión por red: $originalSpeech"
                            "ja" -> "【ローカルバックアップ ⚠️】ネットワーク一時不通のため、オフラインで実行しました: $originalSpeech"
                            "zh" -> "【本地备用引擎 ⚠️】由于网络连接超时，已切换到本地分析完成：$originalSpeech"
                            else -> "【Local Backup ⚠️】Executed via offline engine due to network timeout: $originalSpeech"
                        }
                        executeParsedCommand(localResult.copy(speechReply = modifiedWithWarning))
                    } else {
                        val errorText = "Unable to process command. Please check your internet connection or Gemini API Key. Details: ${e.message}"
                        appendAssistantReply(errorText)
                        _speakEvent.emit("Connection issue. Please check network.")
                    }
                }
            }
        }
    }

    private suspend fun executeParsedCommand(cmd: com.example.network.KanVoiceCommand) {
        val action = cmd.action.uppercase()
        val speechReply = cmd.speechReply

        // Execute action on Room
        when (action) {
            "CREATE" -> {
                val title = cmd.title
                if (!title.isNullOrBlank()) {
                    val cat = cmd.category ?: "Personal"
                    repository.insertTask(TaskEntity(title = title, category = cat))
                }
            }
            "DELETE" -> {
                cmd.taskId?.let {
                    repository.deleteTask(it)
                }
            }
            "COMPLETE" -> {
                cmd.taskId?.let {
                    repository.updateCompletionStatus(it, true)
                }
            }
            "CLEAR_COMPLETED" -> {
                repository.deleteCompletedTasks()
            }
        }

        // Add to Chat Logs
        appendAssistantReply(speechReply)
        
        // Trigger Speak back
        _speakEvent.emit(speechReply)
    }

    private fun appendAssistantReply(reply: String) {
        val logs = _chatLogs.value.toMutableList()
        logs.add(ChatMessage("kan", reply))
        _chatLogs.value = logs
    }

    fun parseCommandLocally(input: String, lang: String, currentTasks: List<TaskEntity>): com.example.network.KanVoiceCommand? {
        val trimmed = input.trim().lowercase()
        
        // 1. CLEAR_COMPLETED checking
        val isClear = when (lang) {
            "ko" -> trimmed.contains("완료") && (trimmed.contains("지워") || trimmed.contains("삭제") || trimmed.contains("비워") || trimmed.contains("정리"))
            "es" -> trimmed.contains("limpiar") || (trimmed.contains("eliminar") && trimmed.contains("completad"))
            "ja" -> trimmed.contains("完了") && (trimmed.contains("クリア") || trimmed.contains("削除") || trimmed.contains("消去"))
            "zh" -> trimmed.contains("清除") || (trimmed.contains("删除") && trimmed.contains("完成"))
            else -> trimmed.contains("clear") || (trimmed.contains("delete") && trimmed.contains("completed"))
        }
        if (isClear) {
            val reply = when (lang) {
                "ko" -> "【로컬 스마트 엔진 💡】완료된 일을 모두 삭제했습니다."
                "es" -> "【Local Engine 💡】Se limpiaron todas las tareas completadas."
                "ja" -> "【Local Engine 💡】完了したタスクをクリアしました。"
                "zh" -> "【Local Engine 💡】已清除所有已完成的任务。"
                else -> "【Local Engine 💡】Cleared all completed tasks."
            }
            return com.example.network.KanVoiceCommand(action = "CLEAR_COMPLETED", speechReply = reply)
        }

        // 2. COMPLETE or DELETE checking
        val numberRegex = "(\\d+)".toRegex()
        val matchResult = numberRegex.find(trimmed)
        if (matchResult != null) {
            val numStr = matchResult.value
            val idVal = numStr.toIntOrNull()
            
            // Find task by index or ID
            val matchedTask = currentTasks.find { it.id == idVal } 
                ?: currentTasks.getOrNull((idVal ?: -1) - 1)
                
            if (matchedTask != null) {
                val isDelete = when (lang) {
                    "ko" -> trimmed.contains("삭제") || trimmed.contains("지워") || trimmed.contains("제거")
                    "es" -> trimmed.contains("eliminar") || trimmed.contains("borrar") || trimmed.contains("quitar")
                    "ja" -> trimmed.contains("削除") || trimmed.contains("消去") || trimmed.contains("消して")
                    "zh" -> trimmed.contains("删除") || trimmed.contains("移除")
                    else -> trimmed.contains("delete") || trimmed.contains("remove") || trimmed.contains("erase")
                }
                
                val isComplete = when (lang) {
                    "ko" -> trimmed.contains("완료") || trimmed.contains("끝") || trimmed.contains("성공") || trimmed.contains("완성") || trimmed.contains("끝냄") || trimmed.contains("끝내")
                    "es" -> trimmed.contains("completar") || trimmed.contains("hecho") || trimmed.contains("terminar")
                    "ja" -> trimmed.contains("完了") || trimmed.contains("終了") || trimmed.contains("できた")
                    "zh" -> trimmed.contains("完成") || trimmed.contains("做好")
                    else -> trimmed.contains("complete") || trimmed.contains("finish") || trimmed.contains("done")
                }
                
                if (isDelete) {
                    val reply = when (lang) {
                        "ko" -> "【로컬 스마트 엔진 💡】'${matchedTask.title}' 작업을 목록에서 삭제 완료했습니다!"
                        "es" -> "【Local Engine 💡】¡Tarea '${matchedTask.title}' eliminada con éxito!"
                        "ja" -> "【Local Engine 💡】タスク「${matchedTask.title}」を削除しました！"
                        "zh" -> "【Local Engine 💡】已成功删除任务「${matchedTask.title}」！"
                        else -> "【Local Engine 💡】Successfully deleted task '${matchedTask.title}'!"
                    }
                    return com.example.network.KanVoiceCommand(action = "DELETE", taskId = matchedTask.id, speechReply = reply)
                } else if (isComplete) {
                    val reply = when (lang) {
                        "ko" -> "【로컬 스마트 엔진 💡】'${matchedTask.title}' 작업을 성공적으로 완료 처리했습니다!"
                        "es" -> "【Local Engine 💡】¡Hemos completado la tarea '${matchedTask.title}'!"
                        "ja" -> "【Local Engine 💡】タスク「${matchedTask.title}」を完了にしました！"
                        "zh" -> "【Local Engine 💡】已成功将任务「${matchedTask.title}」标记为完成！"
                        else -> "【Local Engine 💡】Successfully marked task '${matchedTask.title}' as complete!"
                    }
                    return com.example.network.KanVoiceCommand(action = "COMPLETE", taskId = matchedTask.id, speechReply = reply)
                }
            }
        }

        // 3. CREATE checking
        val isAdd = when (lang) {
            "ko" -> trimmed.contains("추가") || trimmed.contains("등록") || trimmed.contains("넣어") || trimmed.contains("할일") || trimmed.contains("할 일") || trimmed.contains("등록해") || trimmed.contains("쓰기")
            "es" -> trimmed.contains("agregar") || trimmed.contains("añadir") || trimmed.contains("crear") || trimmed.contains("nueva")
            "ja" -> trimmed.contains("追加") || trimmed.contains("登録") || trimmed.contains("作成") || trimmed.contains("タスク")
            "zh" -> trimmed.contains("添加") || trimmed.contains("增加") || trimmed.contains("创建") || trimmed.contains("任务")
            else -> trimmed.contains("add") || trimmed.contains("create") || trimmed.contains("new") || trimmed.contains("todo")
        }
        
        if (isAdd || trimmed.length > 2) {
            var cleanTitle = input
            
            // Remove common command suffixes and prefixes to get the pure task text
            val removeKeywords = listOf(
                "추가해줘", "추가", "등록해줘", "등록해", "등록", "할일", "할 일", "넣어줘", "넣어", "만들어줘",
                "add ", "create ", "new ", "todo ", "add", "create", 
                "agregar ", "añadir ", "crear ", "agregar", "añadir",
                "追加してください", "追加して", "追加", "作成", "のタスク",
                "添加任务", "添加", "增加", "创建"
            )
            for (key in removeKeywords) {
                cleanTitle = cleanTitle.replace(key, "", ignoreCase = true)
            }
            cleanTitle = cleanTitle.trim().replace("^[:\\s]+|[:\\s]+$".toRegex(), "")
            
            if (cleanTitle.isNotBlank()) {
                // Categorize
                val cat = when {
                    trimmed.contains("업무") || trimmed.contains("일 ") || trimmed.contains("회사") || trimmed.contains("work") || trimmed.contains("trabajo") || trimmed.contains("仕事") || trimmed.contains("工作") -> "Work"
                    trimmed.contains("쇼핑") || trimmed.contains("사기") || trimmed.contains("마트") || trimmed.contains("buy") || trimmed.contains("shopping") || trimmed.contains("compras") || trimmed.contains("買い物") || trimmed.contains("购物") -> "Shopping"
                    trimmed.contains("생각") || trimmed.contains("아이디어") || trimmed.contains("idea") || trimmed.contains("ideas") || trimmed.contains("アイデア") || trimmed.contains("想法") -> "Ideas"
                    else -> "Personal"
                }
                
                val reply = when (lang) {
                    "ko" -> "【로컬 스마트 엔진 💡】'${cleanTitle}'($cat) 작업을 일정 목록에 추가했습니다!"
                    "es" -> "【Local Engine 💡】¡Se añadió la tarea '${cleanTitle}' en $cat!"
                    "ja" -> "【Local Engine 💡】「${cleanTitle}」（$cat）をタスクに追加しました！"
                    "zh" -> "【Local Engine 💡】已将任务「${cleanTitle}」添加到 $cat 分类中！"
                    else -> "【Local Engine 💡】Added task '${cleanTitle}' to your $cat list!"
                }
                
                return com.example.network.KanVoiceCommand(action = "CREATE", title = cleanTitle, category = cat, speechReply = reply)
            }
        }
        
        return null
    }
}

class MainViewModelFactory(private val repository: TaskRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
