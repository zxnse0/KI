package com.example.ui.locale

object Translations {
    val languages = listOf(
        LanguageItem("en", "English", "🇺🇸"),
        LanguageItem("ko", "한국어", "🇰🇷"),
        LanguageItem("es", "Español", "🇪🇸"),
        LanguageItem("ja", "日本語", "🇯🇵"),
        LanguageItem("zh", "中文", "🇨🇳")
    )

    private val translations = mapOf(
        "app_title" to mapOf(
            "en" to "KI AI Chatbot",
            "ko" to "KI AI 챗봇 어시스턴트",
            "es" to "KI AI Chatbot",
            "ja" to "KI AI チャットボット",
            "zh" to "KI AI 智能聊天机器人"
        ),
        "app_subtitle" to mapOf(
            "en" to "Intelligent task assistant",
            "ko" to "지능형 스마트 할 일 관리 비서",
            "es" to "Asistente inteligente de tareas",
            "ja" to "インテリジェントタスク管理ビサー",
            "zh" to "您的智能任务日程管家"
        ),
        "dashboard" to mapOf(
            "en" to "Dashboard",
            "ko" to "대시보드",
            "es" to "Panel",
            "ja" to "ダッシュボード",
            "zh" to "控制台"
        ),
        "tasks" to mapOf(
            "en" to "Tasks",
            "ko" to "할 일 목록",
            "es" to "Tareas",
            "ja" to "タスク",
            "zh" to "任务"
        ),
        "assistant" to mapOf(
            "en" to "Chat with KI",
            "ko" to "KI 챗봇",
            "es" to "Chat con KI",
            "ja" to "KIにチャット",
            "zh" to "与 KI 对话"
        ),
        "settings" to mapOf(
            "en" to "Settings",
            "ko" to "설정",
            "es" to "Ajustes",
            "ja" to "設定",
            "zh" to "设置"
        ),
        "tap_to_speak" to mapOf(
            "en" to "Type or Speak",
            "ko" to "대화 시작하기",
            "es" to "Hablar con KI",
            "ja" to "タップして対話",
            "zh" to "点击开始聊天"
        ),
        "listening" to mapOf(
            "en" to "Listening",
            "ko" to "듣고 있어요",
            "es" to "Escuchando",
            "ja" to "聞いています",
            "zh" to "正在倾听"
        ),
        "thinking" to mapOf(
            "en" to "wait a sec",
            "ko" to "잠시만 기다려주세요",
            "es" to "KI está pensando...",
            "ja" to "KIは考えています...",
            "zh" to "KI 正在思考..."
        ),
        "say_something" to mapOf(
            "en" to "Ask KI: \"Hey KI, add work task complete report\"",
            "ko" to "원하는 말을 입력하거나 \"식료품 사기 추가해줘\" 처럼 대화해 보세요",
            "es" to "Intenta decir \"Hey KI, añade la tarea de trabajo\"",
            "ja" to "「Hey KI、レポート作成を追加して」などと入力・発話してください",
            "zh" to "可以输入 \"Hey KI, 添加购物任务\""
        ),
        "categories_title" to mapOf(
            "en" to "Categories",
            "ko" to "카테고리 별",
            "es" to "Categorías",
            "ja" to "カテゴリ",
            "zh" to "任务类别"
        ),
        "task_uncompleted" to mapOf(
            "en" to "Pending Tasks",
            "ko" to "진행 중인 할 일",
            "es" to "Tareas pendientes",
            "ja" to "未完了タスク",
            "zh" to "未完成任务"
        ),
        "task_completed" to mapOf(
            "en" to "Completed Tasks",
            "ko" to "완료된 할 일",
            "es" to "Tareas completadas",
            "ja" to "完了済みタスク",
            "zh" to "已完成任务"
        ),
        "no_tasks" to mapOf(
            "en" to "All clean! Chat with KI to add new tasks.",
            "ko" to "할 일이 없네요! KI 챗봇에게 명령해서 추가해 보세요.",
            "es" to "¡Todo limpio! Chatea con KI para agregar tareas.",
            "ja" to "タスクはありません！KIに頼んで追加しましょう。",
            "zh" to "计划很干净！命令 KI 来添加新任务吧。"
        ),
        "voice_commands_head" to mapOf(
            "en" to "Supported Commands",
            "ko" to "대화 및 명령 가이드",
            "es" to "Comandos admitidos",
            "ja" to "対応コマンド例",
            "zh" to "支持的助手指令"
        ),
        "cmd_add" to mapOf(
            "en" to "\"Add task [title]\"",
            "ko" to "\"[할일] 추가해줘\"",
            "es" to "\"Añade la tarea [título]\"",
            "ja" to "「[タイトル]のタスクを追加して」",
            "zh" to "\"添加任务 [名称]\""
        ),
        "cmd_delete" to mapOf(
            "en" to "\"Delete task [number]\"",
            "ko" to "\"[번호]번 할일 삭제해줘\"",
            "es" to "\"Elimina la tarea [número]\"",
            "ja" to "「タスク[番号]番を削除して」",
            "zh" to "\"删除任务 [编号]\""
        ),
        "cmd_complete" to mapOf(
            "en" to "\"Complete task [number]\"",
            "ko" to "\"[번호]번 할일 완료해줘\"",
            "es" to "\"Completa la tarea [número]\"",
            "ja" to "「タスク[番号]番を完了して」",
            "zh" to "\"完成任务 [编号]\""
        ),
        "cmd_clear" to mapOf(
            "en" to "\"Clear completed tasks\"",
            "ko" to "\"완료된 할일 지워줘\"",
            "es" to "\"Limpia las completadas\"",
            "ja" to "「完了したタスクをクリアして」",
            "zh" to "\"清除已完成任务\""
        ),
        "haptic_feedback" to mapOf(
            "en" to "Haptic Feedback strength",
            "ko" to "진동 피드백 세기",
            "es" to "Fuerza de respuesta háptica",
            "ja" to "触覚（ハプティクス）の強さ",
            "zh" to "触感振动反馈强度"
        ),
        "quick_simulate" to mapOf(
            "en" to "Chat & Command Simulator",
            "ko" to "텍스트 채팅 시뮬레이터",
            "es" to "Simulador de Comando",
            "ja" to "チャット・コマンドシミュレーター",
            "zh" to "助手命令输入模拟器"
        ),
        "status_connected" to mapOf(
            "en" to "KI Online",
            "ko" to "KI 챗봇 상시 대기중",
            "es" to "KI Conectado",
            "ja" to "KI サービス中",
            "zh" to "KI 服务已连接"
        ),
        "language_setting" to mapOf(
            "en" to "System Speaking Language",
            "ko" to "챗봇 인식 및 대화 지원 언어",
            "es" to "Idioma de voz del system",
            "ja" to "システム音声・言語設定",
            "zh" to "智能语音识别与输出语言"
        ),
        "voice_trigger_note" to mapOf(
            "en" to "Trigger keyword: Say or click \"Hey KI\" to start!",
            "ko" to "호출어: \"Hey KI\" 라고 말하거나 마이크 버튼을 누르세요!",
            "es" to "Frase de activación: ¡Diga o pulse \"Hey KI\"!",
            "ja" to "起動ワード: 「Hey KI」と言うかマイクを押してください！",
            "zh" to "唤醒密码: 说出或点击 \"Hey KI\""
        ),
        "category_work" to mapOf(
            "en" to "Work", "ko" to "업무", "es" to "Trabajo", "ja" to "仕事", "zh" to "工作"
        ),
        "category_personal" to mapOf(
            "en" to "Personal", "ko" to "개인", "es" to "Personal", "ja" to "個人", "zh" to "个人"
        ),
        "category_shopping" to mapOf(
            "en" to "Shopping", "ko" to "쇼핑", "es" to "Compras", "ja" to "買い物", "zh" to "购物"
        ),
        "category_ideas" to mapOf(
            "en" to "Ideas", "ko" to "아이디어", "es" to "Ideas", "ja" to "アイデア", "zh" to "灵感"
        )
    )

    fun get(key: String, lang: String): String {
        return translations[key]?.get(lang) ?: translations[key]?.get("en") ?: key
    }
}

data class LanguageItem(
    val code: String,
    val name: String,
    val flag: String
)
