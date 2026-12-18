package jp.voicechat

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.method.LinkMovementMethod
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.text.style.UnderlineSpan
import android.text.style.URLSpan
import android.util.TypedValue
import android.view.Gravity
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.util.Locale
import kotlin.concurrent.thread

// 翻訳表: ja, en, zh-CN, zh-TW, ko, es, fr, de
private val STRINGS: Map<String, List<String>> = mapOf(
    "app_name" to listOf("ローカルLLMボイス", "Local LLM Voice", "本地LLM语音", "本機LLM語音", "로컬 LLM 보이스", "Voz LLM local", "Voix LLM locale", "Lokale LLM-Stimme"),
    "subtitle_lm" to listOf("ローカルLLMと話す ・ LM Studio直接", "Talk to a local LLM ・ LM Studio direct", "与本地LLM对话 ・ LM Studio直连", "與本機LLM對話 ・ LM Studio直連", "로컬 LLM과 대화 ・ LM Studio 직접", "Habla con un LLM local ・ LM Studio directo", "Parlez à un LLM local ・ LM Studio direct", "Mit lokalem LLM sprechen ・ LM Studio direkt"),
    "subtitle_allm" to listOf("ローカルLLMと話す ・ ALLM経由", "Talk to a local LLM ・ via ALLM", "与本地LLM对话 ・ 经ALLM", "與本機LLM對話 ・ 經ALLM", "로컬 LLM과 대화 ・ ALLM 경유", "Habla con un LLM local ・ vía ALLM", "Parlez à un LLM local ・ via ALLM", "Mit lokalem LLM sprechen ・ über ALLM"),
    "host" to listOf("ホスト（IP/ホスト名）", "Host (IP / hostname)", "主机（IP/主机名）", "主機（IP/主機名）", "호스트 (IP/호스트명)", "Host (IP / nombre)", "Hôte (IP / nom)", "Host (IP / Hostname)"),
    "port_lm" to listOf("ポート（LM Studio）", "Port (LM Studio)", "端口（LM Studio）", "連接埠（LM Studio）", "포트 (LM Studio)", "Puerto (LM Studio)", "Port (LM Studio)", "Port (LM Studio)"),
    "token_opt" to listOf("APIトークン（任意）", "API token (optional)", "API令牌（可选）", "API權杖（選填）", "API 토큰 (선택)", "Token API (opcional)", "Jeton API (facultatif)", "API-Token (optional)"),
    "model_opt" to listOf("モデル名（任意）", "Model name (optional)", "模型名（可选）", "模型名（選填）", "모델명 (선택)", "Modelo (opcional)", "Modèle (facultatif)", "Modellname (optional)"),
    "port_allm" to listOf("ポート（AnythingLLM）", "Port (AnythingLLM)", "端口（AnythingLLM）", "連接埠（AnythingLLM）", "포트 (AnythingLLM)", "Puerto (AnythingLLM)", "Port (AnythingLLM)", "Port (AnythingLLM)"),
    "apikey_allm" to listOf("APIキー（AnythingLLM）", "API key (AnythingLLM)", "API密钥（AnythingLLM）", "API金鑰（AnythingLLM）", "API 키 (AnythingLLM)", "Clave API (AnythingLLM)", "Clé API (AnythingLLM)", "API-Schlüssel (AnythingLLM)"),
    "ws_slug" to listOf("ワークスペースslug", "Workspace slug", "工作区slug", "工作區slug", "워크스페이스 slug", "Slug del espacio", "Slug de l'espace", "Workspace-Slug"),
    "sys_prompt_opt" to listOf("システムプロンプト（任意）", "System prompt (optional)", "系统提示（可选）", "系統提示（選填）", "시스템 프롬프트 (선택)", "Prompt del sistema (opcional)", "Prompt système (facultatif)", "System-Prompt (optional)"),
    "lm_direct" to listOf("LM Studio直接", "LM Studio direct", "LM Studio直连", "LM Studio直連", "LM Studio 직접", "LM Studio directo", "LM Studio direct", "LM Studio direkt"),
    "allm_via" to listOf("ALLM経由", "Via ALLM", "经ALLM", "經ALLM", "ALLM 경유", "Vía ALLM", "Via ALLM", "Über ALLM"),
    "lm_settings" to listOf("LM Studio直接の設定", "LM Studio direct settings", "LM Studio直连设置", "LM Studio直連設定", "LM Studio 직접 설정", "Ajustes LM Studio directo", "Réglages LM Studio direct", "LM Studio direkt: Einstellungen"),
    "allm_settings" to listOf("ALLM経由の設定", "Via ALLM settings", "经ALLM设置", "經ALLM設定", "ALLM 경유 설정", "Ajustes vía ALLM", "Réglages via ALLM", "Über ALLM: Einstellungen"),
    "model_select" to listOf("モデル選択", "Select model", "选择模型", "選擇模型", "모델 선택", "Elegir modelo", "Choisir le modèle", "Modell wählen"),
    "qr_link" to listOf("QR連携", "QR link", "QR关联", "QR連結", "QR 연동", "Enlace QR", "Liaison QR", "QR-Verknüpfung"),
    "apikey" to listOf("APIキー", "API key", "API密钥", "API金鑰", "API 키", "Clave API", "Clé API", "API-Schlüssel"),
    "qr_settings" to listOf("QR連携の設定", "QR link settings", "QR关联设置", "QR連結設定", "QR 연동 설정", "Ajustes de enlace QR", "Réglages liaison QR", "QR-Verknüpfung: Einstellungen"),
    "apikey_settings" to listOf("APIキーの設定", "API key settings", "API密钥设置", "API金鑰設定", "API 키 설정", "Ajustes de clave API", "Réglages clé API", "API-Schlüssel: Einstellungen"),
    "qr_connect" to listOf("QRコードで連携", "Link with QR code", "用QR码关联", "用QR碼連結", "QR 코드로 연동", "Vincular con QR", "Lier par QR", "Per QR verknüpfen"),
    "ws_select" to listOf("ワークスペース選択", "Select workspace", "选择工作区", "選擇工作區", "워크스페이스 선택", "Elegir espacio", "Choisir l'espace", "Workspace wählen"),
    "qr_unlink" to listOf("QR連携を解除", "Unlink QR", "解除QR关联", "解除QR連結", "QR 연동 해제", "Desvincular QR", "Délier le QR", "QR-Verknüpfung lösen"),
    "agent_send" to listOf("エージェントとして送る（@agent）", "Send as agent (@agent)", "作为代理发送 (@agent)", "作為代理傳送 (@agent)", "에이전트로 전송 (@agent)", "Enviar como agente (@agent)", "Envoyer comme agent (@agent)", "Als Agent senden (@agent)"),
    "agent_send_short" to listOf("@agentとして送る", "Send as @agent", "作为@agent发送", "作為@agent傳送", "@agent로 전송", "Enviar como @agent", "Envoyer comme @agent", "Als @agent senden"),
    "common_dest" to listOf("共通の設定（接続先）", "Common settings (destination)", "通用设置（连接目标）", "通用設定（連線目標）", "공통 설정 (연결 대상)", "Ajustes comunes (destino)", "Réglages communs (destination)", "Allgemein (Ziel)"),
    "save_settings" to listOf("設定を保存", "Save settings", "保存设置", "儲存設定", "설정 저장", "Guardar ajustes", "Enregistrer", "Einstellungen speichern"),
    "saved" to listOf("設定を保存しました", "Settings saved", "设置已保存", "設定已儲存", "설정을 저장했습니다", "Ajustes guardados", "Réglages enregistrés", "Einstellungen gespeichert"),
    "common" to listOf("共通の設定", "Common settings", "通用设置", "通用設定", "공통 설정", "Ajustes comunes", "Réglages communs", "Allgemeine Einstellungen"),
    "sys_voice" to listOf("システムプロンプトを音声入力", "Voice input for system prompt", "语音输入系统提示", "語音輸入系統提示", "시스템 프롬프트 음성 입력", "Dictar prompt del sistema", "Dicter le prompt système", "System-Prompt diktieren"),
    "speech_rate" to listOf("読み上げ速度", "Speech rate", "朗读速度", "朗讀速度", "읽기 속도", "Velocidad de lectura", "Vitesse de lecture", "Vorlesegeschwindigkeit"),
    "auto_send" to listOf("音声認識後すぐ送信する", "Send right after recognition", "识别后立即发送", "辨識後立即傳送", "음성 인식 후 바로 전송", "Enviar tras reconocer", "Envoyer après reconnaissance", "Nach Erkennung sofort senden"),
    "voice_status" to listOf("状態を音声で知らせる", "Announce status by voice", "用语音通知状态", "用語音通知狀態", "상태를 음성으로 알리기", "Anunciar estado por voz", "Annoncer l'état par voix", "Status per Stimme melden"),
    "offline_checking" to listOf("音声認識：確認中　読み上げ：確認中", "Recognition: checking  Speech: checking", "识别：确认中 朗读：确认中", "辨識：確認中 朗讀：確認中", "음성 인식: 확인 중  읽기: 확인 중", "Reconocimiento: comprobando  Voz: comprobando", "Reconnaissance : vérification  Voix : vérification", "Erkennung: Prüfung  Stimme: Prüfung"),
    "conn_test" to listOf("接続テスト", "Connection test", "连接测试", "連線測試", "연결 테스트", "Probar conexión", "Tester la connexion", "Verbindung testen"),
    "license" to listOf("ライセンス表記", "Licenses", "许可说明", "授權說明", "라이선스 표기", "Licencias", "Licences", "Lizenzen"),
    "settings" to listOf("設定", "Settings", "设置", "設定", "설정", "Ajustes", "Réglages", "Einstellungen"),
    "prompt_hint" to listOf("プロンプトを入力", "Enter a prompt", "输入提示", "輸入提示", "프롬프트 입력", "Escribe un prompt", "Saisissez un prompt", "Prompt eingeben"),
    "send" to listOf("送信", "Send", "发送", "傳送", "전송", "Enviar", "Envoyer", "Senden"),
    "history" to listOf("指示文履歴", "Prompt history", "提示历史", "提示歷史", "지시문 기록", "Historial", "Historique", "Verlauf"),
    "speak" to listOf("話す", "Speak", "说话", "說話", "말하기", "Hablar", "Parler", "Sprechen"),
    "listening" to listOf("聞いています", "Listening", "正在聆听", "正在聆聽", "듣고 있습니다", "Escuchando", "Écoute en cours", "Höre zu"),
    "attach_image" to listOf("画像を添付", "Attach image", "附加图片", "附加圖片", "이미지 첨부", "Adjuntar imagen", "Joindre une image", "Bild anhängen"),
    "stop_speech" to listOf("読み上げ停止", "Stop speech", "停止朗读", "停止朗讀", "읽기 중지", "Detener voz", "Arrêter", "Stopp"),
    "clear" to listOf("表示クリア", "Clear", "清除显示", "清除顯示", "표시 지우기", "Limpiar", "Effacer", "Löschen"),
    "cleared" to listOf("表示を消しました（指示文履歴・サーバー側の履歴は残ります）", "Display cleared (history is kept)", "已清除显示（历史保留）", "已清除顯示（歷史保留）", "표시를 지웠습니다 (기록은 유지)", "Pantalla borrada (historial conservado)", "Affichage effacé (historique conservé)", "Anzeige gelöscht (Verlauf bleibt)"),
    "close" to listOf("閉じる", "Close", "关闭", "關閉", "닫기", "Cerrar", "Fermer", "Schließen"),
    "cancel" to listOf("キャンセル", "Cancel", "取消", "取消", "취소", "Cancelar", "Annuler", "Abbrechen"),
    "delete" to listOf("削除", "Delete", "删除", "刪除", "삭제", "Eliminar", "Supprimer", "Löschen"),
    "checking" to listOf("確認中", "Checking", "确认中", "確認中", "확인 중", "Comprobando", "Vérification", "Prüfung"),
    "offline_ok" to listOf("オフライン可", "Offline OK", "可离线", "可離線", "오프라인 가능", "Sin conexión: sí", "Hors ligne : oui", "Offline: ja"),
    "offline_ng" to listOf("オフライン不可", "Offline unavailable", "不可离线", "不可離線", "오프라인 불가", "Sin conexión: no", "Hors ligne : non", "Offline: nein"),
    "unknown" to listOf("確認できません", "Unknown", "无法确认", "無法確認", "확인할 수 없음", "Desconocido", "Inconnu", "Unbekannt"),
    "offline_line" to listOf("音声認識：%s　読み上げ：%s", "Recognition: %s  Speech: %s", "识别：%s 朗读：%s", "辨識：%s 朗讀：%s", "음성 인식: %s  읽기: %s", "Reconocimiento: %s  Voz: %s", "Reconnaissance : %s  Voix : %s", "Erkennung: %s  Stimme: %s"),
    "tts_no_data" to listOf("音声合成データがありません", "No speech synthesis data", "没有语音合成数据", "沒有語音合成資料", "음성 합성 데이터가 없습니다", "Sin datos de voz", "Aucune donnée vocale", "Keine Sprachdaten"),
    "tts_init_fail" to listOf("音声合成を初期化できませんでした", "Could not initialize speech synthesis", "无法初始化语音合成", "無法初始化語音合成", "음성 합성을 초기화할 수 없습니다", "No se pudo iniciar la voz", "Échec d'initialisation vocale", "Sprachsynthese fehlgeschlagen"),
    "listening_status" to listOf("聞いています…（話すボタンのタップで終了）", "Listening… (tap mic to stop)", "正在聆听…（点麦克风结束）", "正在聆聽…（點麥克風結束）", "듣고 있습니다… (마이크를 눌러 종료)", "Escuchando… (toca el micrófono para parar)", "Écoute… (touchez le micro pour arrêter)", "Höre zu… (Mikrofon tippen zum Stoppen)"),
    "recognizing" to listOf("認識中…", "Recognizing…", "识别中…", "辨識中…", "인식 중…", "Reconociendo…", "Reconnaissance…", "Erkenne…"),
    "mic_perm" to listOf("マイクの許可が必要です", "Microphone permission is required", "需要麦克风权限", "需要麥克風權限", "마이크 권한이 필요합니다", "Se requiere permiso de micrófono", "Autorisation micro requise", "Mikrofonberechtigung nötig"),
    "recog_unavail" to listOf("音声認識が使えません", "Speech recognition unavailable", "语音识别不可用", "語音辨識不可用", "음성 인식을 사용할 수 없습니다", "Reconocimiento no disponible", "Reconnaissance vocale indisponible", "Spracherkennung nicht verfügbar"),
    "recog_done_send" to listOf("認識終了。送信します", "Recognition done. Sending", "识别结束。正在发送", "辨識結束。正在傳送", "인식 종료. 전송합니다", "Reconocido. Enviando", "Reconnu. Envoi", "Erkannt. Sende"),
    "recog_done_input" to listOf("認識終了。入力欄に追加しました。確認して送信してください", "Recognition done. Added to input; check and send", "识别结束。已加入输入框，请确认后发送", "辨識結束。已加入輸入框，請確認後傳送", "인식 종료. 입력란에 추가했습니다. 확인 후 전송하세요", "Reconocido. Añadido; revisa y envía", "Reconnu. Ajouté ; vérifiez et envoyez", "Erkannt. Eingefügt; prüfen und senden"),
    "recog_done_sys" to listOf("認識終了。システムプロンプトに追加しました", "Recognition done. Added to system prompt", "识别结束。已加入系统提示", "辨識結束。已加入系統提示", "인식 종료. 시스템 프롬프트에 추가했습니다", "Reconocido. Añadido al prompt del sistema", "Reconnu. Ajouté au prompt système", "Erkannt. Zum System-Prompt hinzugefügt"),
    "recog_none" to listOf("認識終了。聞き取れませんでした", "Recognition done. Nothing heard", "识别结束。未听清", "辨識結束。未聽清", "인식 종료. 듣지 못했습니다", "Reconocimiento terminado. No se oyó nada", "Reconnaissance terminée. Rien entendu", "Erkennung beendet. Nichts gehört"),
    "thread_select" to listOf("スレッド選択", "Select thread", "选择线程", "選擇討論串", "스레드 선택", "Elegir hilo", "Choisir le fil", "Thread wählen"),
    "default_thread" to listOf("既定スレッド", "Default thread", "默认线程", "預設討論串", "기본 스레드", "Hilo predeterminado", "Fil par défaut", "Standard-Thread"),
    "new_thread" to listOf("＋ 新規スレッド", "+ New thread", "＋ 新线程", "＋ 新討論串", "＋ 새 스레드", "+ Nuevo hilo", "+ Nouveau fil", "+ Neuer Thread"),
    "thinking" to listOf("考え中…", "Thinking…", "思考中…", "思考中…", "생각 중…", "Pensando…", "Réflexion…", "Denke nach…"),
    "sent_wait" to listOf("送信しました。応答を待っています", "Sent. Waiting for a reply", "已发送。等待回复", "已傳送。等待回覆", "전송했습니다. 응답을 기다리고 있습니다", "Enviado. Esperando respuesta", "Envoyé. En attente de réponse", "Gesendet. Warte auf Antwort"),
    "still_wait" to listOf("まだ応答を待っています", "Still waiting for a reply", "仍在等待回复", "仍在等待回覆", "아직 응답을 기다리고 있습니다", "Aún esperando respuesta", "Toujours en attente", "Warte noch auf Antwort"),
    "error_occurred" to listOf("エラーが発生しました", "An error occurred", "发生错误", "發生錯誤", "오류가 발생했습니다", "Ocurrió un error", "Une erreur s'est produite", "Ein Fehler ist aufgetreten"),
    "fetching" to listOf("取得中…", "Loading…", "获取中…", "取得中…", "가져오는 중…", "Cargando…", "Chargement…", "Lade…"),
    "vision" to listOf("（画像対応）", " (vision)", "（支持图片）", "（支援圖片）", " (이미지 지원)", " (visión)", " (vision)", " (Vision)"),
    "camera" to listOf("カメラで撮る", "Take photo", "拍照", "拍照", "사진 찍기", "Hacer foto", "Prendre une photo", "Foto aufnehmen"),
    "choose_photo" to listOf("写真を選ぶ", "Choose photo", "选择照片", "選擇照片", "사진 선택", "Elegir foto", "Choisir une photo", "Foto wählen"),
    "remove_attach" to listOf("添付を取り消す", "Remove attachment", "取消附件", "取消附件", "첨부 취소", "Quitar adjunto", "Retirer la pièce jointe", "Anhang entfernen"),
    "attached" to listOf("画像を添付しました。プロンプトを入れて送信してください", "Image attached. Enter a prompt and send", "已附加图片。输入提示后发送", "已附加圖片。輸入提示後傳送", "이미지를 첨부했습니다. 프롬프트를 입력해 전송하세요", "Imagen adjunta. Escribe y envía", "Image jointe. Saisissez et envoyez", "Bild angehängt. Prompt eingeben und senden"),
    "attach_cancelled" to listOf("画像の添付を取り消しました", "Attachment removed", "已取消附件", "已取消附件", "첨부를 취소했습니다", "Adjunto eliminado", "Pièce jointe retirée", "Anhang entfernt"),
    "image_attached_cd" to listOf("画像添付中", "Image attached", "图片已附加", "圖片已附加", "이미지 첨부 중", "Imagen adjunta", "Image jointe", "Bild angehängt"),
    "you" to listOf("あなた", "You", "你", "你", "당신", "Tú", "Vous", "Du"),
    "enter_host" to listOf("設定でホストを入力してください", "Enter a host in settings", "请在设置中输入主机", "請在設定中輸入主機", "설정에서 호스트를 입력하세요", "Introduce un host en ajustes", "Saisissez un hôte dans les réglages", "Host in den Einstellungen eingeben"),
    "enter_slug" to listOf("設定でワークスペースslugを入力してください", "Enter a workspace slug in settings", "请在设置中输入工作区slug", "請在設定中輸入工作區slug", "설정에서 워크스페이스 slug를 입력하세요", "Introduce el slug en ajustes", "Saisissez le slug dans les réglages", "Workspace-Slug in den Einstellungen eingeben"),
    "qr_first" to listOf("先にQRコードで連携してください", "Link with a QR code first", "请先用QR码关联", "請先用QR碼連結", "먼저 QR 코드로 연동하세요", "Vincula primero con QR", "Liez d'abord par QR", "Zuerst per QR verknüpfen"),
    "ws_first" to listOf("先にワークスペースを選択してください", "Select a workspace first", "请先选择工作区", "請先選擇工作區", "먼저 워크스페이스를 선택하세요", "Elige primero un espacio", "Choisissez d'abord un espace", "Zuerst Workspace wählen"),
    "rate_x" to listOf("%s倍", "%sx", "%s倍", "%s倍", "%s배", "%sx", "%sx", "%sx"),
    "tts_no_data_lang" to listOf("日本語の音声合成データがありません", "No speech synthesis data for this language", "没有此语言的语音合成数据", "沒有此語言的語音合成資料", "이 언어의 음성 합성 데이터가 없습니다", "Sin datos de voz para este idioma", "Aucune donnée vocale pour cette langue", "Keine Sprachdaten für diese Sprache"),
    "license_unread" to listOf("ライセンス文を読み取れませんでした", "Could not read the license text", "无法读取许可文本", "無法讀取授權文本", "라이선스 문서를 읽을 수 없습니다", "No se pudo leer la licencia", "Impossible de lire la licence", "Lizenztext konnte nicht gelesen werden"),
    "license_intro" to listOf("このアプリはQRコード読み取りに次のOSSを使用しています。\n\n", "This app uses the following open-source software for QR code reading.\n\n", "本应用使用以下开源软件读取QR码。\n\n", "本應用使用以下開放原始碼軟體讀取QR碼。\n\n", "이 앱은 QR 코드 읽기에 다음 오픈소스를 사용합니다.\n\n", "Esta app usa el siguiente software libre para leer códigos QR.\n\n", "Cette application utilise le logiciel libre suivant pour lire les QR codes.\n\n", "Diese App nutzt die folgende Open-Source-Software zum Lesen von QR-Codes.\n\n"),
    "image_alt" to listOf("画像", "Image", "图片", "圖片", "이미지", "Imagen", "Image", "Bild"),
    "recog_stopping" to listOf("認識を終了しています…", "Stopping recognition…", "正在结束识别…", "正在結束辨識…", "인식을 종료하고 있습니다…", "Deteniendo el reconocimiento…", "Arrêt de la reconnaissance…", "Erkennung wird beendet…"),
    "recog_restarting" to listOf("認識を再開しています…", "Restarting recognition…", "正在重新开始识别…", "正在重新開始辨識…", "인식을 다시 시작하고 있습니다…", "Reiniciando el reconocimiento…", "Redémarrage de la reconnaissance…", "Erkennung wird neu gestartet…"),
    "recog_lang_unavail" to listOf("認識終了。オフライン認識が使えない可能性があります（コード %s）", "Recognition ended. Offline recognition may be unavailable (code %s)", "识别结束。离线识别可能不可用（代码 %s）", "辨識結束。離線辨識可能不可用（代碼 %s）", "인식 종료. 오프라인 인식을 사용할 수 없을 수 있습니다 (코드 %s)", "Reconocimiento terminado. El modo sin conexión puede no estar disponible (código %s)", "Reconnaissance terminée. Le mode hors ligne est peut-être indisponible (code %s)", "Erkennung beendet. Offline-Erkennung ist möglicherweise nicht verfügbar (Code %s)"),
    "recog_error_code" to listOf("認識終了（エラー コード %s）", "Recognition ended (error code %s)", "识别结束（错误代码 %s）", "辨識結束（錯誤代碼 %s）", "인식 종료 (오류 코드 %s)", "Reconocimiento terminado (error %s)", "Reconnaissance terminée (erreur %s)", "Erkennung beendet (Fehlercode %s)"),
    "invalid_host" to listOf("ホストが不正です: %s", "Invalid host: %s", "主机无效：%s", "主機無效：%s", "호스트가 올바르지 않습니다: %s", "Host no válido: %s", "Hôte invalide : %s", "Ungültiger Host: %s"),
    "invalid_header" to listOf("ヘッダーが不正です", "Invalid header", "标头无效", "標頭無效", "헤더가 올바르지 않습니다", "Encabezado no válido", "En-tête invalide", "Ungültiger Header"),
    "http_unparseable" to listOf("HTTP応答を解釈できません: %s", "Could not parse HTTP response: %s", "无法解析HTTP响应：%s", "無法解析HTTP回應：%s", "HTTP 응답을 해석할 수 없습니다: %s", "No se pudo interpretar la respuesta HTTP: %s", "Réponse HTTP illisible : %s", "HTTP-Antwort nicht lesbar: %s"),
    "server_error" to listOf("サーバーエラー %s: %s", "Server error %s: %s", "服务器错误 %s：%s", "伺服器錯誤 %s：%s", "서버 오류 %s: %s", "Error del servidor %s: %s", "Erreur serveur %s : %s", "Serverfehler %s: %s"),
    "server_error_code" to listOf("サーバーエラー %s", "Server error %s", "服务器错误 %s", "伺服器錯誤 %s", "서버 오류 %s", "Error del servidor %s", "Erreur serveur %s", "Serverfehler %s"),
    "ws_not_found" to listOf("ワークスペース「%s」が見つかりませんでした。設定のワークスペースslugを確認してください", "Workspace \"%s\" was not found. Check the workspace slug in settings", "未找到工作区“%s”。请检查设置中的工作区slug", "未找到工作區「%s」。請檢查設定中的工作區slug", "워크스페이스 \"%s\"을(를) 찾을 수 없습니다. 설정의 slug를 확인하세요", "No se encontró el espacio \"%s\". Revisa el slug en ajustes", "Espace « %s » introuvable. Vérifiez le slug dans les réglages", "Workspace \"%s\" nicht gefunden. Slug in den Einstellungen prüfen"),
    "thread_selected" to listOf("スレッド選択: %s", "Thread selected: %s", "已选择线程：%s", "已選擇討論串：%s", "스레드 선택: %s", "Hilo seleccionado: %s", "Fil sélectionné : %s", "Thread gewählt: %s"),
    "thread_allm_only" to listOf("スレッド選択はALLM経由のときだけ使えます", "Thread selection is only available via ALLM", "线程选择仅在经ALLM时可用", "討論串選擇僅在經ALLM時可用", "스레드 선택은 ALLM 경유 시에만 사용할 수 있습니다", "La selección de hilo solo está disponible vía ALLM", "La sélection de fil n'est disponible que via ALLM", "Thread-Auswahl nur über ALLM verfügbar"),
    "thread_list_loading" to listOf("スレッド一覧を取得中…", "Loading threads…", "正在获取线程列表…", "正在取得討論串清單…", "스레드 목록을 가져오는 중…", "Cargando hilos…", "Chargement des fils…", "Threads werden geladen…"),
    "thread_list_fail" to listOf("スレッド一覧の取得に失敗しました。%s", "Failed to load threads. %s", "获取线程列表失败。%s", "取得討論串清單失敗。%s", "스레드 목록을 가져오지 못했습니다. %s", "No se pudieron cargar los hilos. %s", "Échec du chargement des fils. %s", "Threads konnten nicht geladen werden. %s"),
    "thread_selected_longpress" to listOf("スレッド選択（長押しで削除）: %s", "Thread selected (long-press to delete): %s", "已选择线程（长按删除）：%s", "已選擇討論串（長按刪除）：%s", "스레드 선택 (길게 눌러 삭제): %s", "Hilo seleccionado (mantén pulsado para eliminar): %s", "Fil sélectionné (appui long pour supprimer) : %s", "Thread gewählt (lange drücken zum Löschen): %s"),
    "thread_delete_title" to listOf("スレッドを削除", "Delete thread", "删除线程", "刪除討論串", "스레드 삭제", "Eliminar hilo", "Supprimer le fil", "Thread löschen"),
    "thread_delete_msg" to listOf("「%s」とその会話履歴を削除します。元に戻せません。", "Delete \"%s\" and its conversation history. This cannot be undone.", "删除“%s”及其对话历史。无法恢复。", "刪除「%s」及其對話歷史。無法復原。", "\"%s\"와 그 대화 기록을 삭제합니다. 되돌릴 수 없습니다.", "Eliminar \"%s\" y su historial. No se puede deshacer.", "Supprimer « %s » et son historique. Irréversible.", "\"%s\" und Verlauf löschen. Nicht rückgängig machbar."),
    "thread_deleting" to listOf("スレッドを削除中…", "Deleting thread…", "正在删除线程…", "正在刪除討論串…", "스레드를 삭제하는 중…", "Eliminando hilo…", "Suppression du fil…", "Thread wird gelöscht…"),
    "thread_delete_need_key" to listOf("削除にはAPIキーが必要です。設定にAPIキーを入れるか、PC側で削除してください", "An API key is required to delete. Enter one in settings or delete on the PC", "删除需要API密钥。请在设置中输入，或在PC上删除", "刪除需要API金鑰。請在設定中輸入，或在PC上刪除", "삭제에는 API 키가 필요합니다. 설정에 입력하거나 PC에서 삭제하세요", "Se requiere una clave API para eliminar. Introdúcela en ajustes o elimina en el PC", "Une clé API est requise pour supprimer. Saisissez-la dans les réglages ou supprimez sur le PC", "Zum Löschen ist ein API-Schlüssel nötig. In den Einstellungen eingeben oder am PC löschen"),
    "thread_deleted" to listOf("スレッド「%s」を削除しました", "Deleted thread \"%s\"", "已删除线程“%s”", "已刪除討論串「%s」", "스레드 \"%s\"을(를) 삭제했습니다", "Hilo \"%s\" eliminado", "Fil « %s » supprimé", "Thread \"%s\" gelöscht"),
    "thread_delete_fail" to listOf("スレッドの削除に失敗しました（%s）。設定にAPIキーを入れるか、PC側で削除してください", "Failed to delete thread (%s). Enter an API key in settings or delete on the PC", "删除线程失败（%s）。请在设置中输入API密钥，或在PC上删除", "刪除討論串失敗（%s）。請在設定中輸入API金鑰，或在PC上刪除", "스레드 삭제에 실패했습니다 (%s). 설정에 API 키를 입력하거나 PC에서 삭제하세요", "No se pudo eliminar el hilo (%s). Introduce una clave API o elimina en el PC", "Échec de suppression du fil (%s). Saisissez une clé API ou supprimez sur le PC", "Thread konnte nicht gelöscht werden (%s). API-Schlüssel eingeben oder am PC löschen"),
    "new_thread_creating" to listOf("新規スレッドを作成中…", "Creating a new thread…", "正在创建新线程…", "正在建立新討論串…", "새 스레드를 만드는 중…", "Creando un hilo nuevo…", "Création d'un nouveau fil…", "Neuer Thread wird erstellt…"),
    "new_thread_unread" to listOf("作成応答からスレッドを読み取れませんでした: %s", "Could not read the thread from the response: %s", "无法从响应中读取线程：%s", "無法從回應中讀取討論串：%s", "응답에서 스레드를 읽을 수 없습니다: %s", "No se pudo leer el hilo de la respuesta: %s", "Fil illisible dans la réponse : %s", "Thread aus Antwort nicht lesbar: %s"),
    "new_thread_fail" to listOf("新規スレッドの作成に失敗しました。%s", "Failed to create a new thread. %s", "创建新线程失败。%s", "建立新討論串失敗。%s", "새 스레드 생성에 실패했습니다. %s", "No se pudo crear el hilo. %s", "Échec de création du fil. %s", "Neuer Thread konnte nicht erstellt werden. %s"),
    "qr_status_none" to listOf("QR連携: 未連携", "QR link: not linked", "QR关联：未关联", "QR連結：未連結", "QR 연동: 연동 안 됨", "Enlace QR: no vinculado", "Liaison QR : non lié", "QR-Verknüpfung: nicht verknüpft"),
    "qr_status_no_ws" to listOf("QR連携: %s（ワークスペース未選択）", "QR link: %s (no workspace selected)", "QR关联：%s（未选择工作区）", "QR連結：%s（未選擇工作區）", "QR 연동: %s (워크스페이스 미선택)", "Enlace QR: %s (sin espacio elegido)", "Liaison QR : %s (aucun espace choisi)", "QR-Verknüpfung: %s (kein Workspace gewählt)"),
    "qr_status_ws" to listOf("QR連携: %s / %s", "QR link: %s / %s", "QR关联：%s / %s", "QR連結：%s / %s", "QR 연동: %s / %s", "Enlace QR: %s / %s", "Liaison QR : %s / %s", "QR-Verknüpfung: %s / %s"),
    "camera_perm_qr" to listOf("QRコード読み取りにはカメラの許可が必要です", "Camera permission is required to read QR codes", "读取QR码需要相机权限", "讀取QR碼需要相機權限", "QR 코드 읽기에는 카메라 권한이 필요합니다", "Se requiere permiso de cámara para leer QR", "Autorisation caméra requise pour lire les QR", "Kameraberechtigung zum QR-Lesen nötig"),
    "qr_scan_prompt" to listOf("QRコードを読み取ってください", "Scan the QR code", "请扫描QR码", "請掃描QR碼", "QR 코드를 읽어 주세요", "Escanea el código QR", "Scannez le QR code", "QR-Code scannen"),
    "camera_denied_qr" to listOf("カメラが許可されなかったため、QRコードを読み取れません", "Camera was not permitted, so QR codes cannot be read", "相机未获许可，无法读取QR码", "相機未獲許可，無法讀取QR碼", "카메라가 허용되지 않아 QR 코드를 읽을 수 없습니다", "Sin permiso de cámara no se puede leer el QR", "Sans autorisation caméra, lecture QR impossible", "Ohne Kameraberechtigung kein QR-Lesen möglich"),
    "image_attach_cancelled" to listOf("画像の添付をキャンセルしました", "Image attachment cancelled", "已取消附加图片", "已取消附加圖片", "이미지 첨부를 취소했습니다", "Adjunto de imagen cancelado", "Pièce jointe annulée", "Bildanhang abgebrochen"),
    "image_load_fail" to listOf("画像を読み込めませんでした", "Could not load the image", "无法加载图片", "無法載入圖片", "이미지를 불러올 수 없습니다", "No se pudo cargar la imagen", "Impossible de charger l'image", "Bild konnte nicht geladen werden"),
    "image_load_fail_e" to listOf("画像を読み込めませんでした: %s", "Could not load the image: %s", "无法加载图片：%s", "無法載入圖片：%s", "이미지를 불러올 수 없습니다: %s", "No se pudo cargar la imagen: %s", "Impossible de charger l'image : %s", "Bild konnte nicht geladen werden: %s"),
    "qr_scan_cancelled" to listOf("QRコード読み取りをキャンセルしました", "QR code reading cancelled", "已取消读取QR码", "已取消讀取QR碼", "QR 코드 읽기를 취소했습니다", "Lectura QR cancelada", "Lecture QR annulée", "QR-Lesen abgebrochen"),
    "qr_not_allm" to listOf("AnythingLLMの連携用QRコードではありませんでした", "That was not an AnythingLLM link QR code", "这不是AnythingLLM关联用QR码", "這不是AnythingLLM連結用QR碼", "AnythingLLM 연동용 QR 코드가 아닙니다", "No era un QR de enlace de AnythingLLM", "Ce n'était pas un QR de liaison AnythingLLM", "Kein AnythingLLM-Verknüpfungs-QR-Code"),
    "qr_localhost" to listOf("localhostのQRコードはスマホから使えません。PCではIPアドレスでAnythingLLMを開いてQRコードを表示してください", "A localhost QR code cannot be used from a phone. Open AnythingLLM on the PC by IP address and show the QR code", "localhost的QR码无法从手机使用。请在PC上用IP地址打开AnythingLLM并显示QR码", "localhost的QR碼無法從手機使用。請在PC上用IP位址開啟AnythingLLM並顯示QR碼", "localhost QR 코드는 스마트폰에서 사용할 수 없습니다. PC에서 IP 주소로 AnythingLLM을 열어 QR 코드를 표시하세요", "Un QR localhost no sirve desde el móvil. Abre AnythingLLM en el PC por IP y muestra el QR", "Un QR localhost est inutilisable depuis un téléphone. Ouvrez AnythingLLM sur le PC par IP et affichez le QR", "Localhost-QR geht vom Handy nicht. AnythingLLM am PC per IP öffnen und QR anzeigen"),
    "qr_register_msg" to listOf("接続先: %s\nこのAnythingLLMへ端末登録します。登録後、PC側で承認してください。", "Destination: %s\nRegister this device with this AnythingLLM. After registering, approve it on the PC.", "连接目标：%s\n将此设备注册到此AnythingLLM。注册后请在PC上批准。", "連線目標：%s\n將此裝置註冊到此AnythingLLM。註冊後請在PC上核准。", "연결 대상: %s\n이 AnythingLLM에 기기를 등록합니다. 등록 후 PC에서 승인하세요.", "Destino: %s\nRegistrar este dispositivo en este AnythingLLM. Después apruébalo en el PC.", "Destination : %s\nEnregistrer cet appareil sur cet AnythingLLM. Approuvez ensuite sur le PC.", "Ziel: %s\nDieses Gerät bei diesem AnythingLLM registrieren. Danach am PC genehmigen."),
    "qr_register_btn" to listOf("登録する", "Register", "注册", "註冊", "등록", "Registrar", "Enregistrer", "Registrieren"),
    "qr_registering" to listOf("端末を登録しています…", "Registering device…", "正在注册设备…", "正在註冊裝置…", "기기를 등록하고 있습니다…", "Registrando dispositivo…", "Enregistrement de l'appareil…", "Gerät wird registriert…"),
    "qr_token_unread" to listOf("登録応答から端末トークンを読み取れませんでした: %s", "Could not read the device token from the response: %s", "无法从注册响应中读取设备令牌：%s", "無法從註冊回應中讀取裝置權杖：%s", "등록 응답에서 기기 토큰을 읽을 수 없습니다: %s", "No se pudo leer el token del dispositivo: %s", "Jeton d'appareil illisible dans la réponse : %s", "Geräte-Token aus Antwort nicht lesbar: %s"),
    "qr_registered_approve" to listOf("登録しました。PC側で「Approve Access」を押してください", "Registered. Press \"Approve Access\" on the PC", "已注册。请在PC上点击“Approve Access”", "已註冊。請在PC上點選「Approve Access」", "등록했습니다. PC에서 \"Approve Access\"를 누르세요", "Registrado. Pulsa \"Approve Access\" en el PC", "Enregistré. Cliquez sur « Approve Access » sur le PC", "Registriert. Am PC \"Approve Access\" drücken"),
    "qr_register_fail" to listOf("端末登録に失敗しました。%s\nQRコードは一度だけ使えるため、PC側で新しいQRコードを表示して読み取り直してください", "Device registration failed. %s\nQR codes are single-use; show a new one on the PC and scan again", "设备注册失败。%s\nQR码只能用一次，请在PC上显示新QR码并重新扫描", "裝置註冊失敗。%s\nQR碼只能用一次，請在PC上顯示新QR碼並重新掃描", "기기 등록에 실패했습니다. %s\nQR 코드는 한 번만 사용할 수 있으니 PC에서 새 QR 코드를 표시해 다시 읽으세요", "Registro fallido. %s\nEl QR es de un solo uso; muestra uno nuevo en el PC y escanea de nuevo", "Échec d'enregistrement. %s\nLe QR est à usage unique ; affichez-en un nouveau sur le PC et rescanez", "Registrierung fehlgeschlagen. %s\nQR-Codes sind einmalig; am PC neuen anzeigen und erneut scannen"),
    "qr_approved_no_ws" to listOf("承認されましたが、ワークスペースがありませんでした", "Approved, but there were no workspaces", "已批准，但没有工作区", "已核准，但沒有工作區", "승인되었지만 워크스페이스가 없습니다", "Aprobado, pero no había espacios", "Approuvé, mais aucun espace", "Genehmigt, aber keine Workspaces"),
    "qr_done_ws" to listOf("QR連携が完了しました。ワークスペース: %s", "QR link complete. Workspace: %s", "QR关联完成。工作区：%s", "QR連結完成。工作區：%s", "QR 연동이 완료되었습니다. 워크스페이스: %s", "Enlace QR completo. Espacio: %s", "Liaison QR terminée. Espace : %s", "QR-Verknüpfung fertig. Workspace: %s"),
    "qr_approved_choose" to listOf("承認されました。ワークスペースを選んでください", "Approved. Choose a workspace", "已批准。请选择工作区", "已核准。請選擇工作區", "승인되었습니다. 워크스페이스를 선택하세요", "Aprobado. Elige un espacio", "Approuvé. Choisissez un espace", "Genehmigt. Workspace wählen"),
    "qr_device_not_found" to listOf("端末登録が見つかりません。QRコードを読み取り直してください", "Device registration not found. Scan the QR code again", "未找到设备注册。请重新扫描QR码", "未找到裝置註冊。請重新掃描QR碼", "기기 등록을 찾을 수 없습니다. QR 코드를 다시 읽으세요", "Registro no encontrado. Escanea el QR de nuevo", "Enregistrement introuvable. Rescanez le QR", "Registrierung nicht gefunden. QR erneut scannen"),
    "qr_wait_approve" to listOf("承認待ちです。PC側で「Approve Access」を押してください（残り約%s秒）", "Waiting for approval. Press \"Approve Access\" on the PC (about %s s left)", "等待批准。请在PC上点击“Approve Access”（剩余约%s秒）", "等待核准。請在PC上點選「Approve Access」（剩餘約%s秒）", "승인 대기 중입니다. PC에서 \"Approve Access\"를 누르세요 (남은 약 %s초)", "Esperando aprobación. Pulsa \"Approve Access\" en el PC (quedan unos %s s)", "En attente d'approbation. Cliquez sur « Approve Access » sur le PC (environ %s s)", "Warte auf Genehmigung. Am PC \"Approve Access\" drücken (noch ca. %s s)"),
    "qr_wait_timeout" to listOf("承認待ちが時間切れになりました。PC側で承認した後、「ワークスペース選択」を押してください", "Approval wait timed out. After approving on the PC, press \"Select workspace\"", "等待批准超时。在PC上批准后，请点击“选择工作区”", "等待核准逾時。在PC上核准後，請點選「選擇工作區」", "승인 대기가 시간 초과되었습니다. PC에서 승인한 후 \"워크스페이스 선택\"을 누르세요", "Espera de aprobación agotada. Tras aprobar en el PC, pulsa \"Elegir espacio\"", "Délai d'approbation dépassé. Après approbation sur le PC, touchez « Choisir l'espace »", "Genehmigungswartezeit abgelaufen. Nach Genehmigung am PC \"Workspace wählen\" drücken"),
    "ws_list_unread" to listOf("ワークスペース一覧を読み取れませんでした: %s", "Could not read the workspace list: %s", "无法读取工作区列表：%s", "無法讀取工作區清單：%s", "워크스페이스 목록을 읽을 수 없습니다: %s", "No se pudo leer la lista de espacios: %s", "Liste des espaces illisible : %s", "Workspace-Liste nicht lesbar: %s"),
    "model_list_loading" to listOf("モデル一覧を取得中…", "Loading models…", "正在获取模型列表…", "正在取得模型清單…", "모델 목록을 가져오는 중…", "Cargando modelos…", "Chargement des modèles…", "Modelle werden geladen…"),
    "model_none" to listOf("モデルがありませんでした。LM Studioでモデルをロードしてください", "No models found. Load a model in LM Studio", "没有模型。请在LM Studio中加载模型", "沒有模型。請在LM Studio中載入模型", "모델이 없습니다. LM Studio에서 모델을 로드하세요", "Sin modelos. Carga un modelo en LM Studio", "Aucun modèle. Chargez un modèle dans LM Studio", "Keine Modelle. In LM Studio ein Modell laden"),
    "model_list_fail" to listOf("モデル一覧の取得に失敗しました。%s", "Failed to load models. %s", "获取模型列表失败。%s", "取得模型清單失敗。%s", "모델 목록을 가져오지 못했습니다. %s", "No se pudieron cargar los modelos. %s", "Échec du chargement des modèles. %s", "Modelle konnten nicht geladen werden. %s"),
    "model_selected" to listOf("モデル選択: %s", "Model selected: %s", "已选择模型：%s", "已選擇模型：%s", "모델 선택: %s", "Modelo seleccionado: %s", "Modèle sélectionné : %s", "Modell gewählt: %s"),
    "enter_host_apikey" to listOf("ホストとAPIキーを入力してください", "Enter the host and API key", "请输入主机和API密钥", "請輸入主機和API金鑰", "호스트와 API 키를 입력하세요", "Introduce el host y la clave API", "Saisissez l'hôte et la clé API", "Host und API-Schlüssel eingeben"),
    "ws_none" to listOf("ワークスペースがありませんでした", "No workspaces found", "没有工作区", "沒有工作區", "워크스페이스가 없습니다", "No se encontraron espacios", "Aucun espace trouvé", "Keine Workspaces gefunden"),
    "fetch_fail" to listOf("取得に失敗しました。%s", "Failed to load. %s", "获取失败。%s", "取得失敗。%s", "가져오지 못했습니다. %s", "Error al cargar. %s", "Échec du chargement. %s", "Laden fehlgeschlagen. %s"),
    "selected_name" to listOf("選択: %s", "Selected: %s", "已选择：%s", "已選擇：%s", "선택: %s", "Seleccionado: %s", "Sélectionné : %s", "Gewählt: %s"),
    "approve_wait" to listOf("承認待ちです。PC側で「Approve Access」を押してください", "Waiting for approval. Press \"Approve Access\" on the PC", "等待批准。请在PC上点击“Approve Access”", "等待核准。請在PC上點選「Approve Access」", "승인 대기 중입니다. PC에서 \"Approve Access\"를 누르세요", "Esperando aprobación. Pulsa \"Approve Access\" en el PC", "En attente d'approbation. Cliquez sur « Approve Access » sur le PC", "Warte auf Genehmigung. Am PC \"Approve Access\" drücken"),
    "ws_list_loading" to listOf("ワークスペース一覧を取得中…", "Loading workspaces…", "正在获取工作区列表…", "正在取得工作區清單…", "워크스페이스 목록을 가져오는 중…", "Cargando espacios…", "Chargement des espaces…", "Workspaces werden geladen…"),
    "not_approved" to listOf("まだ承認されていません。PC側で「Approve Access」を押してください", "Not approved yet. Press \"Approve Access\" on the PC", "尚未批准。请在PC上点击“Approve Access”", "尚未核准。請在PC上點選「Approve Access」", "아직 승인되지 않았습니다. PC에서 \"Approve Access\"를 누르세요", "Aún no aprobado. Pulsa \"Approve Access\" en el PC", "Pas encore approuvé. Cliquez sur « Approve Access » sur le PC", "Noch nicht genehmigt. Am PC \"Approve Access\" drücken"),
    "ws_list_fail" to listOf("ワークスペース一覧の取得に失敗しました。%s", "Failed to load workspaces. %s", "获取工作区列表失败。%s", "取得工作區清單失敗。%s", "워크스페이스 목록을 가져오지 못했습니다. %s", "No se pudieron cargar los espacios. %s", "Échec du chargement des espaces. %s", "Workspaces konnten nicht geladen werden. %s"),
    "back_to_apikey" to listOf("APIキーへ戻る", "Back to API key", "返回API密钥", "返回API金鑰", "API 키로 돌아가기", "Volver a clave API", "Retour à la clé API", "Zurück zum API-Schlüssel"),
    "back_to_apikey_msg" to listOf("APIキー方式へ戻りました。QR連携は設定の「QR連携」からいつでも再開できます", "Back to API key mode. QR linking can be resumed anytime from QR link in settings", "已返回API密钥方式。可随时从设置的“QR关联”恢复QR关联", "已返回API金鑰方式。可隨時從設定的「QR連結」恢復QR連結", "API 키 방식으로 돌아왔습니다. QR 연동은 설정의 \"QR 연동\"에서 언제든 재개할 수 있습니다", "Modo clave API. El enlace QR puede reanudarse desde ajustes", "Mode clé API. La liaison QR peut reprendre depuis les réglages", "API-Schlüssel-Modus. QR-Verknüpfung jederzeit in den Einstellungen fortsetzbar"),
    "ws_unselected_msg" to listOf("ワークスペースが未選択です。設定の「ワークスペース選択」から選ぶか、「APIキー」へ切り替えてください", "No workspace selected. Choose one via \"Select workspace\" in settings, or switch to \"API key\"", "未选择工作区。请从设置的“选择工作区”选择，或切换到“API密钥”", "未選擇工作區。請從設定的「選擇工作區」選擇，或切換到「API金鑰」", "워크스페이스가 선택되지 않았습니다. 설정의 \"워크스페이스 선택\"에서 고르거나 \"API 키\"로 전환하세요", "Sin espacio elegido. Elige en \"Elegir espacio\" en ajustes o cambia a \"Clave API\"", "Aucun espace choisi. Choisissez via « Choisir l'espace » ou passez à « Clé API »", "Kein Workspace gewählt. In den Einstellungen wählen oder zu \"API-Schlüssel\" wechseln"),
    "ws_selected" to listOf("ワークスペース選択: %s", "Workspace selected: %s", "已选择工作区：%s", "已選擇工作區：%s", "워크스페이스 선택: %s", "Espacio seleccionado: %s", "Espace sélectionné : %s", "Workspace gewählt: %s"),
    "qr_not_linked" to listOf("QR連携はされていません", "QR is not linked", "未关联QR", "未連結QR", "QR 연동이 되어 있지 않습니다", "QR no vinculado", "QR non lié", "QR nicht verknüpft"),
    "qr_unlink_msg" to listOf("この端末の連携を解除します。APIキー方式へ戻ります。", "Unlink this device. You will return to API key mode.", "解除此设备的关联。将返回API密钥方式。", "解除此裝置的連結。將返回API金鑰方式。", "이 기기의 연동을 해제합니다. API 키 방식으로 돌아갑니다.", "Desvincular este dispositivo. Volverás al modo clave API.", "Délier cet appareil. Retour au mode clé API.", "Dieses Gerät entkoppeln. Zurück zum API-Schlüssel-Modus."),
    "qr_unlink_btn" to listOf("解除する", "Unlink", "解除", "解除", "해제", "Desvincular", "Délier", "Entkoppeln"),
    "qr_unlinking" to listOf("QR連携を解除しています…", "Unlinking QR…", "正在解除QR关联…", "正在解除QR連結…", "QR 연동을 해제하고 있습니다…", "Desvinculando QR…", "Déliaison QR…", "QR-Verknüpfung wird gelöst…"),
    "qr_unlinked" to listOf("QR連携を解除しました", "QR link removed", "已解除QR关联", "已解除QR連結", "QR 연동을 해제했습니다", "Enlace QR eliminado", "Liaison QR supprimée", "QR-Verknüpfung entfernt"),
    "qr_unlinked_local" to listOf("端末側のQR連携を解除しました。サーバー側の端末登録はAnythingLLM画面で削除してください", "QR link removed on this device. Delete the device registration in AnythingLLM", "已解除此设备上的QR关联。请在AnythingLLM界面删除服务器端的设备注册", "已解除此裝置上的QR連結。請在AnythingLLM畫面刪除伺服器端的裝置註冊", "기기 쪽 QR 연동을 해제했습니다. 서버 쪽 기기 등록은 AnythingLLM 화면에서 삭제하세요", "Enlace QR eliminado en el dispositivo. Borra el registro en AnythingLLM", "Liaison QR supprimée sur l'appareil. Supprimez l'enregistrement dans AnythingLLM", "QR-Verknüpfung auf dem Gerät entfernt. Registrierung in AnythingLLM löschen"),
    "thread_list_unread" to listOf("スレッド一覧を読み取れませんでした", "Could not read the thread list", "无法读取线程列表", "無法讀取討論串清單", "스레드 목록을 읽을 수 없습니다", "No se pudo leer la lista de hilos", "Liste des fils illisible", "Thread-Liste nicht lesbar"),
    "ws_too_large" to listOf("ワークスペースの内容が大きすぎて読み取れませんでした", "Workspace content was too large to read", "工作区内容过大，无法读取", "工作區內容過大，無法讀取", "워크스페이스 내용이 너무 커서 읽을 수 없습니다", "El contenido del espacio era demasiado grande", "Contenu de l'espace trop volumineux", "Workspace-Inhalt zu groß zum Lesen"),
    "recovery_diag_polls" to listOf("履歴確認%s回", "history checks: %s", "历史确认%s次", "歷史確認%s次", "기록 확인 %s회", "comprobaciones de historial: %s", "vérifications d'historique : %s", "Verlaufprüfungen: %s"),
    "recovery_diag_last_error" to listOf("、直近の取得エラー %s", ", last fetch error %s", "，最近获取错误 %s", "，最近取得錯誤 %s", ", 최근 가져오기 오류 %s", ", último error %s", ", dernière erreur %s", ", letzter Fehler %s"),
    "recovery_wait" to listOf("接続が切れたため、サーバー側の完了を待っています…（残り約%s秒）", "Connection lost; waiting for the server to finish… (about %s s left)", "连接已断开，等待服务器完成…（剩余约%s秒）", "連線已中斷，等待伺服器完成…（剩餘約%s秒）", "연결이 끊겨 서버 완료를 기다리고 있습니다… (남은 약 %s초)", "Conexión perdida; esperando al servidor… (quedan unos %s s)", "Connexion perdue ; attente du serveur… (environ %s s)", "Verbindung verloren; warte auf Server… (noch ca. %s s)"),
    "recovery_diag_summary" to listOf("履歴%s件中、送信後%s件、指示一致%s件", "history %s, after send %s, prompt matches %s", "历史%s条，发送后%s条，指示一致%s条", "歷史%s筆，傳送後%s筆，指示一致%s筆", "기록 %s건 중 전송 후 %s건, 지시 일치 %s건", "historial %s, tras envío %s, coincidencias %s", "historique %s, après envoi %s, correspondances %s", "Verlauf %s, nach Senden %s, Treffer %s"),
    "recovery_wait_chars" to listOf("接続が切れたため、サーバー側の完了を待っています…（受信%s文字、残り約%s秒）", "Connection lost; waiting for the server to finish… (%s chars received, about %s s left)", "连接已断开，等待服务器完成…（已接收%s字，剩余约%s秒）", "連線已中斷，等待伺服器完成…（已接收%s字，剩餘約%s秒）", "연결이 끊겨 서버 완료를 기다리고 있습니다… (수신 %s자, 남은 약 %s초)", "Conexión perdida; esperando al servidor… (%s caracteres, quedan unos %s s)", "Connexion perdue ; attente du serveur… (%s caractères, environ %s s)", "Verbindung verloren; warte auf Server… (%s Zeichen, noch ca. %s s)"),
    "server_interrupted" to listOf("サーバーが中断しました", "The server interrupted the response", "服务器中断了响应", "伺服器中斷了回應", "서버가 응답을 중단했습니다", "El servidor interrumpió la respuesta", "Le serveur a interrompu la réponse", "Server hat die Antwort unterbrochen"),
    "server_error_e" to listOf("サーバーエラー（%s）", "Server error (%s)", "服务器错误（%s）", "伺服器錯誤（%s）", "서버 오류 (%s)", "Error del servidor (%s)", "Erreur serveur (%s)", "Serverfehler (%s)"),
    "receiving_chars" to listOf("受信中… %s文字", "Receiving… %s chars", "接收中… %s字", "接收中… %s字", "수신 중… %s자", "Recibiendo… %s caracteres", "Réception… %s caractères", "Empfange… %s Zeichen"),
    "stream_cut_detail" to listOf("受信が途中で切れました（%s、受信%s文字/%s断片、開始から%s秒、最後の受信から%s秒）", "Reception was cut off (%s, %s chars / %s chunks, %s s from start, %s s since last data)", "接收中断（%s，已接收%s字/%s片段，开始后%s秒，距上次接收%s秒）", "接收中斷（%s，已接收%s字/%s片段，開始後%s秒，距上次接收%s秒）", "수신이 중간에 끊겼습니다 (%s, 수신 %s자/%s조각, 시작 후 %s초, 마지막 수신 후 %s초)", "Recepción cortada (%s, %s caracteres / %s fragmentos, %s s desde inicio, %s s desde el último dato)", "Réception coupée (%s, %s caractères / %s fragments, %s s depuis le début, %s s depuis les dernières données)", "Empfang abgebrochen (%s, %s Zeichen / %s Teile, %s s seit Start, %s s seit letzten Daten)"),
    "recovered_continuation" to listOf("接続は切れましたが、サーバー側の履歴から応答の続き（%s文字）を回収しました", "Connection was lost, but the rest of the reply (%s chars) was recovered from server history", "连接已断开，但已从服务器历史恢复回复的其余部分（%s字）", "連線已中斷，但已從伺服器歷史恢復回覆的其餘部分（%s字）", "연결은 끊겼지만 서버 기록에서 응답의 나머지(%s자)를 회수했습니다", "Se perdió la conexión, pero se recuperó el resto (%s caracteres) del historial", "Connexion perdue, mais la suite (%s caractères) a été récupérée de l'historique", "Verbindung verloren, aber der Rest (%s Zeichen) wurde aus dem Verlauf wiederhergestellt"),
    "connection_lost" to listOf("接続が切れました", "Connection was lost", "连接已断开", "連線已中斷", "연결이 끊겼습니다", "Se perdió la conexión", "Connexion perdue", "Verbindung verloren"),
    "recovery_failed_diag" to listOf("（履歴回収できず: %s）", " (history recovery failed: %s)", "（无法恢复历史：%s）", "（無法恢復歷史：%s）", " (기록 회수 실패: %s)", " (recuperación fallida: %s)", " (récupération échouée : %s)", " (Wiederherstellung fehlgeschlagen: %s)"),
    "empty_response" to listOf("空の応答でした", "The response was empty", "响应为空", "回應為空", "빈 응답입니다", "La respuesta estaba vacía", "Réponse vide", "Antwort war leer"),
    "stream_ended_no_complete" to listOf("完了通知なしに接続が終了しました（応答が途中で切れている可能性があります）", "Connection ended without a completion notice (the reply may be cut off)", "连接在没有完成通知的情况下结束（回复可能被截断）", "連線在沒有完成通知的情況下結束（回覆可能被截斷）", "완료 알림 없이 연결이 종료되었습니다 (응답이 중간에 끊겼을 수 있습니다)", "La conexión terminó sin aviso de finalización (la respuesta puede estar cortada)", "Connexion terminée sans avis de fin (réponse peut-être coupée)", "Verbindung ohne Abschlussmeldung beendet (Antwort evtl. abgeschnitten)"),
    "parse_fail_count" to listOf("受信データの一部（%s件）を解析できませんでした", "Some received data (%s items) could not be parsed", "部分接收数据（%s条）无法解析", "部分接收資料（%s筆）無法解析", "수신 데이터 일부(%s건)를 해석할 수 없습니다", "Parte de los datos (%s) no se pudo interpretar", "Une partie des données (%s) est illisible", "Ein Teil der Daten (%s) war nicht lesbar"),
    "partial_shown" to listOf("。途中までの応答を表示しています", ". Showing the partial reply", "。正在显示部分回复", "。正在顯示部分回覆", ". 중간까지의 응답을 표시하고 있습니다", ". Mostrando la respuesta parcial", ". Affichage de la réponse partielle", ". Teilantwort wird gezeigt"),
    "stream_retry" to listOf("ストリーミングに失敗したため再送しています…", "Streaming failed; resending…", "流式传输失败，正在重新发送…", "串流失敗，正在重新傳送…", "스트리밍에 실패해 다시 보내고 있습니다…", "La transmisión falló; reenviando…", "Échec du streaming ; renvoi…", "Streaming fehlgeschlagen; sende erneut…"),
    "stream_cut_simple" to listOf("受信が途中で切れました（%s）", "Reception was cut off (%s)", "接收中断（%s）", "接收中斷（%s）", "수신이 중간에 끊겼습니다 (%s)", "Recepción cortada (%s)", "Réception coupée (%s)", "Empfang abgebrochen (%s)"),
    "output_limit" to listOf("出力上限に達したため、応答が途中で切れています", "The reply was cut off at the output limit", "回复因达到输出上限而被截断", "回覆因達到輸出上限而被截斷", "출력 상한에 도달해 응답이 중간에 끊겼습니다", "La respuesta se cortó por el límite de salida", "Réponse coupée à la limite de sortie", "Antwort am Ausgabelimit abgeschnitten"),
    "history_none" to listOf("指示文履歴はありません", "No prompt history", "没有提示历史", "沒有提示歷史", "지시문 기록이 없습니다", "Sin historial de prompts", "Aucun historique", "Kein Verlauf"),
    "history_inserted" to listOf("指示文履歴から入力欄へ入れました。編集して送信できます", "Inserted from history into the input. Edit and send", "已从历史放入输入框。可编辑后发送", "已從歷史放入輸入框。可編輯後傳送", "기록에서 입력란에 넣었습니다. 편집해 전송할 수 있습니다", "Insertado desde el historial. Edita y envía", "Inséré depuis l'historique. Modifiez et envoyez", "Aus Verlauf eingefügt. Bearbeiten und senden"),
    "history_deleted" to listOf("指示文履歴から削除しました: %s", "Deleted from history: %s", "已从历史删除：%s", "已從歷史刪除：%s", "기록에서 삭제했습니다: %s", "Eliminado del historial: %s", "Supprimé de l'historique : %s", "Aus Verlauf gelöscht: %s"),
    "history_title" to listOf("指示文履歴（長押しで削除）", "Prompt history (long-press to delete)", "提示历史（长按删除）", "提示歷史（長按刪除）", "지시문 기록 (길게 눌러 삭제)", "Historial (mantén pulsado para eliminar)", "Historique (appui long pour supprimer)", "Verlauf (lange drücken zum Löschen)"),
    "sending_wait" to listOf("送信中です。完了してから送ってください", "Sending in progress. Wait until it finishes", "正在发送。请等完成后再发送", "正在傳送。請等完成後再傳送", "전송 중입니다. 완료 후 보내 주세요", "Envío en curso. Espera a que termine", "Envoi en cours. Attendez la fin", "Senden läuft. Bitte warten"),
    "thinking_detail" to listOf("考え中…（経過%s秒、受信%s文字、最後の受信から%s秒）", "Thinking… (%s s elapsed, %s chars received, %s s since last data)", "思考中…（已过%s秒，已接收%s字，距上次接收%s秒）", "思考中…（已過%s秒，已接收%s字，距上次接收%s秒）", "생각 중… (경과 %s초, 수신 %s자, 마지막 수신 후 %s초)", "Pensando… (%s s, %s caracteres, %s s desde el último dato)", "Réflexion… (%s s, %s caractères, %s s depuis les dernières données)", "Denke nach… (%s s, %s Zeichen, %s s seit letzten Daten)"),
    "waiting_detail" to listOf("応答待ち…（経過%s秒、モデルのロードに時間がかかる場合があります）", "Waiting for a reply… (%s s elapsed; model loading may take time)", "等待回复…（已过%s秒，模型加载可能需要时间）", "等待回覆…（已過%s秒，模型載入可能需要時間）", "응답 대기 중… (경과 %s초, 모델 로딩에 시간이 걸릴 수 있습니다)", "Esperando respuesta… (%s s; cargar el modelo puede tardar)", "En attente de réponse… (%s s ; le chargement du modèle peut prendre du temps)", "Warte auf Antwort… (%s s; Modellladen kann dauern)"),
    "qr_image_unsupported" to listOf("QR連携では画像を送れません。APIキー方式かLM Studio直接を使ってください", "Images cannot be sent via QR link. Use API key mode or LM Studio direct", "QR关联无法发送图片。请使用API密钥方式或LM Studio直连", "QR連結無法傳送圖片。請使用API金鑰方式或LM Studio直連", "QR 연동에서는 이미지를 보낼 수 없습니다. API 키 방식이나 LM Studio 직접을 사용하세요", "No se pueden enviar imágenes por QR. Usa clave API o LM Studio directo", "Images impossibles via QR. Utilisez la clé API ou LM Studio direct", "Bilder per QR nicht möglich. API-Schlüssel oder LM Studio direkt nutzen"),
    "maybe_no_vision" to listOf("\n画像に対応していないモデルの可能性があります", "\nThe model may not support images", "\n该模型可能不支持图片", "\n該模型可能不支援圖片", "\n이미지를 지원하지 않는 모델일 수 있습니다", "\nEl modelo puede no admitir imágenes", "\nLe modèle ne prend peut-être pas en charge les images", "\nDas Modell unterstützt evtl. keine Bilder"),
    "err_timeout" to listOf("応答なし（タイムアウト）。IPアドレス違い、ファイアウォールで遮断、Wi-FiのAP分離の可能性があります", "No response (timeout). Possible wrong IP, firewall blocking, or Wi-Fi AP isolation", "无响应（超时）。可能是IP地址错误、防火墙拦截或Wi-Fi AP隔离", "無回應（逾時）。可能是IP位址錯誤、防火牆攔截或Wi-Fi AP隔離", "응답 없음 (시간 초과). IP 주소 오류, 방화벽 차단, Wi-Fi AP 분리의 가능성이 있습니다", "Sin respuesta (tiempo agotado). Posible IP incorrecta, cortafuegos o aislamiento AP", "Aucune réponse (délai dépassé). IP incorrecte, pare-feu ou isolation AP possibles", "Keine Antwort (Timeout). Falsche IP, Firewall oder AP-Isolation möglich"),
    "err_refused" to listOf("接続拒否。サーバー未起動、Serve on Local Networkがオフ、ポート違いの可能性があります", "Connection refused. Possible server not running, Serve on Local Network off, or wrong port", "连接被拒绝。可能是服务器未启动、Serve on Local Network关闭或端口错误", "連線被拒。可能是伺服器未啟動、Serve on Local Network關閉或連接埠錯誤", "연결 거부. 서버 미실행, Serve on Local Network 꺼짐, 포트 오류의 가능성이 있습니다", "Conexión rechazada. Posible servidor apagado, Serve on Local Network desactivado o puerto incorrecto", "Connexion refusée. Serveur arrêté, Serve on Local Network désactivé ou port incorrect possibles", "Verbindung abgelehnt. Server aus, Serve on Local Network aus oder falscher Port möglich"),
    "err_unknown_host" to listOf("ホスト名を解決できません。IPアドレスで入力してください", "Could not resolve the hostname. Enter an IP address", "无法解析主机名。请输入IP地址", "無法解析主機名稱。請輸入IP位址", "호스트명을 확인할 수 없습니다. IP 주소로 입력하세요", "No se pudo resolver el host. Introduce una IP", "Nom d'hôte introuvable. Saisissez une IP", "Hostname nicht auflösbar. IP-Adresse eingeben"),
    "err_comm" to listOf("通信エラー（%s: %s）", "Communication error (%s: %s)", "通信错误（%s：%s）", "通訊錯誤（%s：%s）", "통신 오류 (%s: %s)", "Error de comunicación (%s: %s)", "Erreur de communication (%s : %s)", "Kommunikationsfehler (%s: %s)"),
    "err_destination" to listOf("\n接続先: %s", "\nDestination: %s", "\n连接目标：%s", "\n連線目標：%s", "\n연결 대상: %s", "\nDestino: %s", "\nDestination : %s", "\nZiel: %s"),
    "diag_start" to listOf("診断開始（%s）\n", "Diagnostics start (%s)\n", "诊断开始（%s）\n", "診斷開始（%s）\n", "진단 시작 (%s)\n", "Inicio de diagnóstico (%s)\n", "Début du diagnostic (%s)\n", "Diagnose startet (%s)\n"),
    "diag_host" to listOf("host=\"%s\" (%s文字) port=%s\n", "host=\"%s\" (%s chars) port=%s\n", "host=\"%s\"（%s字）port=%s\n", "host=\"%s\"（%s字）port=%s\n", "host=\"%s\" (%s자) port=%s\n", "host=\"%s\" (%s caracteres) port=%s\n", "host=\"%s\" (%s caractères) port=%s\n", "host=\"%s\" (%s Zeichen) port=%s\n"),
    "diag_resolve_ok" to listOf("[1] 解決OK (%sms): ", "[1] Resolve OK (%sms): ", "[1] 解析成功（%sms）：", "[1] 解析成功（%sms）：", "[1] 확인 OK (%sms): ", "[1] Resolución OK (%sms): ", "[1] Résolution OK (%sms) : ", "[1] Auflösung OK (%sms): "),
    "diag_resolve_fail" to listOf("[1] 解決失敗 (%sms): ", "[1] Resolve failed (%sms): ", "[1] 解析失败（%sms）：", "[1] 解析失敗（%sms）：", "[1] 확인 실패 (%sms): ", "[1] Resolución fallida (%sms): ", "[1] Résolution échouée (%sms) : ", "[1] Auflösung fehlgeschlagen (%sms): "),
    "diag_socket_ok" to listOf("[2] ソケット接続OK (%sms)\n", "[2] Socket OK (%sms)\n", "[2] 套接字连接成功（%sms）\n", "[2] Socket連線成功（%sms）\n", "[2] 소켓 연결 OK (%sms)\n", "[2] Socket OK (%sms)\n", "[2] Socket OK (%sms)\n", "[2] Socket OK (%sms)\n"),
    "diag_socket_fail" to listOf("[2] ソケット接続失敗 (%sms): ", "[2] Socket failed (%sms): ", "[2] 套接字连接失败（%sms）：", "[2] Socket連線失敗（%sms）：", "[2] 소켓 연결 실패 (%sms): ", "[2] Socket fallido (%sms): ", "[2] Socket échoué (%sms) : ", "[2] Socket fehlgeschlagen (%sms): "),
    "diag_http_fail" to listOf("[3] HTTP失敗 (%sms): ", "[3] HTTP failed (%sms): ", "[3] HTTP失败（%sms）：", "[3] HTTP失敗（%sms）：", "[3] HTTP 실패 (%sms): ", "[3] HTTP fallido (%sms): ", "[3] HTTP échoué (%sms) : ", "[3] HTTP fehlgeschlagen (%sms): "),
    "qr_scan_guide" to listOf("AnythingLLMのQRコードを映すと自動で読み取ります\n反応しない場合は「読み取る」を押してください", "Show the AnythingLLM QR code to scan automatically\nIf nothing happens, press \"Scan\"", "将AnythingLLM的QR码对准即可自动读取\n如无反应，请点击“读取”", "將AnythingLLM的QR碼對準即可自動讀取\n如無反應，請點選「讀取」", "AnythingLLM QR 코드를 비추면 자동으로 읽습니다\n반응이 없으면 \"읽기\"를 누르세요", "Muestra el QR de AnythingLLM para escanear automáticamente\nSi no responde, pulsa \"Escanear\"", "Montrez le QR AnythingLLM pour scanner automatiquement\nSans réaction, touchez « Scanner »", "AnythingLLM-QR-Code zeigen zum automatischen Scannen\nFalls nichts geschieht, \"Scannen\" drücken"),
    "qr_scan_btn" to listOf("読み取る", "Scan", "读取", "讀取", "읽기", "Escanear", "Scanner", "Scannen"),
    "qr_scanning_guide" to listOf("読み取り中… QRコードを画面中央へ大きく映してください", "Scanning… Show the QR code large in the center", "读取中…请将QR码放大显示在画面中央", "讀取中…請將QR碼放大顯示在畫面中央", "읽는 중… QR 코드를 화면 중앙에 크게 비추세요", "Escaneando… Muestra el QR grande en el centro", "Scan… Montrez le QR en grand au centre", "Scanne… QR-Code groß in der Mitte zeigen"),
    "qr_scanned" to listOf("読み取りました", "Scanned", "已读取", "已讀取", "읽었습니다", "Escaneado", "Scanné", "Gescannt"),
    "qr_scan_fail" to listOf("読み取れませんでした。QRコードへ近づけて画面中央へ大きく映し、もう一度「読み取る」を押してください", "Could not read it. Move closer, show the QR code large in the center, and press \"Scan\" again", "无法读取。请靠近QR码，放大显示在画面中央，再次点击“读取”", "無法讀取。請靠近QR碼，放大顯示在畫面中央，再次點選「讀取」", "읽을 수 없습니다. QR 코드에 가까이 대고 화면 중앙에 크게 비춘 뒤 \"읽기\"를 다시 누르세요", "No se pudo leer. Acércate, muestra el QR grande en el centro y pulsa \"Escanear\" de nuevo", "Lecture impossible. Approchez-vous, montrez le QR en grand au centre et touchez « Scanner » à nouveau", "Nicht lesbar. Näher herangehen, QR-Code groß in der Mitte zeigen und erneut \"Scannen\" drücken"),)

private fun langIndex(): Int {
    val loc = Locale.getDefault()
    return when (loc.language) {
        "ja" -> 0
        "zh" -> if (loc.country in listOf("TW", "HK", "MO") ||
            loc.script == "Hant") 3 else 2
        "ko" -> 4
        "es" -> 5
        "fr" -> 6
        "de" -> 7
        else -> 1
    }
}

internal fun tr(key: String): String =
    STRINGS[key]?.let { it.getOrElse(langIndex()) { _ -> it[1] } } ?: key

private fun speechLocale(): Locale = when (langIndex()) {
    0 -> Locale.JAPAN
    2 -> Locale.SIMPLIFIED_CHINESE
    3 -> Locale.TRADITIONAL_CHINESE
    4 -> Locale.KOREA
    5 -> Locale("es", "ES")
    6 -> Locale.FRANCE
    7 -> Locale.GERMANY
    else -> if (Locale.getDefault().language == "en")
        Locale.US else Locale.getDefault()
}

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var chatView: TextView
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText
    private lateinit var hostField: EditText
    private lateinit var portField: EditText
    private lateinit var tokenField: EditText
    private lateinit var modelField: EditText
    private lateinit var allmPortField: EditText
    private lateinit var apiKeyField: EditText
    private lateinit var slugField: EditText
    private lateinit var systemField: EditText
    private lateinit var modeGroup: RadioGroup
    private lateinit var authGroup: RadioGroup
    private lateinit var qrStatusView: TextView
    private lateinit var workspaceBtn: Button
    private lateinit var modelBtn: Button
    private lateinit var modelStatusView: TextView
    private var saveStatusView: TextView? = null
    private lateinit var settingsStatusView: TextView
    private lateinit var testStatusView: TextView
    private var mainViews: List<android.view.View> = emptyList()
    private lateinit var mainPane: LinearLayout
    private lateinit var leftPane: LinearLayout
    private lateinit var rightPane: LinearLayout
    private lateinit var row0View: LinearLayout
    private lateinit var row1View: LinearLayout
    private lateinit var row2View: LinearLayout
    private lateinit var subtitleView: TextView
    private lateinit var sendBtnView: Button
    private lateinit var historyBtnView: Button
    private lateinit var stopBtnView: Button
    private lateinit var clearBtnView: Button
    private lateinit var rootView: LinearLayout
    private lateinit var topRowView: LinearLayout
    private lateinit var gearBtnView: ImageButton
    private lateinit var unlinkBtn: Button
    private var mobileBaseUrl: String = ""
    private var mobileDeviceToken: String = ""
    private var mobileWorkspaceSlug: String = ""
    private var mobileWorkspaceName: String = ""
    @Volatile private var pairingPolling = false
    @Volatile private var pairingGeneration = 0
    private var oldMobileBaseUrl: String = ""
    private var oldMobileDeviceToken: String = ""
    private lateinit var lmBox: LinearLayout
    private lateinit var allmBox: LinearLayout
    private lateinit var statusView: TextView
    private lateinit var settingsBox: LinearLayout
    private lateinit var settingsScroll: ScrollView
    private lateinit var settingsFooter: LinearLayout
    private lateinit var settingsPane: LinearLayout
    private var sending = false
    @Volatile private var streamStartedAt = 0L
    @Volatile private var streamLastChunkAt = 0L
    @Volatile private var streamReceivedChars = 0
    @Volatile private var inRecovery = false
    @Volatile private var lastRecoveryDiag = ""
    private lateinit var autoSendCheck: CheckBox
    private lateinit var voiceStatusCheck: CheckBox
    private var apiWorkspaceStatusView: TextView? = null
    private var offlineStatusView: TextView? = null
    private var recogOfflineText = tr("checking")
    private var ttsOfflineText = tr("checking")
    private lateinit var agentCheck: CheckBox
    private lateinit var micBtn: ImageButton
    private var sysMicBtn: ImageButton? = null
    private var imageBtn: ImageButton? = null
    private var pendingImageBase64: String? = null
    private var listenTargetSystem = false
    private var threadBtn: Button? = null
    private var selectedThreadSlug: String = ""
    private var selectedThreadName: String = tr("default_thread")
    private var threadWorkspaceSlug: String = ""
    private var speechRate: Float = 1.6f
    private var listening = false
    private var stopRequested = false
    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null
    private val history = mutableListOf<Pair<String, String>>()
    private var activeStreamer: ReplyStreamer? = null
    private var utteranceSeq = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // IME開閉や端末のダークモードで背景・文字色が反転しないよう固定する
        window.setBackgroundDrawable(ColorDrawable(Color.parseColor("#0F1115")))
        window.decorView.setBackgroundColor(Color.parseColor("#0F1115"))
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        selectedThreadSlug = prefs.getString("threadSlug", "") ?: ""
        selectedThreadName = prefs.getString("threadName", tr("default_thread"))
            ?: tr("default_thread")
        threadWorkspaceSlug = prefs.getString("threadWorkspaceSlug", "") ?: ""
        mobileBaseUrl = prefs.getString("mobileBaseUrl", "") ?: ""
        mobileDeviceToken = prefs.getString("mobileDeviceToken", "") ?: ""
        mobileWorkspaceSlug = prefs.getString("mobileWorkspaceSlug", "") ?: ""
        mobileWorkspaceName = prefs.getString("mobileWorkspaceName", "") ?: ""
        val density = resources.displayMetrics.density
        fun dp(v: Int): Int = (v * density).toInt()
        fun rounded(hex: String, radiusDp: Int,
                    strokeHex: String? = null): GradientDrawable =
            GradientDrawable().apply {
                setColor(Color.parseColor(hex))
                cornerRadius = radiusDp * density
                if (strokeHex != null) {
                    setStroke(dp(1), Color.parseColor(strokeHex))
                }
            }
        fun styleButton(b: Button, hex: String): Button = b.apply {
            setTextColor(Color.WHITE)
            textSize = 15f
            isAllCaps = false
            background = android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(
                    Color.parseColor("#66FFFFFF")),
                rounded(hex, 12), rounded("#FFFFFF", 12))
            if (paddingLeft == 0 && paddingRight == 0) {
                setPadding(dp(16), dp(10), dp(16), dp(10))
            }
            minHeight = dp(52)
            minimumHeight = dp(52)
            if (layoutParams == null) {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(52)
                ).apply { bottomMargin = dp(8) }
            }
        }
        fun label(text: String): TextView = TextView(this).apply {
            this.text = text
            textSize = 12f
            setTextColor(Color.parseColor("#9FB3C8"))
            setPadding(dp(2), dp(6), dp(2), dp(4))
        }

        fun heading(text: String): TextView = TextView(this).apply {
            this.text = text
            textSize = 16f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.parseColor("#80CBC4"))
            setPadding(dp(2), dp(16), dp(2), dp(6))
        }

        val root = LinearLayout(this).apply {
            this@MainActivity.rootView = this
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setBackgroundColor(Color.parseColor("#0F1115"))
        }

        fun field(hint: String, value: String): EditText =
            EditText(this).apply {
                this.hint = hint
                setText(value)
                textSize = 15f
                setSingleLine(true)
                setTextColor(Color.WHITE)
                setHintTextColor(Color.parseColor("#8A97A8"))
                background = rounded("#222834", 10, "#333C4D")
                setPadding(dp(14), dp(10), dp(14), dp(10))
                minHeight = dp(52)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(52)
                ).apply { bottomMargin = dp(8) }
            }

        hostField = field(tr("host"), prefs.getString("host", "") ?: "")
        portField = field(tr("port_lm"), prefs.getString("port", "1234") ?: "1234")
        tokenField = field(tr("token_opt"), prefs.getString("token", "") ?: "")
        modelField = field(tr("model_opt"), prefs.getString("model", "") ?: "")
        modelField.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(e: Editable?) {
                refreshImageEnabled()
            }
            override fun beforeTextChanged(
                s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(
                s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        allmPortField = field(tr("port_allm"), prefs.getString("allmPort", "3001") ?: "3001")
        apiKeyField = field(tr("apikey_allm"), prefs.getString("apiKey", "") ?: "")
        slugField = field(tr("ws_slug"), prefs.getString("slug", "") ?: "")
        portField.inputType = InputType.TYPE_CLASS_NUMBER
        allmPortField.inputType = InputType.TYPE_CLASS_NUMBER
        hostField.inputType = InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_VARIATION_URI or
            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        slugField.inputType = InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        tokenField.inputType = InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        apiKeyField.inputType = InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        systemField = field(tr("sys_prompt_opt"), prefs.getString("systemPrompt", "") ?: "").apply {
            setSingleLine(false)
            minLines = 3
            gravity = android.view.Gravity.TOP
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        }

        settingsBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded("#171B22", 16, "#262D3A")
            setPadding(dp(16), dp(12), dp(16), dp(8))
        }
        val lmRadio = RadioButton(this).apply { text = tr("lm_direct"); id = 101; setTextColor(Color.WHITE); buttonTintList = ColorStateList.valueOf(Color.parseColor("#80CBC4")) }
        val allmRadio = RadioButton(this).apply { text = tr("allm_via"); id = 102; setTextColor(Color.WHITE); buttonTintList = ColorStateList.valueOf(Color.parseColor("#80CBC4")) }
        modeGroup = RadioGroup(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(lmRadio)
            addView(allmRadio)
        }
        lmBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        lmBox.addView(heading(tr("lm_settings")))
        lmBox.addView(label(tr("port_lm")))
        lmBox.addView(portField)
        lmBox.addView(label(tr("token_opt")))
        lmBox.addView(tokenField)
        lmBox.addView(label(tr("model_opt")))
        lmBox.addView(modelField)
        modelBtn = styleButton(Button(this).apply {
            text = tr("model_select")
            setOnClickListener { showModelPicker() }
        }, "#00695C")
        lmBox.addView(modelBtn)
        modelStatusView = TextView(this).apply {
            text = ""
            textSize = 13f
            setTextColor(Color.parseColor("#FFCC80"))
            setPadding(dp(2), dp(4), dp(2), dp(8))
        }
        lmBox.addView(modelStatusView)
        allmBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        allmBox.addView(heading(tr("allm_settings")))
        allmBox.addView(label(tr("port_allm")))
        allmBox.addView(allmPortField)
        val qrRadio = RadioButton(this).apply { text = tr("qr_link"); id = 103; setTextColor(Color.WHITE); buttonTintList = ColorStateList.valueOf(Color.parseColor("#80CBC4")) }
        val apiRadio = RadioButton(this).apply { text = tr("apikey"); id = 104; setTextColor(Color.WHITE); buttonTintList = ColorStateList.valueOf(Color.parseColor("#80CBC4")) }
        authGroup = RadioGroup(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(qrRadio)
            addView(apiRadio)
        }
        if (prefs.getString("allmAuthMode", "api") == "qr") qrRadio.isChecked = true
        else apiRadio.isChecked = true
        allmBox.addView(authGroup)
        val qrBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL }
        val apiBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL }
        qrBox.addView(heading(tr("qr_settings")))
        apiBox.addView(heading(tr("apikey_settings")))
        val qrBtn = styleButton(Button(this).apply {
            text = tr("qr_connect")
            setOnClickListener { startQrScan() }
        }, "#283593")
        qrBox.addView(qrBtn)
        qrStatusView = TextView(this).apply {
            text = qrStatusText()
            textSize = 13f
            setTextColor(Color.parseColor("#A7C4BC"))
            setPadding(dp(2), dp(2), dp(2), dp(8))
        }
        qrBox.addView(qrStatusView)
        workspaceBtn = styleButton(Button(this).apply {
            text = tr("ws_select")
            setOnClickListener { showWorkspacePicker() }
        }, "#00695C")
        qrBox.addView(workspaceBtn)
        settingsStatusView = TextView(this).apply {
            text = ""
            textSize = 14f
            setTextColor(Color.parseColor("#FFCC80"))
            setPadding(dp(2), dp(4), dp(2), dp(8))
        }
        unlinkBtn = styleButton(Button(this).apply {
            text = tr("qr_unlink")
            setOnClickListener { confirmUnlinkMobile() }
        }, "#616161")
        qrBox.addView(unlinkBtn)
        apiBox.addView(label(tr("apikey_allm")))
        apiBox.addView(apiKeyField)
        apiBox.addView(label(tr("ws_slug")))
        apiBox.addView(slugField)
        val apiWorkspaceBtn = styleButton(Button(this).apply {
            text = tr("ws_select")
            setOnClickListener { showApiWorkspacePicker(this) }
        }, "#00695C")
        apiBox.addView(apiWorkspaceBtn)
        apiWorkspaceStatusView = TextView(this).apply {
            text = ""
            textSize = 13f
            setTextColor(Color.parseColor("#FFCC80"))
            setPadding(dp(2), dp(4), dp(2), dp(8))
        }
        apiBox.addView(apiWorkspaceStatusView)
        allmBox.addView(qrBox)
        allmBox.addView(apiBox)
        fun applyAuthMode() {
            val qr = authGroup.checkedRadioButtonId == 103
            qrBox.visibility = if (qr) android.view.View.VISIBLE
                else android.view.View.GONE
            apiBox.visibility = if (qr) android.view.View.GONE
                else android.view.View.VISIBLE
            updateQrUi()
        }
        authGroup.setOnCheckedChangeListener { _, _ -> applyAuthMode(); refreshSubtitle(); refreshImageEnabled() }
        applyAuthMode()
        agentCheck = CheckBox(this).apply {
            text = tr("agent_send")
            setTextColor(Color.WHITE)
            buttonTintList = ColorStateList.valueOf(Color.parseColor("#80CBC4"))
            isChecked = prefs.getBoolean("agentMode", false)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("agentMode", checked).apply()
            }
        }
        fun applyMode() {
            val allm = modeGroup.checkedRadioButtonId == 102
            lmBox.visibility = if (allm) android.view.View.GONE else android.view.View.VISIBLE
            allmBox.visibility = if (allm) android.view.View.VISIBLE else android.view.View.GONE
            agentCheck.isEnabled = allm
            agentCheck.alpha = if (allm) 1f else 0.4f
            threadBtn?.isEnabled = allm
            threadBtn?.alpha = if (allm) 1f else 0.4f
        }
        modeGroup.setOnCheckedChangeListener { _, _ -> applyMode(); refreshImageEnabled(); refreshSubtitle() }
        if (prefs.getString("mode", "lmstudio") == "anythingllm") allmRadio.isChecked = true
        else lmRadio.isChecked = true
        applyMode()
        settingsBox.addView(heading(tr("common_dest")))
        settingsBox.addView(modeGroup)
        settingsBox.addView(label(tr("host")))
        settingsBox.addView(hostField)
        settingsBox.addView(lmBox)
        settingsBox.addView(allmBox)
        val saveBtn = styleButton(Button(this).apply {
            text = tr("save_settings")
            setOnClickListener {
                prefs.edit()
                    .putString("mode",
                        if (modeGroup.checkedRadioButtonId == 102) "anythingllm" else "lmstudio")
                    .putString("host", hostField.text.toString().trim())
                    .putString("port", portField.text.toString().trim())
                    .putString("token", tokenField.text.toString().trim())
                    .putString("model", modelField.text.toString().trim())
                    .putString("allmPort", allmPortField.text.toString().trim())
                    .putString("apiKey", apiKeyField.text.toString().trim())
                    .putString("slug", slugField.text.toString().trim())
                    .putString("allmAuthMode",
                        if (authGroup.checkedRadioButtonId == 103) "qr" else "api")
                    .putString("systemPrompt", systemField.text.toString().trim())
                    .putFloat("speechRate", speechRate)
                    .apply()
                refreshImageEnabled()
                refreshSubtitle()
                status(tr("saved"))
                saveStatusView?.text = tr("saved")
                saveStatusView?.postDelayed(
                    { saveStatusView?.text = "" }, 3000)
            }
        }, "#00838F")
        settingsBox.addView(heading(tr("common")))
        settingsBox.addView(label(tr("sys_prompt_opt")))
        val systemRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }
        systemField.layoutParams = LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        systemRow.addView(systemField)
        sysMicBtn = ImageButton(this).apply {
            val micId = resources.getIdentifier(
                "ic_mic", "drawable", packageName)
            if (micId != 0) setImageResource(micId)
            setColorFilter(Color.WHITE)
            contentDescription = tr("sys_voice")
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#2E7D32"))
            }
            setPadding(dp(14), dp(14), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                dp(52), dp(52)).apply { leftMargin = dp(8) }
            setOnClickListener {
                listenTargetSystem = true
                startListening()
            }
        }
        systemRow.addView(sysMicBtn)
        settingsBox.addView(systemRow)
        settingsStatusView = TextView(this).apply {
            text = ""
            textSize = 14f
            setTextColor(Color.parseColor("#FFCC80"))
            setPadding(dp(2), dp(4), dp(2), dp(8))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        settingsBox.addView(settingsStatusView)
        // 読み上げ速度（既定1.6倍、選択即保存）
        speechRate = prefs.getFloat("speechRate", 1.6f)
        val rates = listOf(0.8f, 1.0f, 1.2f, 1.4f, 1.6f, 1.8f, 2.0f)
        val rateRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(8))
        }
        rateRow.addView(TextView(this).apply { text = tr("speech_rate"); textSize = 15f; setTextColor(Color.WHITE) })
        val rateSpinner = Spinner(this).apply {
            adapter = object : ArrayAdapter<String>(this@MainActivity,
                android.R.layout.simple_spinner_item,
                rates.map { tr("rate_x").format(it) }) {
                override fun getView(position: Int, convertView: android.view.View?,
                                     parent: android.view.ViewGroup): android.view.View {
                    val v = super.getView(position, convertView, parent)
                    (v as? TextView)?.setTextColor(Color.WHITE)
                    return v
                }
                override fun getDropDownView(position: Int,
                                             convertView: android.view.View?,
                                             parent: android.view.ViewGroup): android.view.View {
                    val v = super.getDropDownView(position, convertView, parent)
                    (v as? TextView)?.apply { setTextColor(Color.WHITE); setBackgroundColor(Color.parseColor("#263238")) }
                    return v
                }
            }.apply {
                setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
            setSelection(rates.indexOfFirst { it == speechRate }.let { if (it < 0) 4 else it })
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?,
                                            position: Int, id: Long) {
                    speechRate = rates[position]
                    prefs.edit().putFloat("speechRate", speechRate).apply()
                    tts?.setSpeechRate(speechRate)
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
        }
        rateSpinner.setPopupBackgroundDrawable(
            ColorDrawable(Color.parseColor("#263238")))
        rateSpinner.setBackgroundColor(Color.parseColor("#263238"))
        rateRow.addView(rateSpinner)
        settingsBox.addView(rateRow)
        saveStatusView = TextView(this).apply {
            text = ""
            textSize = 14f
            setTextColor(Color.parseColor("#A5D6A7"))
            setPadding(dp(2), dp(4), dp(2), dp(8))
        }
        autoSendCheck = CheckBox(this).apply {
            text = tr("auto_send")
            setTextColor(Color.WHITE)
            buttonTintList = ColorStateList.valueOf(Color.parseColor("#80CBC4"))
            isChecked = prefs.getBoolean("autoSend", false)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("autoSend", checked).apply()
            }
        }
        settingsBox.addView(autoSendCheck)
        voiceStatusCheck = CheckBox(this).apply {
            text = tr("voice_status")
            setTextColor(Color.WHITE)
            buttonTintList = ColorStateList.valueOf(
                Color.parseColor("#80CBC4"))
            isChecked = prefs.getBoolean("voiceStatus", true)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("voiceStatus", checked).apply()
            }
        }
        settingsBox.addView(voiceStatusCheck)
        offlineStatusView = TextView(this).apply {
            text = tr("offline_checking")
            textSize = 13f
            setTextColor(Color.parseColor("#9FB3C8"))
            setPadding(dp(2), dp(2), dp(2), dp(10))
        }
        settingsBox.addView(offlineStatusView)
        val testBtn = styleButton(Button(this).apply {
            text = tr("conn_test")
            setOnClickListener { testConnection() }
        }, "#6A1B9A")
        settingsBox.addView(testBtn)
        testStatusView = TextView(this).apply {
            text = ""
            textSize = 14f
            setTextColor(Color.parseColor("#FFCC80"))
            setPadding(dp(2), dp(4), dp(2), dp(8))
        }
        settingsBox.addView(testStatusView)
        val licenseBtn = styleButton(Button(this).apply {
            text = tr("license")
            setOnClickListener { showLicense() }
        }, "#37474F")
        val versionView = TextView(this).apply {
            val ver = try {
                packageManager.getPackageInfo(packageName, 0)
                    .versionName ?: ""
            } catch (e: Exception) { "" }
            text = tr("app_name") + " v$ver / © 2026 Komae"
            textSize = 11f
            setTextColor(Color.parseColor("#8A97A8"))
            gravity = Gravity.CENTER
            setPadding(dp(2), dp(2), dp(2), dp(2))
        }
        settingsFooter = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(2))
        }
        saveBtn.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(48))
        settingsFooter.addView(saveBtn)
        settingsFooter.addView(saveStatusView)
        val footerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        licenseBtn.layoutParams = LinearLayout.LayoutParams(
            0, dp(40), 1f)
        footerRow.addView(licenseBtn)
        versionView.layoutParams = LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        footerRow.addView(versionView)
        settingsFooter.addView(footerRow)
        // 設定欄は項目が多く画面高を超えるため、スクロール可能にする
        // （開いている間は会話表示と高さを分け合う）
        settingsScroll = ScrollView(this).apply {
            addView(settingsBox)
            isFillViewport = false
            clipToPadding = false
            setPadding(0, dp(8), 0, dp(8))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
            visibility = android.view.View.GONE
        }
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(2), 0, dp(6))
        }
        val titleBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            )
        }
        titleBox.addView(TextView(this).apply {
            text = tr("app_name")
            textSize = 20f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.parseColor("#F2F5F9"))
        })
        subtitleView = TextView(this).apply {
            text = tr("subtitle_lm")
            textSize = 12f
            setTextColor(Color.parseColor("#8A97A8"))
        }
        titleBox.addView(subtitleView)
        val appIcon = ImageView(this).apply {
            val iconId = resources.getIdentifier(
                "ic_launcher", "mipmap", packageName)
            if (iconId != 0) setImageResource(iconId)
            contentDescription = null
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(42))
                .apply { rightMargin = dp(10) }
        }
        topRow.addView(appIcon)
        topRow.addView(titleBox)
        topRowView = topRow
        val settingsToggle = ImageButton(this).apply {
            val gearId = resources.getIdentifier(
                "ic_gear", "drawable", packageName)
            if (gearId != 0) setImageResource(gearId)
            else setImageResource(android.R.drawable.ic_menu_preferences)
            setColorFilter(Color.parseColor("#D7DEE8"))
            contentDescription = tr("settings")
            background = rounded("#1D232E", 14, "#2B3342")
            setPadding(dp(12), dp(12), dp(12), dp(12))
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
            setOnClickListener {
                setSettingsOpen(
                    settingsPane.visibility != android.view.View.VISIBLE)
            }
        }
        gearBtnView = settingsToggle
        topRow.addView(settingsToggle)
        root.addView(topRow)
        val contentRow = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        root.addView(contentRow)
        settingsPane = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
            visibility = android.view.View.GONE
        }
        settingsPane.addView(TextView(this).apply {
            text = tr("settings")
            textSize = 20f
            setTextColor(Color.WHITE)
            setPadding(dp(18), dp(8), dp(2), dp(4))
        })
        settingsPane.addView(settingsScroll)
        settingsPane.addView(settingsFooter)
        contentRow.addView(settingsPane)
        mainPane = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        contentRow.addView(mainPane)
        leftPane = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        rightPane = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        row0View = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        statusView = TextView(this).apply {
            textSize = 13f
            setTextIsSelectable(true)
            setTextColor(Color.parseColor("#FFCC80"))
            setPadding(dp(2), dp(4), dp(2), dp(4))
        }

        chatView = TextView(this).apply {
            setText("", TextView.BufferType.EDITABLE)
            textSize = 17f
            setTextIsSelectable(true)
            movementMethod = LinkMovementMethod.getInstance()
            setTextColor(Color.parseColor("#EDF1F6"))
            setLinkTextColor(Color.parseColor("#82B1FF"))
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setLineSpacing(0f, 1.15f)
        }
        scroll = ScrollView(this).apply {
            background = rounded("#141922", 16, "#232B38")
            addView(chatView)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            ).apply {
                topMargin = dp(6)
                bottomMargin = dp(10)
            }
        }

        input = EditText(this).apply {
            hint = tr("prompt_hint")
            textSize = 16f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#8A97A8"))
            background = rounded("#1D232E", 12, "#2B3342")
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setSingleLine(false)
            minLines = 1
            maxLines = 4
            gravity = Gravity.TOP or Gravity.START
            isVerticalScrollBarEnabled = true
            layoutParams = LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val sendBtn = styleButton(Button(this).apply {
            text = tr("send")
            minWidth = dp(72)
            minimumWidth = dp(72)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(52)
            ).apply { leftMargin = dp(8) }
            setOnClickListener {
                val t = input.text.toString().trim()
                if (t.isNotEmpty() && send(t)) {
                    input.setText("")
                    hideKeyboard()
                }
            }
        }, "#1565C0")
        val promptHistoryBtn = styleButton(Button(this).apply {
            text = tr("history")
            textSize = 14f
            setSingleLine(true)
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(52)
            ).apply { leftMargin = dp(8) }
            setOnClickListener { showPromptHistory() }
        }, "#5E35B1")
        agentCheck.setPadding(0, dp(2), 0, dp(6))
        sendBtnView = sendBtn
        historyBtnView = promptHistoryBtn
        threadBtn = styleButton(Button(this).apply {
            text = threadButtonLabel()
            textSize = 12f
            setPadding(dp(8), 0, dp(8), 0)
            gravity = Gravity.CENTER
            includeFontPadding = false
            setSingleLine(false)
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            setOnClickListener { showThreadPicker() }
        }, "#00695C")
        threadBtn?.isEnabled = modeGroup.checkedRadioButtonId == 102
        threadBtn?.alpha = if (threadBtn?.isEnabled == true) 1f else 0.4f
        val row1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row1.addView(input)
        row1.addView(promptHistoryBtn)
        row1.addView(sendBtn)
        row1View = row1

        fun rowButton(label: String, hex: String, onClick: () -> Unit): Button =
            styleButton(Button(this).apply {
                text = label
                textSize = 15f
                setSingleLine(true)
                setPadding(dp(8), dp(10), dp(8), dp(10))
                // 文字拡大時や長いラベルでも切れないよう自動縮小する
                setAutoSizeTextTypeUniformWithConfiguration(
                    10, 15, 1, TypedValue.COMPLEX_UNIT_SP)
                minHeight = dp(56)
                layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f)
                setOnClickListener { onClick() }
            }, hex)
        micBtn = ImageButton(this).apply {
            val micId = resources.getIdentifier(
                "ic_mic", "drawable", packageName)
            if (micId != 0) setImageResource(micId)
            setColorFilter(Color.WHITE)
            contentDescription = tr("speak")
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#2E7D32"))
            }
            setPadding(dp(14), dp(14), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(dp(56), dp(56))
            setOnClickListener { listenTargetSystem = false; startListening() }
        }
        imageBtn = ImageButton(this).apply {
            val imgId = resources.getIdentifier(
                "ic_image", "drawable", packageName)
            if (imgId != 0) setImageResource(imgId)
            setColorFilter(Color.WHITE)
            contentDescription = tr("attach_image")
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#455A64"))
            }
            setPadding(dp(14), dp(14), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(dp(52), dp(52))
            setOnClickListener { showImagePicker() }
        }
        val stopBtn = rowButton(tr("stop_speech"), "#BF360C") { activeStreamer?.stopSpeech(); tts?.stop() }
        val clearBtn = rowButton(tr("clear"), "#616161") {
            history.clear()
            chatView.setText("", TextView.BufferType.EDITABLE)
            activeStreamer?.invalidate()
            activeStreamer = null
            status(tr("cleared"))
        }
        stopBtnView = stopBtn
        clearBtnView = clearBtn
        for (b in listOf(stopBtn, clearBtn)) {
            (b.layoutParams as? LinearLayout.LayoutParams)?.leftMargin =
                dp(8)
        }
        val row2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            weightSum = 3f
            setPadding(0, dp(8), 0, 0)
        }
        row2.addView(micBtn)
        row2.addView(stopBtn)
        row2.addView(clearBtn)
        row2View = row2
        mainViews = listOfNotNull(scroll, agentCheck, threadBtn, row1, row2)
        layoutForOrientation(
            resources.configuration.orientation ==
                android.content.res.Configuration.ORIENTATION_LANDSCAPE)

        // 回転では破棄しない（ManifestのconfigChanges）。
        // それでも再生成された場合に備え、表示内容を戻す
        if (savedInstanceState != null) {
            savedInstanceState.getString("chatText")?.let {
                chatView.setText(it, TextView.BufferType.EDITABLE)
            }
            savedInstanceState.getString("inputText")?.let {
                input.setText(it)
                input.setSelection(it.length)
            }
            savedInstanceState.getString("statusText")?.let {
                statusView.text = it
            }
        }

        setContentView(root)
        refreshImageEnabled()
        refreshSubtitle()
        tts = TextToSpeech(this, this)
        checkOfflineSupport()
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
        }
    }

    private fun refreshOfflineStatus() {
        offlineStatusView?.text =
            String.format(tr("offline_line"), recogOfflineText, ttsOfflineText)
    }

    private fun checkOfflineSupport() {
        if (android.os.Build.VERSION.SDK_INT >= 31 &&
            SpeechRecognizer.isRecognitionAvailable(this)) {
            try {
                val rec = SpeechRecognizer.createSpeechRecognizer(this)
                val intent = Intent(
                    RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLocale().toLanguageTag())
                }
                rec.checkRecognitionSupport(intent,
                    java.util.concurrent.Executors.newSingleThreadExecutor(),
                    object : android.speech.RecognitionSupportCallback {
                        override fun onSupportResult(
                            support: android.speech.RecognitionSupport) {
                            val langs = support.installedOnDeviceLanguages
                            recogOfflineText = if (langs.any {
                                    it.startsWith(speechLocale().language) })
                                tr("offline_ok") else tr("offline_ng")
                            runOnUiThread { refreshOfflineStatus() }
                            rec.destroy()
                        }
                        override fun onError(error: Int) {
                            recogOfflineText = tr("unknown")
                            runOnUiThread { refreshOfflineStatus() }
                            rec.destroy()
                        }
                    })
            } catch (e: Exception) {
                recogOfflineText = tr("unknown")
                refreshOfflineStatus()
            }
        } else {
            recogOfflineText = tr("unknown")
            refreshOfflineStatus()
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.setSpeechRate(speechRate)
            val r = tts?.setLanguage(speechLocale())
            if (r == TextToSpeech.LANG_MISSING_DATA ||
                r == TextToSpeech.LANG_NOT_SUPPORTED) {
                status(tr("tts_no_data_lang"))
            }
            val voice = tts?.voice
            ttsOfflineText = when {
                voice == null -> tr("unknown")
                voice.isNetworkConnectionRequired -> tr("offline_ng")
                else -> tr("offline_ok")
            }
            refreshOfflineStatus()
        } else {
            status(tr("tts_init_fail"))
        }
    }

    private val clearStatus = Runnable { statusView.text = "" }
    private fun status(s: String) {
        statusView.text = s
        statusView.removeCallbacks(clearStatus)
        statusView.postDelayed(clearStatus, 30000)
        if (listenTargetSystem && ::settingsStatusView.isInitialized) settingsStatusView.text = s
    }

    // 接続テストの結果は、ボタンのすぐ下にも出す
    private fun statusTest(s: String) {
        status(s)
        if (::testStatusView.isInitialized) {
            testStatusView.text = s
            testStatusView.removeCallbacks(clearTestStatus)
            testStatusView.postDelayed(clearTestStatus, 30000)
        }
    }
    private val clearTestStatus = Runnable {
        if (::testStatusView.isInitialized) testStatusView.text = ""
    }

    // 同梱OSS（ZXing core、Kotlin標準ライブラリ。いずれもApache License 2.0）の表記
    private fun showLicense() {
        val licenseText = try {
            assets.open("licenses/Apache-2.0.txt")
                .bufferedReader(Charsets.UTF_8).readText()
        } catch (e: Exception) {
            tr("license_unread")
        }
        val polyText = try {
            assets.open("licenses/PolyForm-Noncommercial-1.0.0.txt")
                .bufferedReader(Charsets.UTF_8).readText()
        } catch (e: Exception) { "" }
        val text = "Local LLM Voice\nCopyright 2026 Komae\nLicensed under PolyForm Noncommercial 1.0.0\n\n" + polyText + "\n\n" + tr("license_intro") +
            "ZXing core 3.5.3\n" +
            "https://github.com/zxing/zxing\n" +
            "Licensed under the Apache License, Version 2.0\n\n" +
            "Kotlin standard library 1.9.24\n" +
            "Copyright 2010-2023 JetBrains s.r.o and respective authors and developers\n" +
            "https://kotlinlang.org\n" +
            "Licensed under the Apache License, Version 2.0\n\n" +
            licenseText
        val body = TextView(this).apply {
            this.text = text
            textSize = 13f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#141922"))
            setPadding(32, 28, 32, 28)
            setTextIsSelectable(true)
        }
        val scrollView = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#141922"))
            addView(body)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle(tr("license"))
            .setView(scrollView)
            .setNegativeButton(tr("close"), null)
            .create()
        dialog.show()
        dialog.window?.setBackgroundDrawable(
            ColorDrawable(Color.parseColor("#212121")))
        dialog.findViewById<TextView>(android.R.id.title)
            ?.setTextColor(Color.WHITE)
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
            ?.setTextColor(Color.parseColor("#80CBC4"))
    }


    // ストリーミング応答を逐次表示し、文が確定するたびに読み上げる
    private inner class ReplyStreamer {
        @Volatile private var latest = ""
        @Volatile private var speechStopped = false
        @Volatile private var invalidated = false
        private var uiPending = false
        private var finished = false
        private var contentStart = -1
        private var contentEnd = -1
        private var spokenUpTo = 0
        private var lastProcessed = ""
        private var spokeAny = false

        // UIスレッドで呼ぶ。返答の差し替え領域を確保する
        fun begin() {
            val label = SpannableStringBuilder()
            label.append("LLM: ")
            label.setSpan(ForegroundColorSpan(Color.parseColor("#A5D6A7")),
                0, label.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            label.setSpan(StyleSpan(Typeface.BOLD), 0, label.length,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            chatView.append(label)
            contentStart = chatView.text.length
            contentEnd = contentStart
            chatView.append("\n\n")
            scroll.post { scroll.fullScroll(android.view.View.FOCUS_DOWN) }
        }

        fun stopSpeech() { speechStopped = true }

        // 表示クリア・スレッド切替後、古い領域への書き込みと読み上げを止める
        fun invalidate() { invalidated = true; speechStopped = true }

        // 受信スレッドから呼ぶ。全文（累積）を受け取り、表示と読み上げを進める
        fun update(fullText: String) {
            latest = fullText
            synchronized(this) {
                if (uiPending) return
                uiPending = true
            }
            runOnUiThread {
                synchronized(this) { uiPending = false }
                if (finished || invalidated) return@runOnUiThread
                reconcile(latest)
                // 受信中・回収中もMarkdown描画する（未閉じの記号はそのまま出る）
                replaceContent(renderMarkdown(latest))
                scroll.post { scroll.fullScroll(android.view.View.FOCUS_DOWN) }
                speakReady(latest, flushAll = false)
                lastProcessed = latest
            }
        }

        // 完了時: Markdown描画へ差し替え、残りの文も読み上げる
        fun finish(finalText: String) {
            runOnUiThread {
                if (invalidated) return@runOnUiThread
                finished = true
                latest = finalText
                reconcile(finalText)
                replaceContent(renderMarkdown(finalText))
                speakReady(finalText, flushAll = true)
                lastProcessed = finalText
                scroll.post { scroll.fullScroll(android.view.View.FOCUS_DOWN) }
            }
        }

        // 失敗時: 受信済み分があればMarkdown描画して残りを読み上げ、
        // 何も受信していなければ確保した領域を取り除く
        fun fail() {
            runOnUiThread {
                if (invalidated) return@runOnUiThread
                finished = true
                val text = latest.trim()
                if (text.isEmpty()) {
                    val editable = chatView.text as? android.text.Editable
                    if (editable != null && contentStart >= 5) {
                        // "LLM: " と末尾の空行ごと消す
                        editable.delete(contentStart - 5,
                            minOf(contentEnd + 2, editable.length))
                    }
                } else {
                    replaceContent(renderMarkdown(text))
                    speakReady(latest, flushAll = true)
                }
            }
        }

        // 最終全文が受信済み断片と食い違う場合、読み上げ済み位置を
        // 共通部分まで戻し、欠けた部分を読み上げ直す
        private fun reconcile(newText: String) {
            if (spokenUpTo == 0 || lastProcessed.isEmpty()) return
            val oldTrimmed = lastProcessed.trim()
            val newTrimmed = newText.trim()
            if (oldTrimmed == newTrimmed) {
                // 空白だけの差なら読み上げ直さない
                val spokenTrimmed = lastProcessed
                    .substring(0, minOf(spokenUpTo, lastProcessed.length))
                    .trim().length
                if (spokenTrimmed >= oldTrimmed.length) {
                    spokenUpTo = newText.length
                }
                return
            }
            var common = 0
            val maxCommon = minOf(oldTrimmed.length, newTrimmed.length)
            while (common < maxCommon &&
                oldTrimmed[common] == newTrimmed[common]) common++
            val spokenTrimmed = lastProcessed
                .substring(0, minOf(spokenUpTo, lastProcessed.length))
                .trim().length
            if (common < spokenTrimmed) {
                val leadingWs = newText.length - newText.trimStart().length
                spokenUpTo = leadingWs + common
            }
        }

        private fun replaceContent(content: CharSequence) {
            val editable = chatView.text as? android.text.Editable ?: return
            if (contentStart < 0 || contentEnd > editable.length) return
            editable.replace(contentStart, contentEnd, content)
            contentEnd = contentStart + content.length
        }

        // 句点・感嘆符・疑問符・改行で確定した文をTTSキューへ入れる
        private fun speakReady(text: String, flushAll: Boolean) {
            if (speechStopped) { spokenUpTo = text.length; return }
            while (spokenUpTo < text.length) {
                var idx = -1
                for (i in spokenUpTo until text.length) {
                    val c = text[i]
                    if (c == '。' || c == '！' || c == '？' ||
                        c == '!' || c == '?' || c == '\n') { idx = i; break }
                }
                if (idx < 0) break
                val sentence = text.substring(spokenUpTo, idx + 1)
                spokenUpTo = idx + 1
                speakSentence(sentence)
                if (speechStopped) { spokenUpTo = text.length; return }
            }
            if (flushAll && spokenUpTo < text.length) {
                val rest = text.substring(spokenUpTo)
                spokenUpTo = text.length
                speakSentence(rest)
            }
        }

        private fun speakSentence(raw: String) {
            if (speechStopped) return
            val speech = stripMarkdownForSpeech(raw).trim()
            if (speech.isEmpty()) return
            tts?.setSpeechRate(speechRate)
            // 最初の文で前回の読み上げを止め、以降はキューへ積む
            val mode = if (spokeAny) TextToSpeech.QUEUE_ADD
                       else TextToSpeech.QUEUE_FLUSH
            spokeAny = true
            tts?.speak(speech, mode, null, "reply-${utteranceSeq++}")
        }
    }

    private fun speakStatus(text: String) {
        if (!::voiceStatusCheck.isInitialized ||
            !voiceStatusCheck.isChecked) return
        tts?.setSpeechRate(speechRate)
        tts?.playSilentUtterance(600, TextToSpeech.QUEUE_FLUSH,
            "status-silence")
        tts?.speak(text, TextToSpeech.QUEUE_ADD, null,
            "status-${System.currentTimeMillis()}")
    }

    private fun appendChat(who: String, text: String) {
        val sb = SpannableStringBuilder()
        val labelStart = sb.length
        sb.append("$who: ")
        sb.setSpan(ForegroundColorSpan(Color.parseColor(
            if (who == tr("you")) "#64B5F6" else "#A5D6A7")),
            labelStart, sb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.setSpan(StyleSpan(Typeface.BOLD), labelStart, sb.length,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        if (who == tr("you")) {
            val start = sb.length
            sb.append(text)
            sb.setSpan(ForegroundColorSpan(Color.parseColor("#BBDEFB")),
                start, sb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        } else {
            sb.append(renderMarkdown(text))
        }
        sb.append("\n\n")
        chatView.append(sb)
        scroll.post { scroll.fullScroll(android.view.View.FOCUS_DOWN) }
    }

    // ---- 簡易Markdown描画（外部ライブラリなし） ----

    private fun spanRange(sb: SpannableStringBuilder, start: Int, end: Int,
                          vararg spans: Any) {
        if (end <= start) return
        for (s in spans) sb.setSpan(s, start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
    }

    // 通常文字は暗背景で読める白系を明示する（TextView既定色に頼らない）
    private fun appendPlain(sb: SpannableStringBuilder, text: String) {
        val start = sb.length
        sb.append(text)
        spanRange(sb, start, sb.length,
            ForegroundColorSpan(Color.parseColor("#EEEEEE")))
    }

    // インライン要素（太字・斜体・コード・リンク等）を解釈して追加する
    private fun appendInline(sb: SpannableStringBuilder, text: String) {
        val patterns = listOf(
            Regex("""!\[([^\]]*)\]\(([^)\s]+)[^)]*\)""") to "image",
            Regex("""\[([^\]]+)\]\(([^)\s]+)[^)]*\)""") to "link",
            Regex("""`([^`]+)`""") to "code",
            Regex("""\*\*([^*]+)\*\*""") to "bold",
            Regex("""__([^_]+)__""") to "bold",
            Regex("""~~([^~]+)~~""") to "strike",
            Regex("""\*([^*\n]+)\*""") to "italic",
            Regex("""(?<![A-Za-z0-9])_([^_\n]+)_(?![A-Za-z0-9])""") to "italic",
            Regex("""https?://\S+""") to "url"
        )
        var rest = text
        while (rest.isNotEmpty()) {
            var best: MatchResult? = null
            var bestKind = ""
            for ((re, kind) in patterns) {
                val m = re.find(rest) ?: continue
                if (best == null || m.range.first < best.range.first ||
                    (m.range.first == best.range.first &&
                        m.range.last > best.range.last)) {
                    best = m; bestKind = kind
                }
            }
            if (best == null) { appendPlain(sb, rest); break }
            if (best.range.first > 0)
                appendPlain(sb, rest.substring(0, best.range.first))
            val start = sb.length
            when (bestKind) {
                "image" -> {
                    val alt = best.groupValues[1].ifEmpty { tr("image_alt") }
                    sb.append("[$alt]")
                    spanRange(sb, start, sb.length,
                        ForegroundColorSpan(Color.parseColor("#B0BEC5")))
                }
                "link" -> {
                    appendInline(sb, best.groupValues[1])
                    spanRange(sb, start, sb.length,
                        URLSpan(best.groupValues[2]),
                        ForegroundColorSpan(Color.parseColor("#82B1FF")),
                        UnderlineSpan())
                }
                "url" -> {
                    // 末尾の句読点はリンクに含めない
                    val raw = best.value
                    val url = raw.trimEnd('。', '、', ')', '）', ']', '」')
                    sb.append(url)
                    spanRange(sb, start, sb.length,
                        URLSpan(url),
                        ForegroundColorSpan(Color.parseColor("#82B1FF")),
                        UnderlineSpan())
                    if (url.length < raw.length) appendPlain(sb, raw.substring(url.length))
                }
                "code" -> {
                    sb.append(best.groupValues[1])
                    spanRange(sb, start, sb.length,
                        TypefaceSpan("monospace"),
                        BackgroundColorSpan(Color.parseColor("#263238")),
                        ForegroundColorSpan(Color.parseColor("#FFCC80")))
                }
                "bold" -> {
                    appendInline(sb, best.groupValues[1])
                    spanRange(sb, start, sb.length, StyleSpan(Typeface.BOLD))
                }
                "italic" -> {
                    appendInline(sb, best.groupValues[1])
                    spanRange(sb, start, sb.length, StyleSpan(Typeface.ITALIC))
                }
                "strike" -> {
                    appendInline(sb, best.groupValues[1])
                    spanRange(sb, start, sb.length, StrikethroughSpan())
                }
            }
            rest = rest.substring(best.range.last + 1)
        }
    }

    // 表のセル用: インライン記号だけを取り除く
    private fun stripInlineMarks(s: String): String {
        var r = s
        r = Regex("""!\[([^\]]*)\]\([^)]*\)""").replace(r, "$1")
        r = Regex("""\[([^\]]+)\]\([^)]*\)""").replace(r, "$1")
        r = r.replace("**", "").replace("__", "").replace("~~", "")
            .replace("`", "").replace("*", "")
        return r.trim()
    }

    private fun renderMarkdown(src: String): SpannableStringBuilder {
        val sb = SpannableStringBuilder()
        val lines = src.replace("\r\n", "\n").replace('\r', '\n').split("\n")
        var inCode = false
        var first = true
        var idx = 0
        while (idx < lines.size) {
            val raw = lines[idx]
            idx++
            val line = raw.trimEnd()
            // コードブロックの開始・終了
            if (Regex("""^\s*(```|~~~)""").containsMatchIn(line)) {
                inCode = !inCode
                continue
            }
            if (!first) sb.append("\n")
            first = false
            if (inCode) {
                val start = sb.length
                sb.append(if (line.isEmpty()) " " else line)
                spanRange(sb, start, sb.length,
                    TypefaceSpan("monospace"),
                    BackgroundColorSpan(Color.parseColor("#263238")),
                    ForegroundColorSpan(Color.parseColor("#ECEFF1")),
                    RelativeSizeSpan(0.9f))
                continue
            }
            if (line.isBlank()) continue
            // 水平線
            if (Regex("""^\s*([-*_])(\s*\1){2,}\s*$""").matches(line)) {
                val start = sb.length
                sb.append("──────────")
                spanRange(sb, start, sb.length,
                    ForegroundColorSpan(Color.parseColor("#9E9E9E")))
                continue
            }
            // 表: 連続する行をまとめて列位置を揃える（等幅＋空白詰め）
            // 区切り行（|---|---|）は表示せず、見出し行は太字＋下線代わりの罫線
            if (line.contains('|')) {
                fun isSeparator(s: String) = s.contains('-') &&
                    Regex("""^\s*\|?[\s:|-]+\|?\s*$""").matches(s)
                fun cells(s: String): List<String> =
                    s.trim().removePrefix("|").removeSuffix("|")
                        .split('|').map { stripInlineMarks(it.trim()) }
                fun dispWidth(s: String): Int =
                    s.fold(0) { acc, c -> acc + if (c.code in 0x1100..0x115F ||
                        c.code in 0x2E80..0xA4CF || c.code in 0xAC00..0xD7A3 ||
                        c.code in 0xF900..0xFAFF || c.code in 0xFE30..0xFE4F ||
                        c.code in 0xFF00..0xFF60 || c.code in 0xFFE0..0xFFE6) 2 else 1 }
                // 表の行を先読みで集める
                val rows = mutableListOf<List<String>>()
                var hasHeader = false
                if (!isSeparator(line)) rows.add(cells(line))
                while (idx < lines.size) {
                    val next = lines[idx].trimEnd()
                    if (!next.contains('|')) break
                    idx++
                    if (isSeparator(next)) {
                        if (rows.size == 1) hasHeader = true
                        continue
                    }
                    rows.add(cells(next))
                }
                if (rows.isEmpty()) {
                    if (sb.isNotEmpty() && sb.last() == '\n')
                        sb.delete(sb.length - 1, sb.length)
                    continue
                }
                val cols = rows.maxOf { it.size }
                val widths = IntArray(cols) { c ->
                    rows.maxOf { r -> if (c < r.size) dispWidth(r[c]) else 0 }
                }
                rows.forEachIndexed { r, row ->
                    if (r > 0) sb.append("\n")
                    val start = sb.length
                    for (c in 0 until cols) {
                        if (c > 0) sb.append(" │ ")
                        val cell = if (c < row.size) row[c] else ""
                        sb.append(cell)
                        if (c < cols - 1) {
                            sb.append(" ".repeat(
                                (widths[c] - dispWidth(cell)).coerceAtLeast(0)))
                        }
                    }
                    spanRange(sb, start, sb.length,
                        TypefaceSpan("monospace"),
                        RelativeSizeSpan(0.85f),
                        ForegroundColorSpan(Color.parseColor("#EEEEEE")))
                    if (hasHeader && r == 0) {
                        spanRange(sb, start, sb.length,
                            StyleSpan(Typeface.BOLD),
                            ForegroundColorSpan(Color.parseColor("#A5D6A7")))
                        sb.append("\n")
                        val sepStart = sb.length
                        for (c in 0 until cols) {
                            if (c > 0) sb.append("─┼─")
                            sb.append("─".repeat(widths[c].coerceAtLeast(1)))
                        }
                        spanRange(sb, sepStart, sb.length,
                            TypefaceSpan("monospace"),
                            RelativeSizeSpan(0.85f),
                            ForegroundColorSpan(Color.parseColor("#9E9E9E")))
                    }
                }
                continue
            }
            // 見出し
            val heading = Regex("""^(#{1,6})\s+(.*)$""").find(line.trim())
            if (heading != null) {
                val level = heading.groupValues[1].length
                val start = sb.length
                appendInline(sb, heading.groupValues[2])
                val scale = when (level) { 1 -> 1.5f; 2 -> 1.35f; 3 -> 1.2f; else -> 1.1f }
                spanRange(sb, start, sb.length,
                    StyleSpan(Typeface.BOLD),
                    RelativeSizeSpan(scale),
                    ForegroundColorSpan(Color.parseColor("#A5D6A7")))
                continue
            }
            // 引用
            val quote = Regex("""^\s*>\s?(.*)$""").find(line)
            if (quote != null) {
                val start = sb.length
                sb.append("│ ")
                appendInline(sb, quote.groupValues[1])
                spanRange(sb, start, sb.length,
                    ForegroundColorSpan(Color.parseColor("#B0BEC5")),
                    StyleSpan(Typeface.ITALIC))
                continue
            }
            // 箇条書き（チェックボックス含む）
            val bullet = Regex("""^(\s*)[-*+]\s+(.*)$""").find(line)
            if (bullet != null) {
                val indent = bullet.groupValues[1].length / 2
                var body = bullet.groupValues[2]
                var mark = "・"
                val check = Regex("""^\[([ xX])\]\s+(.*)$""").find(body)
                if (check != null) {
                    mark = if (check.groupValues[1].lowercase() == "x") "☑" else "☐"
                    body = check.groupValues[2]
                }
                sb.append("　".repeat(indent))
                appendPlain(sb, "$mark ")
                appendInline(sb, body)
                continue
            }
            // 番号付きリスト（番号保持）
            val numbered = Regex("""^(\s*)(\d+[.)])\s+(.*)$""").find(line)
            if (numbered != null) {
                val indent = numbered.groupValues[1].length / 2
                sb.append("　".repeat(indent))
                appendPlain(sb, "${numbered.groupValues[2]} ")
                appendInline(sb, numbered.groupValues[3])
                continue
            }
            // 通常の段落
            appendInline(sb, line.trim())
        }
        return sb
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (::chatView.isInitialized) {
            outState.putString("chatText", chatView.text.toString())
        }
        if (::input.isInitialized) {
            outState.putString("inputText", input.text.toString())
        }
        if (::statusView.isInitialized) {
            outState.putString("statusText", statusView.text.toString())
        }
    }

    private fun setListeningUi(on: Boolean) {
        listening = on
        micBtn.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor(if (on) "#C62828" else "#2E7D32"))
        }
        micBtn.contentDescription = if (on) tr("listening") else tr("speak")
        if (!on) {
            micBtn.animate().cancel(); micBtn.scaleX = 1f; micBtn.scaleY = 1f
            micBtn.setPadding((14 * resources.displayMetrics.density).toInt(), (14 * resources.displayMetrics.density).toInt(), (14 * resources.displayMetrics.density).toInt(), (14 * resources.displayMetrics.density).toInt())
            sysMicBtn?.setPadding((14 * resources.displayMetrics.density).toInt(), (14 * resources.displayMetrics.density).toInt(), (14 * resources.displayMetrics.density).toInt(), (14 * resources.displayMetrics.density).toInt())
        }
        sysMicBtn?.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor(if (on) "#C62828" else "#2E7D32"))
        }
    }

    // 認識終了を知らせる: 低い通知音＋バイブレーション
    private fun notifyRecognitionFinished() {
        try {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 200)
            Handler(Looper.getMainLooper()).postDelayed({ tone.release() }, 400)
        } catch (e: Exception) { /* 音が出なくても続行 */ }
        try {
            val vib = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vib?.vibrate(VibrationEffect.createOneShot(150, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (e: Exception) { /* 同上 */ }
    }

    private fun startListening(retry: Boolean = false) {
        if (listening) {
            // 認識中にタップされたら終了する（結果はonResults/onErrorで返る）
            stopRequested = true
            status(tr("recog_stopping"))
            recognizer?.stopListening()
            return
        }
        if (!retry) stopRequested = false
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
            status(tr("mic_perm"))
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status(tr("recog_unavail"))
            return
        }
        // 破棄と再作成を繰り返すと、切断が終わる前に次を開始して
        // エラー11（サーバー切断）になることがあるため、使い回す
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        }
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                setListeningUi(true)
                status(tr("listening_status"))
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {
                val level = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                runOnUiThread {
                    val scale = 0.7f + level * 0.6f
                    for (btn in listOfNotNull(micBtn, sysMicBtn)) {
                        btn.scaleType = android.widget.ImageView.ScaleType.MATRIX
                        val m = android.graphics.Matrix()
                        val d = btn.drawable
                        val dw = d.intrinsicWidth.toFloat(); val dh = d.intrinsicHeight.toFloat()
                        m.setScale(scale, scale)
                        m.postTranslate((btn.width - btn.paddingLeft - btn.paddingRight - dw * scale) / 2f, (btn.height - btn.paddingTop - btn.paddingBottom - dh * scale) / 2f)
                        btn.imageMatrix = m
                    }
                }
            }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { status(tr("recognizing")) }
            override fun onError(error: Int) {
                setListeningUi(false)
                recognizer?.cancel()
                // 切断（11）・使用中（8）は少し待って1回だけ自動で再開する。
                // 自分で終了を押した場合と、聞き取れなかった場合は再開しない
                if ((error == SpeechRecognizer.ERROR_SERVER_DISCONNECTED ||
                        error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) &&
                    !retry && !stopRequested) {
                    status(tr("recog_restarting"))
                    Handler(Looper.getMainLooper()).postDelayed({
                        if (!listening && !stopRequested) {
                            startListening(retry = true)
                        }
                    }, 500)
                    return
                }
                notifyRecognitionFinished()
                status(when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        tr("recog_none")
                    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                    SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                        tr("recog_lang_unavail").format(error)
                    else -> tr("recog_error_code").format(error)
                })
            }
            override fun onResults(results: Bundle?) {
                val list = results?.getStringArrayList(
                    SpeechRecognizer.RESULTS_RECOGNITION)
                val text = list?.firstOrNull()?.trim().orEmpty()
                setListeningUi(false)
                notifyRecognitionFinished()
                if (text.isEmpty()) {
                    status(tr("recog_none"))
                } else {
                    // カーソル位置に挿入する（なければ末尾に追加）
                    val target = if (listenTargetSystem) systemField else input
                    val cur = target.text.toString()
                    val selStart = target.selectionStart
                    val selEnd = target.selectionEnd
                    val pos = if (selStart in 0..cur.length) selStart
                        else cur.length
                    val end = if (selEnd in pos..cur.length) selEnd else pos
                    val before = cur.substring(0, pos)
                    val sep = if (before.isNotEmpty() &&
                        !before.last().isWhitespace() &&
                        before.last() !in "。、！？!?・…") " " else ""
                    val merged = before + sep + text +
                        cur.substring(end)
                    val cursor = pos + sep.length + text.length
                    if (!listenTargetSystem && autoSendCheck.isChecked) {
                        status(tr("recog_done_send"))
                        if (send(merged.trim())) {
                            input.setText("")
                        } else {
                            input.setText(merged)
                            input.setSelection(cursor)
                        }
                    } else {
                        target.setText(merged)
                        target.setSelection(cursor)
                        status(if (listenTargetSystem)
                            tr("recog_done_sys")
                        else
                            tr("recog_done_input"))
                    }
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLocale().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 3000L)
        }
        setListeningUi(true)
        status(tr("listening_status"))
        recognizer?.startListening(intent)
    }

    // ストリーミング結果。warningは異常終了・途中切れの理由（正常時はnull）
    private class StreamResult(val text: String, val warning: String?)

    // ---- AnythingLLM: ストリーミング（SSE）＋失敗時1回だけ通常送信で再送 ----

    private fun openPost(url: String, body: JSONObject, auth: String,
                         accept: String,
                         extraHeaders: Map<String, String> = emptyMap()): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("Accept", accept)
        conn.setRequestProperty("Accept-Encoding", "identity")
        // 古いkeep-alive接続の再利用による connection abort を避ける
        conn.setRequestProperty("Connection", "close")
        conn.useCaches = false
        if (auth.isNotEmpty()) {
            conn.setRequestProperty("Authorization", "Bearer $auth")
        }
        for ((k, v) in extraHeaders) conn.setRequestProperty(k, v)
        conn.connectTimeout = 10000
        conn.readTimeout = 600000
        conn.doOutput = true
        conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        return conn
    }



    // ---- 生ソケットHTTP/1.1（ストリーミング受信専用） ----
    // HttpURLConnectionの接続再利用・内部バッファ起因の切断を避けるため、
    // ストリーミングPOSTだけ手書きHTTPで受信する。chunked転送に対応。
    private class RawResponse(val code: Int, val reader: BufferedReader,
                              val socket: Socket) {
        fun close() { try { socket.close() } catch (e: Exception) { /* 閉じるだけなので無視 */ } }
    }

    private class ChunkedInputStream(private val input: BufferedInputStream)
        : InputStream() {
        private var remaining = 0
        private var done = false
        private fun readLineRaw(): String {
            val sb = StringBuilder()
            while (true) {
                val c = input.read()
                if (c < 0 || c == '\n'.code) break
                if (c != '\r'.code) sb.append(c.toChar())
            }
            return sb.toString()
        }
        private fun nextChunk(): Boolean {
            if (done) return false
            val sizeLine = readLineRaw().trim().substringBefore(';')
            val size = sizeLine.toIntOrNull(16) ?: 0
            if (size <= 0) {
                // トレーラーを空行まで読み捨てる
                while (true) { if (readLineRaw().isEmpty()) break }
                done = true
                return false
            }
            remaining = size
            return true
        }
        override fun read(): Int {
            if (remaining == 0 && !nextChunk()) return -1
            val c = input.read()
            if (c < 0) { done = true; return -1 }
            remaining--
            if (remaining == 0) readLineRaw() // チャンク末尾のCRLF
            return c
        }
        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            if (remaining == 0 && !nextChunk()) return -1
            val n = input.read(b, off, minOf(len, remaining))
            if (n < 0) { done = true; return -1 }
            remaining -= n
            if (remaining == 0) readLineRaw()
            return n
        }
    }

    private class LimitedInputStream(private val input: InputStream,
                                     private var remaining: Long)
        : InputStream() {
        override fun read(): Int {
            if (remaining <= 0) return -1
            val c = input.read()
            if (c >= 0) remaining--
            return c
        }
        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (remaining <= 0) return -1
            val n = input.read(b, off, minOf(len.toLong(), remaining).toInt())
            if (n > 0) remaining -= n
            return n
        }
    }

    private fun rawPost(url: String, body: JSONObject, auth: String,
                        accept: String,
                        extraHeaders: Map<String, String> = emptyMap()): RawResponse {
        val uri = URI(url)
        val host = uri.host ?: throw IllegalArgumentException(tr("invalid_host").format(url))
        val useTls = uri.scheme?.lowercase() == "https"
        val port = if (uri.port > 0) uri.port else if (useTls) 443 else 80
        val path = (uri.rawPath.ifEmpty { "/" }) +
            (uri.rawQuery?.let { "?$it" } ?: "")
        val payload = body.toString().toByteArray(Charsets.UTF_8)
        val socket: Socket = if (useTls) {
            javax.net.ssl.SSLSocketFactory.getDefault().createSocket()
        } else {
            Socket()
        }
        socket.tcpNoDelay = true
        socket.keepAlive = true
        socket.connect(InetSocketAddress(host, port), 10000)
        if (socket is javax.net.ssl.SSLSocket) socket.startHandshake()
        socket.soTimeout = 600000
        val head = StringBuilder()
        head.append("POST $path HTTP/1.1\r\n")
        head.append("Host: $host:$port\r\n")
        head.append("Content-Type: application/json\r\n")
        head.append("Accept: $accept\r\n")
        head.append("Accept-Encoding: identity\r\n")
        head.append("Connection: close\r\n")
        if (auth.isNotEmpty()) head.append("Authorization: Bearer $auth\r\n")
        for ((k, v) in extraHeaders) {
            require(!k.contains('\r') && !k.contains('\n') &&
                !v.contains('\r') && !v.contains('\n')) {
                tr("invalid_header")
            }
            head.append("$k: $v\r\n")
        }
        head.append("Content-Length: ${payload.size}\r\n\r\n")
        val out = socket.getOutputStream()
        out.write(head.toString().toByteArray(Charsets.UTF_8))
        out.write(payload)
        out.flush()
        val input = BufferedInputStream(socket.getInputStream())
        fun readLineRaw(): String {
            val sb = StringBuilder()
            while (true) {
                val c = input.read()
                if (c < 0 || c == '\n'.code) break
                if (c != '\r'.code) sb.append(c.toChar())
            }
            return sb.toString()
        }
        val statusLine = readLineRaw()
        val code = statusLine.split(' ').getOrNull(1)?.toIntOrNull()
            ?: throw IllegalStateException(tr("http_unparseable").format(statusLine))
        val headers = mutableMapOf<String, String>()
        while (true) {
            val line = readLineRaw()
            if (line.isEmpty()) break
            val i = line.indexOf(':')
            if (i > 0) headers[line.substring(0, i).trim().lowercase()] =
                line.substring(i + 1).trim()
        }
        val bodyStream: InputStream = when {
            headers["transfer-encoding"]?.contains("chunked") == true ->
                ChunkedInputStream(input)
            headers["content-length"] != null ->
                LimitedInputStream(input,
                    headers["content-length"]?.toLongOrNull() ?: 0L)
            else -> input
        }
        return RawResponse(code,
            BufferedReader(InputStreamReader(bodyStream, Charsets.UTF_8)),
            socket)
    }


    // ---- AnythingLLMスレッド選択 ----

    private fun threadButtonLabel(): String =
        tr("thread_select") + ": " + selectedThreadName.ifEmpty { tr("default_thread") }

    private fun updateThreadButton() {
        threadBtn?.text = threadButtonLabel()
    }

    // 選択中スレッドが現在のワークスペースのものか確認する。
    // ワークスペースが変わっていたら既定スレッド扱いにする。
    private fun effectiveThreadSlug(workspaceSlug: String): String =
        if (threadWorkspaceSlug == workspaceSlug) selectedThreadSlug else ""

    private fun allmBase(host: String, port: String, slug: String,
                         threadSlug: String): String {
        val base = "http://$host:$port/api/v1/workspace/${Uri.encode(slug)}"
        return if (threadSlug.isEmpty()) base
               else "$base/thread/${Uri.encode(threadSlug)}"
    }

    private fun httpGetText(url: String, apiKey: String,
                            extraHeaders: Map<String, String> = emptyMap()): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "GET"
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("Accept-Encoding", "identity")
            conn.setRequestProperty("Connection", "close")
            conn.useCaches = false
            if (apiKey.isNotEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer $apiKey")
            }
            for ((k, v) in extraHeaders) conn.setRequestProperty(k, v)
            conn.connectTimeout = 10000
            conn.readTimeout = 30000
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream
                         else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)
                ?.readText().orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException(
                    tr("server_error").format(code, text.take(200)))
            }
            return text
        } finally {
            conn.disconnect()
        }
    }

    private fun httpPostText(url: String, body: JSONObject,
                             apiKey: String,
                             extraHeaders: Map<String, String> = emptyMap()): String {
        val conn = openPost(url, body, apiKey, "application/json", extraHeaders)
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream
                         else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)
                ?.readText().orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException(
                    tr("server_error").format(code, text.take(200)))
            }
            return text
        } finally {
            conn.disconnect()
        }
    }

    private class ThreadItem(val slug: String, val name: String)

    // スレッドJSONの形式差（threads/data配列、slug/name/title等）を吸収する
    private fun threadItemFromObj(o: JSONObject): ThreadItem? {
        val slug = listOf("slug", "threadSlug", "thread_slug")
            .firstNotNullOfOrNull { k ->
                o.optString(k).takeIf { it.isNotEmpty() }
            } ?: return null
        val name = listOf("name", "title", "threadName")
            .firstNotNullOfOrNull { k ->
                o.optString(k).takeIf { it.isNotEmpty() }
            } ?: slug
        return ThreadItem(slug, name)
    }

    // GET /api/v1/workspaces の応答から、slugが一致するワークスペースの
    // threads配列を取り出す。ワークスペースが無ければ例外で知らせる。
    private fun parseThreadList(json: String,
                                workspaceSlug: String): List<ThreadItem> {
        val out = mutableListOf<ThreadItem>()
        fun fromArray(a: JSONArray?) {
            if (a == null) return
            for (i in 0 until a.length()) {
                val o = a.optJSONObject(i) ?: continue
                threadItemFromObj(o)?.let { out.add(it) }
            }
        }
        val trimmed = json.trimStart()
        if (trimmed.startsWith("[")) {
            // 素の配列が返った場合もワークスペース一覧として扱う
            val arr = JSONArray(json)
            var found = false
            for (i in 0 until arr.length()) {
                val ws = arr.optJSONObject(i) ?: continue
                if (ws.optString("slug") == workspaceSlug) {
                    found = true
                    fromArray(ws.optJSONArray("threads"))
                    break
                }
            }
            if (!found) throw IllegalStateException(
                tr("ws_not_found").format(workspaceSlug))
        } else {
            val o = JSONObject(json)
            val workspaces = o.optJSONArray("workspaces")
            if (workspaces != null) {
                var found = false
                for (i in 0 until workspaces.length()) {
                    val ws = workspaces.optJSONObject(i) ?: continue
                    if (ws.optString("slug") == workspaceSlug) {
                        found = true
                        fromArray(ws.optJSONArray("threads"))
                        break
                    }
                }
                if (!found) throw IllegalStateException(
                    tr("ws_not_found").format(workspaceSlug))
            } else {
                // 形式が想定と違う場合の保険
                for (key in listOf("threads", "data", "items", "results")) {
                    fromArray(o.optJSONArray(key))
                    if (out.isNotEmpty()) break
                }
                if (out.isEmpty()) {
                    o.optJSONObject("workspace")?.let { ws ->
                        fromArray(ws.optJSONArray("threads"))
                    }
                }
            }
        }
        return out.distinctBy { it.slug }
    }

    // 新規スレッド作成の応答からスレッドを取り出す（入れ子も探す）
    private fun parseCreatedThread(json: String): ThreadItem? {
        fun search(o: JSONObject, depth: Int): ThreadItem? {
            threadItemFromObj(o)?.let { return it }
            if (depth <= 0) return null
            for (key in listOf("thread", "data", "result")) {
                o.optJSONObject(key)?.let { search(it, depth - 1) }
                    ?.let { return it }
            }
            val arr = o.optJSONArray("threads")
            if (arr != null && arr.length() > 0) {
                arr.optJSONObject(0)?.let { return threadItemFromObj(it) }
            }
            return null
        }
        return try {
            val trimmed = json.trimStart()
            if (trimmed.startsWith("[")) {
                val arr = JSONArray(json)
                if (arr.length() > 0) arr.optJSONObject(0)
                    ?.let { threadItemFromObj(it) } else null
            } else search(JSONObject(json), 3)
        } catch (e: Exception) { null }
    }

    private fun selectThread(workspaceSlug: String, slug: String,
                             name: String) {
        val changed = slug != effectiveThreadSlug(workspaceSlug) ||
            threadWorkspaceSlug != workspaceSlug
        selectedThreadSlug = slug
        selectedThreadName = name.ifEmpty { tr("default_thread") }
        threadWorkspaceSlug = workspaceSlug
        getSharedPreferences("settings", MODE_PRIVATE).edit()
            .putString("threadSlug", selectedThreadSlug)
            .putString("threadName", selectedThreadName)
            .putString("threadWorkspaceSlug", threadWorkspaceSlug)
            .apply()
        updateThreadButton()
        if (changed) {
            // スレッドが変わったら表示とローカル履歴を切り替える
            // （システムプロンプトも新しいスレッドの初回に送り直す）
            history.clear()
            chatView.setText("", TextView.BufferType.EDITABLE)
            activeStreamer?.invalidate()
            activeStreamer = null
        }
        status(tr("thread_selected").format(selectedThreadName))
    }

    private fun showThreadPicker() {
        if (modeGroup.checkedRadioButtonId != 102) {
            status(tr("thread_allm_only"))
            return
        }
        if (qrMode()) {
            showMobileThreadPicker()
            return
        }
        val host = hostField.text.toString().trim()
        val port = allmPortField.text.toString().trim().ifEmpty { "3001" }
        val apiKey = apiKeyField.text.toString().trim()
        val slug = slugField.text.toString().trim()
        if (host.isEmpty()) {
            status(tr("enter_host"))
            return
        }
        if (slug.isEmpty()) {
            status(tr("enter_slug"))
            return
        }
        status(tr("thread_list_loading"))
        thread {
            try {
                val url = "http://$host:$port/api/v1/workspaces"
                val threads = parseThreadList(httpGetText(url, apiKey), slug)
                runOnUiThread {
                    showThreadDialog(slug, threads) {
                        createThread(host, port, apiKey, slug)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status(tr("thread_list_fail").format(describeError(e,
                            "http://$host:$port/api/v1/workspaces")))
                }
            }
        }
    }

    private fun showThreadDialog(slug: String, threads: List<ThreadItem>,
                                 createAction: () -> Unit) {
        val current = effectiveThreadSlug(slug)
        // 先頭が既定スレッド、末尾が新規スレッド
        val labels = mutableListOf<String>()
        labels.add((if (current.isEmpty()) "✓ " else "") + tr("default_thread"))
        for (t in threads) {
            labels.add((if (t.slug == current) "✓ " else "") + t.name)
        }
        labels.add(tr("new_thread"))
        val listView = ListView(this).apply {
            setBackgroundColor(Color.parseColor("#141922"))
            divider = ColorDrawable(Color.parseColor("#424242"))
            dividerHeight = 1
        }
        listView.adapter = object : ArrayAdapter<String>(this,
            android.R.layout.simple_list_item_1, labels) {
            override fun getView(position: Int, convertView: android.view.View?,
                                 parent: android.view.ViewGroup): android.view.View {
                val v = super.getView(position, convertView, parent)
                (v as? TextView)?.apply {
                    setTextColor(Color.WHITE)
                    setBackgroundColor(Color.parseColor("#141922"))
                    textSize = 16f
                    setPadding(32, 28, 32, 28)
                }
                return v
            }
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle(tr("thread_select"))
            .setView(listView)
            .setNegativeButton(tr("close"), null)
            .create()
        listView.setOnItemClickListener { _, _, position, _ ->
            dialog.dismiss()
            when {
                position == 0 -> selectThread(slug, "", tr("default_thread"))
                position == labels.size - 1 -> createAction()
                else -> {
                    val t = threads[position - 1]
                    selectThread(slug, t.slug, t.name)
                }
            }
        }
        // 長押しでスレッドを削除する（既定スレッドは削除できない）
        listView.setOnItemLongClickListener { _, _, position, _ ->
            if (position in 1 until labels.size - 1) {
                val t = threads[position - 1]
                confirmDeleteThread(slug, t) { dialog.dismiss() }
                true
            } else {
                false
            }
        }
        dialog.show()
        dialog.window?.setBackgroundDrawable(
            ColorDrawable(Color.parseColor("#212121")))
        dialog.findViewById<TextView>(android.R.id.title)
            ?.setTextColor(Color.WHITE)
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
            ?.setTextColor(Color.parseColor("#80CBC4"))
        status(tr("thread_selected_longpress").format(
            if (current.isEmpty()) tr("default_thread")
            else threads.firstOrNull { it.slug == current }?.name
                ?: selectedThreadName))
    }

    private fun confirmDeleteThread(
        slug: String, item: ThreadItem, onDeleted: () -> Unit
    ) {
        val dialog = AlertDialog.Builder(this)
            .setTitle(tr("thread_delete_title"))
            .setMessage(tr("thread_delete_msg").format(item.name))
            .setPositiveButton(tr("delete")) { _, _ ->
                deleteThread(slug, item, onDeleted)
            }
            .setNegativeButton(tr("cancel"), null)
            .create()
        dialog.show()
        dialog.window?.setBackgroundDrawable(
            ColorDrawable(Color.parseColor("#212121")))
        dialog.findViewById<TextView>(android.R.id.title)
            ?.setTextColor(Color.WHITE)
        dialog.findViewById<TextView>(android.R.id.message)
            ?.setTextColor(Color.parseColor("#EEEEEE"))
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            ?.setTextColor(Color.parseColor("#EF9A9A"))
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
            ?.setTextColor(Color.parseColor("#80CBC4"))
    }

    private fun deleteThread(
        slug: String, item: ThreadItem, onDeleted: () -> Unit
    ) {
        status(tr("thread_deleting"))
        thread {
            try {
                val prefs = getSharedPreferences("settings", MODE_PRIVATE)
                val apiKey = prefs.getString("apiKey", "") ?: ""
                val encSlug = java.net.URLEncoder.encode(slug, "UTF-8")
                    .replace("+", "%20")
                val encThread = java.net.URLEncoder.encode(
                    item.slug, "UTF-8").replace("+", "%20")
                // 削除はDeveloper API（APIキー）を使う。QR連携中でも
                // 保存済みAPIキーがあればそれを使う。なければWeb側の
                // 削除経路を試す（単一ユーザー・パスワードなしの場合に通る）
                if (apiKey.isNotEmpty()) {
                    val origin = if (mobileBaseUrl.isNotEmpty()) {
                        mobileBaseUrl.removeSuffix("/api/mobile")
                    } else {
                        val host = prefs.getString("host", "") ?: ""
                        val port = prefs.getString("allmPort", "3001")
                            ?: "3001"
                        "http://$host:$port"
                    }
                    httpDelete(
                        "$origin/api/v1/workspace/$encSlug" +
                            "/thread/$encThread", apiKey, emptyMap())
                } else if (mobileBaseUrl.isNotEmpty()) {
                    val origin = mobileBaseUrl.removeSuffix("/api/mobile")
                    httpDelete(
                        "$origin/api/workspace/$encSlug" +
                            "/thread/$encThread", "", mobileHeaders())
                } else {
                    throw IllegalStateException(
                        tr("thread_delete_need_key"))
                }
                runOnUiThread {
                    onDeleted()
                    if (selectedThreadSlug == item.slug) {
                        selectThread(slug, "", tr("default_thread"))
                    }
                    status(tr("thread_deleted").format(item.name))
                    showThreadPicker()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status(tr("thread_delete_fail").format(e.message))
                }
            }
        }
    }

    private fun httpDelete(
        url: String, auth: String,
        extraHeaders: Map<String, String>
    ) {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "DELETE"
        conn.connectTimeout = 10000
        conn.readTimeout = 30000
        if (auth.isNotEmpty()) {
            conn.setRequestProperty("Authorization", "Bearer $auth")
        }
        for ((k, v) in extraHeaders) conn.setRequestProperty(k, v)
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                val err = try {
                    conn.errorStream?.bufferedReader(Charsets.UTF_8)
                        ?.readText().orEmpty()
                } catch (e: Exception) { "" }
                throw IllegalStateException(
                    tr("server_error").format(code, err.take(120)))
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun createThread(host: String, port: String, apiKey: String,
                             slug: String) {
        status(tr("new_thread_creating"))
        thread {
            try {
                val url = allmBase(host, port, slug, "") + "/thread/new"
                val resp = httpPostText(url, JSONObject(), apiKey)
                val item = parseCreatedThread(resp)
                    ?: throw IllegalStateException(
                        tr("new_thread_unread").format(resp.take(200)))
                runOnUiThread { selectThread(slug, item.slug, item.name) }
            } catch (e: Exception) {
                runOnUiThread {
                    status(tr("new_thread_fail").format(describeError(e,
                            allmBase(host, port, slug, "") + "/thread/new")))
                }
            }
        }
    }

    // ---- AnythingLLM QR連携（公式モバイル用API） ----
    // QRコードは http://<host>:<port>/api/mobile?t=<一時トークン> 形式。
    // 登録で端末トークンを受け取り、PC側の承認後に
    // workspaces / new-thread / stream-chat 等のコマンドを使う。

    private fun qrMode(): Boolean =
        ::authGroup.isInitialized && authGroup.checkedRadioButtonId == 103

    private fun qrStatusText(): String {
        if (mobileDeviceToken.isEmpty() || mobileBaseUrl.isEmpty()) {
            return tr("qr_status_none")
        }
        val authority = try {
            Uri.parse(mobileBaseUrl).authority ?: mobileBaseUrl
        } catch (e: Exception) {
            mobileBaseUrl
        }
        val ws = mobileWorkspaceName.ifEmpty { mobileWorkspaceSlug }
        return if (ws.isEmpty()) {
            tr("qr_status_no_ws").format(authority)
        } else {
            tr("qr_status_ws").format(authority, ws)
        }
    }

    private fun updateQrUi() {
        if (::qrStatusView.isInitialized) qrStatusView.text = qrStatusText()
        val paired = mobileDeviceToken.isNotEmpty()
        if (::workspaceBtn.isInitialized) {
            workspaceBtn.isEnabled = paired
            workspaceBtn.alpha = if (paired) 1f else 0.4f
        }
        if (::unlinkBtn.isInitialized) {
            unlinkBtn.isEnabled = paired
            unlinkBtn.alpha = if (paired) 1f else 0.4f
        }
    }

    private fun encodeImage(src: android.graphics.Bitmap): String {
        val maxSide = 1024
        val scale = minOf(1f, maxSide.toFloat() /
            maxOf(src.width, src.height).toFloat())
        val bmp = if (scale < 1f) android.graphics.Bitmap
            .createScaledBitmap(src,
                (src.width * scale).toInt().coerceAtLeast(1),
                (src.height * scale).toInt().coerceAtLeast(1), true)
            else src
        val out = java.io.ByteArrayOutputStream()
        bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, out)
        return android.util.Base64.encodeToString(
            out.toByteArray(), android.util.Base64.NO_WRAP)
    }

    private fun showImagePicker() {
        val items = arrayOf(tr("camera"), tr("choose_photo"),
            tr("remove_attach"))
        val dialog = AlertDialog.Builder(this)
            .setTitle(tr("attach_image"))
            .setItems(items) { _, which ->
                when (which) {
                    0 -> startActivityForResult(
                        Intent(android.provider.MediaStore
                            .ACTION_IMAGE_CAPTURE), 44)
                    1 -> startActivityForResult(
                        Intent(Intent.ACTION_GET_CONTENT).apply {
                            type = "image/*"
                        }, 43)
                    else -> {
                        pendingImageBase64 = null
                        imageBtn?.background =
                            GradientDrawable().apply {
                                shape = GradientDrawable.OVAL
                                setColor(Color.parseColor("#455A64"))
                            }
                        imageBtn?.setImageResource(resources.getIdentifier("ic_image", "drawable", packageName))
                        status(tr("attach_cancelled"))
                    }
                }
            }
            .setNegativeButton(tr("close"), null)
            .create()
        dialog.show()
        dialog.window?.setBackgroundDrawable(
            ColorDrawable(Color.parseColor("#212121")))
        dialog.findViewById<TextView>(android.R.id.title)
            ?.setTextColor(Color.WHITE)
    }

    private fun startQrScan() {
        if (checkSelfPermission(Manifest.permission.CAMERA) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), 2)
            status(tr("camera_perm_qr"))
            return
        }
        status(tr("qr_scan_prompt"))
        startActivityForResult(Intent(this, QrScanActivity::class.java), 42)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 2) {
            if (grantResults.firstOrNull() ==
                PackageManager.PERMISSION_GRANTED
            ) {
                startQrScan()
            } else {
                status(tr("camera_denied_qr"))
            }
        }
    }

    override fun onActivityResult(
        requestCode: Int, resultCode: Int, data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 43 || requestCode == 44) {
            if (resultCode != RESULT_OK) {
                status(tr("image_attach_cancelled"))
                return
            }
            try {
                val bmp = if (requestCode == 44) {
                    @Suppress("DEPRECATION")
                    data?.extras?.get("data") as? android.graphics.Bitmap
                } else {
                    val uri = data?.data
                    if (uri == null) null else
                        android.graphics.BitmapFactory.decodeStream(
                            contentResolver.openInputStream(uri))
                }
                if (bmp == null) {
                    status(tr("image_load_fail"))
                    return
                }
                pendingImageBase64 = encodeImage(bmp)
                imageBtn?.background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#FF9800"))
                }
                imageBtn?.setImageResource(resources.getIdentifier("ic_clip", "drawable", packageName))
                imageBtn?.contentDescription = tr("image_attached_cd")
                status(tr("attached"))
            } catch (e: Exception) {
                status(tr("image_load_fail_e").format(e.message))
            }
            return
        }
        if (requestCode != 42) return
        val text = data?.getStringExtra("qrText")?.trim().orEmpty()
        if (resultCode == RESULT_OK && text.isNotEmpty()) {
            confirmQrPairing(text)
        } else {
            status(tr("qr_scan_cancelled"))
        }
    }

    private fun confirmQrPairing(text: String) {
        val uri = try {
            Uri.parse(text)
        } catch (e: Exception) {
            null
        }
        val scheme = uri?.scheme?.lowercase().orEmpty()
        val host = uri?.host.orEmpty()
        val path = uri?.path.orEmpty().trimEnd('/')
        val regToken = uri?.getQueryParameter("t").orEmpty()
        if (uri == null || (scheme != "http" && scheme != "https") ||
            host.isEmpty() || path != "/api/mobile" || regToken.isEmpty()
        ) {
            status(tr("qr_not_allm"))
            return
        }
        if (host == "localhost" || host == "127.0.0.1" || host == "::1") {
            status(tr("qr_localhost"))
            return
        }
        val port = if (uri.port > 0) uri.port
                   else if (scheme == "https") 443 else 80
        val hostPart = if (host.contains(':')) "[$host]" else host
        val authority = if (uri.port > 0) "$hostPart:${uri.port}" else hostPart
        val baseUrl = "$scheme://$authority/api/mobile"
        val dialog = AlertDialog.Builder(this)
            .setTitle(tr("qr_link"))
            .setMessage(tr("qr_register_msg").format("$host:$port"))
            .setPositiveButton(tr("qr_register_btn")) { _, _ ->
                registerMobileDevice(baseUrl, regToken, host, port)
            }
            .setNegativeButton(tr("cancel"), null)
            .create()
        dialog.show()
        dialog.window?.setBackgroundDrawable(
            ColorDrawable(Color.parseColor("#212121")))
        dialog.findViewById<TextView>(android.R.id.message)
            ?.setTextColor(Color.WHITE)
        dialog.findViewById<TextView>(android.R.id.title)
            ?.setTextColor(Color.WHITE)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            ?.setTextColor(Color.parseColor("#80CBC4"))
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
            ?.setTextColor(Color.parseColor("#80CBC4"))
    }

    private fun mobileHeaders(): Map<String, String> =
        mapOf("x-anythingllm-mobile-device-token" to mobileDeviceToken)

    private fun registerMobileDevice(
        baseUrl: String, regToken: String, host: String, port: Int
    ) {
        status(tr("qr_registering"))
        thread {
            try {
                val deviceName = (Settings.Global.getString(
                    contentResolver, Settings.Global.DEVICE_NAME
                ) ?: Build.MODEL).ifEmpty { Build.MODEL }
                val body = JSONObject()
                    .put("deviceName", "$deviceName (${tr("app_name")})")
                    .put("deviceOs", "android")
                val resp = httpPostText(
                    "$baseUrl/register", body, regToken
                )
                val token = JSONObject(resp).optString("token")
                if (token.isEmpty()) {
                    throw IllegalStateException(
                        tr("qr_token_unread").format(resp.take(200)))
                }
                // 再連携時は、承認後に古い端末登録を片付ける
                oldMobileBaseUrl = mobileBaseUrl
                oldMobileDeviceToken = mobileDeviceToken
                val sameServer = mobileBaseUrl == baseUrl
                mobileBaseUrl = baseUrl
                mobileDeviceToken = token
                if (!sameServer) {
                    mobileWorkspaceSlug = ""
                    mobileWorkspaceName = ""
                }
                getSharedPreferences("settings", MODE_PRIVATE).edit()
                    .putString("mobileBaseUrl", mobileBaseUrl)
                    .putString("mobileDeviceToken", mobileDeviceToken)
                    .putString("mobileWorkspaceSlug", mobileWorkspaceSlug)
                    .putString("mobileWorkspaceName", mobileWorkspaceName)
                    .putString("mode", "anythingllm")
                    .putString("allmAuthMode", "qr")
                    .putString("host", host)
                    .putString("allmPort", port.toString())
                    .apply()
                runOnUiThread {
                    hostField.setText(host)
                    allmPortField.setText(port.toString())
                    modeGroup.check(102)
                    authGroup.check(103)
                    updateQrUi()
                    status(tr("qr_registered_approve"))
                }
                pollMobileApproval()
            } catch (e: Exception) {
                runOnUiThread {
                    status(tr("qr_register_fail").format(
                        describeError(e, "$baseUrl/register")))
                }
            }
        }
    }

    // PC側で承認されるまで auth を確認する（最大5分）
    private fun pollMobileApproval() {
        val generation = ++pairingGeneration
        pairingPolling = true
        thread {
            try {
                val deadline = System.currentTimeMillis() + 300_000
                while (generation == pairingGeneration &&
                    System.currentTimeMillis() < deadline) {
                    try {
                        httpGetText(
                            "$mobileBaseUrl/auth", "", mobileHeaders()
                        )
                        // 承認済み。古い端末登録があれば片付ける
                        val oldBase = oldMobileBaseUrl
                        val oldToken = oldMobileDeviceToken
                        if (oldToken.isNotEmpty() &&
                            oldToken != mobileDeviceToken &&
                            oldBase.isNotEmpty()
                        ) {
                            try {
                                httpPostText(
                                    "$oldBase/send/unregister-device",
                                    JSONObject(), "",
                                    mapOf(
                                        "x-anythingllm-mobile-device-token"
                                            to oldToken
                                    )
                                )
                            } catch (e: Exception) {
                                // 片付け失敗は連携自体に影響しない
                            }
                        }
                        oldMobileBaseUrl = ""
                        oldMobileDeviceToken = ""
                        val workspaces = fetchMobileWorkspaces()
                        runOnUiThread {
                            updateQrUi()
                            when {
                                workspaces.isEmpty() ->
                                    status(tr("qr_approved_no_ws"))
                                workspaces.size == 1 -> {
                                    selectMobileWorkspace(
                                        workspaces[0].slug,
                                        workspaces[0].name
                                    )
                                    status(tr("qr_done_ws").format(workspaces[0].name))
                                }
                                else -> {
                                    status(tr("qr_approved_choose"))
                                    showWorkspaceDialog(workspaces)
                                }
                            }
                        }
                        return@thread
                    } catch (e: Exception) {
                        val msg = e.message.orEmpty()
                        if (msg.contains("Device not found")) {
                            runOnUiThread {
                                status(tr("qr_device_not_found"))
                            }
                            return@thread
                        }
                        val remain = ((deadline -
                            System.currentTimeMillis()) / 1000)
                            .coerceAtLeast(0)
                        runOnUiThread {
                            status(tr("qr_wait_approve").format(remain))
                        }
                    }
                    try {
                        Thread.sleep(2000)
                    } catch (e: InterruptedException) {
                        return@thread
                    }
                }
                runOnUiThread {
                    status(tr("qr_wait_timeout"))
                }
            } finally {
                if (generation == pairingGeneration) pairingPolling = false
            }
        }
    }

    private class WorkspaceItem(val slug: String, val name: String)

    private fun fetchMobileWorkspaces(): List<WorkspaceItem> {
        val resp = httpPostText(
            "$mobileBaseUrl/send/workspaces", JSONObject(), "",
            mobileHeaders()
        )
        val arr = JSONObject(resp).optJSONArray("workspaces")
            ?: throw IllegalStateException(
                tr("ws_list_unread").format(resp.take(200)))
        val out = mutableListOf<WorkspaceItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val slug = o.optString("slug")
            if (slug.isEmpty()) continue
            out.add(WorkspaceItem(slug, o.optString("name").ifEmpty { slug }))
        }
        return out
    }

    private fun hideKeyboard() {
        val imm = getSystemService(
            android.content.Context.INPUT_METHOD_SERVICE)
            as? android.view.inputmethod.InputMethodManager
        val token = currentFocus?.windowToken
            ?: window.decorView.windowToken
        imm?.hideSoftInputFromWindow(token, 0)
        currentFocus?.clearFocus()
    }

    private fun setSettingsOpen(open: Boolean) {
        if (!::settingsScroll.isInitialized) return
        if (open) hideKeyboard()
        settingsScroll.visibility = android.view.View.VISIBLE
        if (::settingsPane.isInitialized) {
            settingsPane.visibility =
                if (open) android.view.View.VISIBLE
                else android.view.View.GONE
        }
        if (::mainPane.isInitialized) {
            mainPane.visibility =
                if (open) android.view.View.GONE
                else android.view.View.VISIBLE
        }
        if (::gearBtnView.isInitialized) {
            // 設定を開いている間は歯車を橙色にして分かるようにする
            gearBtnView.setColorFilter(Color.parseColor(
                if (open) "#FF9800" else "#D7DEE8"))
            gearBtnView.background = GradientDrawable().apply {
                setColor(Color.parseColor(
                    if (open) "#4E342E" else "#1D232E"))
                cornerRadius = 14 * resources.displayMetrics.density
                setStroke(2, Color.parseColor(
                    if (open) "#FF9800" else "#2B3342"))
            }
        }
    }

    override fun onConfigurationChanged(
        newConfig: android.content.res.Configuration
    ) {
        super.onConfigurationChanged(newConfig)
        if (::mainPane.isInitialized) {
            layoutForOrientation(
                newConfig.orientation ==
                    android.content.res.Configuration.ORIENTATION_LANDSCAPE)
        }
    }

    // 縦向きは1列。横向きは横長の表が見えるよう会話欄を全幅にし、
    // 操作は下の2行へ圧縮する
    private fun layoutForOrientation(landscape: Boolean) {
        val density = resources.displayMetrics.density
        fun dp(v: Int): Int = (v * density).toInt()
        val views = listOfNotNull(
            statusView, scroll, agentCheck, threadBtn,
            row0View, row1View, row2View, leftPane, rightPane,
            input, sendBtnView, historyBtnView,
            micBtn, imageBtn, stopBtnView, clearBtnView, gearBtnView)
        for (v in views) {
            (v.parent as? android.view.ViewGroup)?.removeView(v)
        }
        subtitleView.visibility =
            if (landscape) android.view.View.GONE
            else android.view.View.VISIBLE
        topRowView.visibility =
            if (landscape) android.view.View.GONE
            else android.view.View.VISIBLE
        if (landscape) {
            rootView.setPadding(dp(8), dp(6), dp(8), dp(6))
        } else {
            rootView.setPadding(dp(16), dp(12), dp(16), dp(12))
            gearBtnView.layoutParams =
                LinearLayout.LayoutParams(dp(48), dp(48))
            topRowView.addView(gearBtnView)
        }
        mainPane.orientation = LinearLayout.VERTICAL
        scroll.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ).apply {
            topMargin = dp(6)
            bottomMargin = dp(8)
        }
        mainPane.addView(statusView)
        mainPane.addView(scroll)
        if (landscape) {
            // 縦向きと同じ並び順のまま2行に収める
            // 1行目: @agent・スレッド・入力・履歴・送信
            agentCheck.text = tr("agent_send_short")
            input.minLines = 1
            agentCheck.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(48))
            threadBtn?.layoutParams = LinearLayout.LayoutParams(
                dp(190), dp(48)).apply {
                leftMargin = dp(8)
                bottomMargin = 0
            }
            input.layoutParams = LinearLayout.LayoutParams(
                0, dp(48), 1f).apply { leftMargin = dp(8) }
            historyBtnView.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(48)
            ).apply { leftMargin = dp(8) }
            sendBtnView.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(48)
            ).apply { leftMargin = dp(8) }
            micBtn.layoutParams = LinearLayout.LayoutParams(
                dp(48), dp(48)).apply { leftMargin = dp(8) }
            row0View.addView(agentCheck)
            threadBtn?.let { row0View.addView(it) }
            row0View.addView(input)
            imageBtn?.layoutParams = LinearLayout.LayoutParams(
                dp(48), dp(48)).apply { leftMargin = dp(8) }
            imageBtn?.let { row0View.addView(it) }
            row0View.addView(micBtn)
            row0View.addView(sendBtnView)
            // 2行目: 指示文履歴・表示クリア・読み上げ停止・歯車
            historyBtnView.layoutParams = LinearLayout.LayoutParams(
                0, dp(48), 1f)
            clearBtnView.layoutParams = LinearLayout.LayoutParams(
                0, dp(48), 1f).apply { leftMargin = dp(8) }
            stopBtnView.layoutParams = LinearLayout.LayoutParams(
                0, dp(48), 1f).apply { leftMargin = dp(8) }
            row2View.setPadding(0, dp(8), 0, 0)
            row2View.addView(historyBtnView)
            row2View.addView(clearBtnView)
            row2View.addView(stopBtnView)
            gearBtnView.layoutParams = LinearLayout.LayoutParams(
                dp(48), dp(48)).apply { leftMargin = dp(8) }
            row2View.addView(gearBtnView)
            mainPane.addView(row0View)
            mainPane.addView(row2View)
        } else {
            agentCheck.text = tr("agent_send")
            input.minLines = 3
            input.layoutParams = LinearLayout.LayoutParams(0, dp(132), 1f)
            threadBtn?.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52))
            rightPane.orientation = LinearLayout.VERTICAL
            rightPane.layoutParams = LinearLayout.LayoutParams(0, dp(132), 1f).apply { leftMargin = dp(8) }
            threadBtn?.let { rightPane.addView(it) }
            row1View.orientation = LinearLayout.HORIZONTAL
            row1View.gravity = Gravity.CENTER_VERTICAL
            row1View.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
            imageBtn?.layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
            imageBtn?.let { row1View.addView(it) }
            micBtn.layoutParams = LinearLayout.LayoutParams(dp(48), dp(48)).apply { leftMargin = dp(6) }
            row1View.addView(micBtn)
            sendBtnView.layoutParams = LinearLayout.LayoutParams(0, dp(52), 1f).apply { leftMargin = dp(6) }
            row1View.addView(sendBtnView)
            rightPane.addView(row1View)
            row0View.orientation = LinearLayout.HORIZONTAL
            row0View.addView(input)
            row0View.addView(rightPane)
            historyBtnView.layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f)
            clearBtnView.layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f).apply { leftMargin = dp(8) }
            stopBtnView.layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f).apply { leftMargin = dp(8) }
            row2View.setPadding(0, dp(8), 0, 0)
            row2View.addView(historyBtnView)
            row2View.addView(clearBtnView)
            row2View.addView(stopBtnView)
            agentCheck.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            mainPane.addView(agentCheck)
            mainPane.addView(row0View)
            mainPane.addView(row2View)
        }
    }

    private fun ensureSettingsVisible() {
        if (::settingsScroll.isInitialized) {
            setSettingsOpen(true)
            if (::workspaceBtn.isInitialized) {
                settingsScroll.post {
                    val y = workspaceBtn.top +
                        (workspaceBtn.parent as? android.view.View)?.top
                            .let { it ?: 0 }
                    settingsScroll.smoothScrollTo(0, maxOf(0, y - 24))
                }
            }
        }
    }

    private fun statusModel(msg: String) {
        if (::modelStatusView.isInitialized) modelStatusView.text = msg
        status(msg)
    }

    private fun showModelPicker() {
        val host = hostField.text.toString().trim()
        if (host.isEmpty()) {
            statusModel(tr("enter_host"))
            return
        }
        val port = portField.text.toString().trim().ifEmpty { "1234" }
        val token = tokenField.text.toString().trim()
        statusModel(tr("model_list_loading"))
        modelBtn.isEnabled = false
        modelBtn.text = tr("fetching")
        thread {
            try {
                val conn = URL("http://$host:$port/v1/models")
                    .openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                if (token.isNotEmpty()) {
                    conn.setRequestProperty(
                        "Authorization", "Bearer $token")
                }
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream
                    else conn.errorStream)
                    ?.bufferedReader()?.readText().orEmpty()
                if (code !in 200..299) {
                    throw RuntimeException("HTTP $code: $body")
                }
                val data = JSONObject(body).optJSONArray("data")
                val ids = mutableListOf<String>()
                if (data != null) {
                    for (i in 0 until data.length()) {
                        val id = data.optJSONObject(i)
                            ?.optString("id").orEmpty()
                        if (id.isNotEmpty()) ids.add(id)
                    }
                }
                // LM Studio独自APIで画像対応かどうかを取る（取れなければ表示なし）
                val visionIds = mutableSetOf<String>()
                try {
                    val c2 = URL("http://$host:$port/api/v1/models")
                        .openConnection() as HttpURLConnection
                    c2.requestMethod = "GET"
                    c2.connectTimeout = 8000
                    c2.readTimeout = 8000
                    if (token.isNotEmpty()) {
                        c2.setRequestProperty(
                            "Authorization", "Bearer $token")
                    }
                    if (c2.responseCode in 200..299) {
                        val b2 = c2.inputStream.bufferedReader()
                            .readText()
                        val root = JSONObject(b2)
                        val arr = root.optJSONArray("models")
                            ?: root.optJSONArray("data")
                        if (arr != null) {
                            for (i in 0 until arr.length()) {
                                val o = arr.optJSONObject(i)
                                    ?: continue
                                val id = o.optString("key")
                                    .ifEmpty { o.optString("id") }
                                val vision = o.optJSONObject(
                                    "capabilities")
                                    ?.optBoolean("vision", false)
                                    ?: false
                                if (id.isNotEmpty() && vision) {
                                    visionIds.add(id)
                                }
                            }
                        }
                    }
                } catch (e: Exception) { /* 表示なしで続行 */ }
                getSharedPreferences("settings", MODE_PRIVATE).edit()
                    .putStringSet("knownModelIds", ids.toSet())
                    .putStringSet("visionModelIds", visionIds)
                    .apply()
                runOnUiThread {
                    refreshImageEnabled()
                    modelBtn.isEnabled = true
                    modelBtn.text = tr("model_select")
                    if (ids.isEmpty()) {
                        statusModel(tr("model_none"))
                    } else {
                        showModelDialog(ids, visionIds)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    modelBtn.isEnabled = true
                    modelBtn.text = tr("model_select")
                    statusModel(tr("model_list_fail").format(describeError(e, "http://$host:$port/v1/models")))
                }
            }
        }
    }

    private fun refreshSubtitle() {
        if (!::subtitleView.isInitialized) return
        val allm = modeGroup.checkedRadioButtonId == 102
        subtitleView.text = if (!allm) {
            tr("subtitle_lm")
        } else {
            val ws = if (authGroup.checkedRadioButtonId == 103)
                mobileWorkspaceName
            else slugField.text.toString().trim()
            if (ws.isEmpty()) tr("subtitle_allm")
            else tr("subtitle_allm") + "(" + ws + ")"
        }
        subtitleView.maxLines = 1
        subtitleView.ellipsize =
            android.text.TextUtils.TruncateAt.END
    }

    private fun refreshImageEnabled() {
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        val lm = modeGroup.checkedRadioButtonId != 102
        val model = modelField.text.toString().trim()
        val known = prefs.getStringSet("knownModelIds", emptySet())
            ?: emptySet()
        val vision = prefs.getStringSet("visionModelIds", emptySet())
            ?: emptySet()
        val qr = !lm && authGroup.checkedRadioButtonId == 103
        val enabled = !qr && (!lm || model.isEmpty() ||
            model !in known || model in vision)
        imageBtn?.isEnabled = enabled
        imageBtn?.alpha = if (enabled) 1f else 0.35f
    }

    private fun showModelDialog(ids: List<String>,
        visionIds: Set<String> = emptySet()) {
        val current = modelField.text.toString().trim()
        val labels = ids.map {
            (if (it == current) "✓ " else "") + it +
                (if (it in visionIds) tr("vision") else "")
        }
        val listView = ListView(this).apply {
            setBackgroundColor(Color.parseColor("#141922"))
            divider = ColorDrawable(Color.parseColor("#424242"))
            dividerHeight = 1
        }
        listView.adapter = object : ArrayAdapter<String>(
            this, android.R.layout.simple_list_item_1, labels
        ) {
            override fun getView(
                position: Int, convertView: android.view.View?,
                parent: android.view.ViewGroup
            ): android.view.View {
                val v = super.getView(position, convertView, parent)
                (v as? TextView)?.apply {
                    setTextColor(Color.WHITE)
                    setBackgroundColor(Color.parseColor("#141922"))
                    textSize = 16f
                    setPadding(32, 28, 32, 28)
                }
                return v
            }
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle(tr("model_select"))
            .setView(listView)
            .setNegativeButton(tr("close"), null)
            .create()
        listView.setOnItemClickListener { _, _, position, _ ->
            modelField.setText(ids[position])
            refreshImageEnabled()
            dialog.dismiss()
            statusModel(tr("model_selected").format(ids[position]))
        }
        dialog.show()
        dialog.window?.setBackgroundDrawable(
            ColorDrawable(Color.parseColor("#212121")))
        dialog.findViewById<TextView>(android.R.id.title)
            ?.setTextColor(Color.WHITE)
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
            ?.setTextColor(Color.parseColor("#80CBC4"))
    }

    private fun showApiWorkspacePicker(btn: Button) {
        val host = hostField.text.toString().trim()
        val port = allmPortField.text.toString().trim()
            .ifEmpty { "3001" }
        val apiKey = apiKeyField.text.toString().trim()
        if (host.isEmpty() || apiKey.isEmpty()) {
            apiWorkspaceStatusView?.text =
                tr("enter_host_apikey")
            return
        }
        btn.isEnabled = false
        btn.text = tr("fetching")
        apiWorkspaceStatusView?.text = ""
        thread {
            try {
                val conn = URL("http://$host:$port/api/v1/workspaces")
                    .openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                conn.setRequestProperty(
                    "Authorization", "Bearer $apiKey")
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream
                    else conn.errorStream)
                    ?.bufferedReader()?.readText().orEmpty()
                if (code !in 200..299) {
                    throw RuntimeException("HTTP $code: $body")
                }
                val arr = JSONObject(body).optJSONArray("workspaces")
                val items = mutableListOf<WorkspaceItem>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val slug = o.optString("slug")
                        if (slug.isNotEmpty()) items.add(
                            WorkspaceItem(slug,
                                o.optString("name").ifEmpty { slug }))
                    }
                }
                runOnUiThread {
                    btn.isEnabled = true
                    btn.text = tr("ws_select")
                    if (items.isEmpty()) {
                        apiWorkspaceStatusView?.text =
                            tr("ws_none")
                    } else {
                        showApiWorkspaceDialog(items)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    btn.isEnabled = true
                    btn.text = tr("ws_select")
                    apiWorkspaceStatusView?.text =
                        tr("fetch_fail").format(describeError(
                            e, "http://$host:$port/api/v1/workspaces"))
                }
            }
        }
    }

    private fun showApiWorkspaceDialog(items: List<WorkspaceItem>) {
        val current = slugField.text.toString().trim()
        val labels = items.map {
            (if (it.slug == current) "✓ " else "") +
                "${it.name}（${it.slug}）"
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(tr("ws_select"))
            .setItems(labels) { _, which ->
                slugField.setText(items[which].slug)
                apiWorkspaceStatusView?.text =
                    tr("selected_name").format(items[which].name)
            }
            .setNegativeButton(tr("close"), null)
            .show()
    }

    private fun showWorkspacePicker() {
        if (mobileDeviceToken.isEmpty() || mobileBaseUrl.isEmpty()) {
            status(tr("qr_first"))
            ensureSettingsVisible()
            return
        }
        if (pairingPolling) {
            status(tr("approve_wait"))
            return
        }
        status(tr("ws_list_loading"))
        workspaceBtn.isEnabled = false
        workspaceBtn.text = tr("fetching")
        thread {
            try {
                val workspaces = fetchMobileWorkspaces()
                runOnUiThread {
                    workspaceBtn.isEnabled = true
                    workspaceBtn.text = tr("ws_select")
                    if (workspaces.isEmpty()) {
                        status(tr("ws_none"))
                    } else {
                        showWorkspaceDialog(workspaces)
                    }
                }
            } catch (e: Exception) {
                if (e.message.orEmpty().contains("Device not approved")) {
                    runOnUiThread {
                        workspaceBtn.isEnabled = true
                        workspaceBtn.text = tr("ws_select")
                        status(tr("not_approved"))
                    }
                    pollMobileApproval()
                } else {
                    runOnUiThread {
                        workspaceBtn.isEnabled = true
                        workspaceBtn.text = tr("ws_select")
                        status(tr("ws_list_fail").format(describeError(
                                e, "$mobileBaseUrl/send/workspaces")))
                    }
                }
            }
        }
    }

    private fun showWorkspaceDialog(workspaces: List<WorkspaceItem>) {
        val labels = workspaces.map {
            (if (it.slug == mobileWorkspaceSlug) "✓ " else "") + it.name
        }
        val listView = ListView(this).apply {
            setBackgroundColor(Color.parseColor("#141922"))
            divider = ColorDrawable(Color.parseColor("#424242"))
            dividerHeight = 1
        }
        listView.adapter = object : ArrayAdapter<String>(
            this, android.R.layout.simple_list_item_1, labels
        ) {
            override fun getView(
                position: Int, convertView: android.view.View?,
                parent: android.view.ViewGroup
            ): android.view.View {
                val v = super.getView(position, convertView, parent)
                (v as? TextView)?.apply {
                    setTextColor(Color.WHITE)
                    setBackgroundColor(Color.parseColor("#141922"))
                    textSize = 16f
                    setPadding(32, 28, 32, 28)
                }
                return v
            }
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle(tr("ws_select"))
            .setView(listView)
            .setNeutralButton(tr("back_to_apikey")) { _, _ ->
                authGroup.check(104)
                getSharedPreferences("settings", MODE_PRIVATE).edit()
                    .putString("allmAuthMode", "api").apply()
                status(tr("back_to_apikey_msg"))
            }
            .setNegativeButton(tr("close"), null)
            .create()
        dialog.setOnDismissListener {
            // 未選択のまま閉じても、次に何をすればよいか分かるようにする
            if (mobileWorkspaceSlug.isEmpty() && qrMode()) {
                status(tr("ws_unselected_msg"))
                ensureSettingsVisible()
            }
        }
        listView.setOnItemClickListener { _, _, position, _ ->
            val ws = workspaces[position]
            selectMobileWorkspace(ws.slug, ws.name)
            dialog.dismiss()
            status(tr("ws_selected").format(ws.name))
        }
        dialog.show()
        dialog.window?.setBackgroundDrawable(
            ColorDrawable(Color.parseColor("#212121")))
        dialog.findViewById<TextView>(android.R.id.title)
            ?.setTextColor(Color.WHITE)
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
            ?.setTextColor(Color.parseColor("#80CBC4"))
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
            ?.setTextColor(Color.parseColor("#80CBC4"))
    }

    private fun selectMobileWorkspace(slug: String, name: String) {
        mobileWorkspaceSlug = slug
        mobileWorkspaceName = name
        refreshSubtitle()
        getSharedPreferences("settings", MODE_PRIVATE).edit()
            .putString("mobileWorkspaceSlug", slug)
            .putString("mobileWorkspaceName", name)
            .putString("slug", slug)
            .putString("allmAuthMode", "qr")
            .apply()
        slugField.setText(slug)
        authGroup.check(103)
        updateQrUi()
        if (threadWorkspaceSlug != slug) {
            selectThread(slug, "", tr("default_thread"))
        }
    }

    private fun confirmUnlinkMobile() {
        if (mobileDeviceToken.isEmpty()) {
            status(tr("qr_not_linked"))
            return
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle(tr("qr_unlink"))
            .setMessage(tr("qr_unlink_msg"))
            .setPositiveButton(tr("qr_unlink_btn")) { _, _ -> unlinkMobile() }
            .setNegativeButton(tr("cancel"), null)
            .create()
        dialog.show()
        dialog.window?.setBackgroundDrawable(
            ColorDrawable(Color.parseColor("#212121")))
        dialog.findViewById<TextView>(android.R.id.message)
            ?.setTextColor(Color.WHITE)
        dialog.findViewById<TextView>(android.R.id.title)
            ?.setTextColor(Color.WHITE)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            ?.setTextColor(Color.parseColor("#80CBC4"))
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
            ?.setTextColor(Color.parseColor("#80CBC4"))
    }

    private fun unlinkMobile() {
        val base = mobileBaseUrl
        val token = mobileDeviceToken
        status(tr("qr_unlinking"))
        thread {
            var serverDone = false
            try {
                httpPostText(
                    "$base/send/unregister-device", JSONObject(), "",
                    mapOf("x-anythingllm-mobile-device-token" to token)
                )
                serverDone = true
            } catch (e: Exception) {
                // サーバーへ届かなくても端末側の連携情報は消す
            }
            pairingGeneration++
            pairingPolling = false
            mobileBaseUrl = ""
            mobileDeviceToken = ""
            mobileWorkspaceSlug = ""
            mobileWorkspaceName = ""
            getSharedPreferences("settings", MODE_PRIVATE).edit()
                .remove("mobileBaseUrl")
                .remove("mobileDeviceToken")
                .remove("mobileWorkspaceSlug")
                .remove("mobileWorkspaceName")
                .putString("allmAuthMode", "api")
                .apply()
            runOnUiThread {
                authGroup.check(104)
                updateQrUi()
                status(
                    if (serverDone) tr("qr_unlinked")
                    else tr("qr_unlinked_local")
                )
            }
        }
    }

    private fun showMobileThreadPicker() {
        if (mobileDeviceToken.isEmpty() || mobileBaseUrl.isEmpty()) {
            status(tr("qr_first"))
            return
        }
        if (mobileWorkspaceSlug.isEmpty()) {
            status(tr("ws_first"))
            showWorkspacePicker()
            return
        }
        val slug = mobileWorkspaceSlug
        status(tr("thread_list_loading"))
        thread {
            try {
                val threads = fetchMobileThreads(slug)
                runOnUiThread {
                    showThreadDialog(slug, threads) {
                        createMobileThread(slug)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status(tr("thread_list_fail").format(describeError(
                            e, "$mobileBaseUrl/send/workspace-content")))
                }
            }
        }
    }

    // workspace-content は全チャットを含むため、応答を流し読みして
    // threads配列だけを取り出す（メモリーへ全文を載せない）
    private fun fetchMobileThreads(slug: String): List<ThreadItem> {
        val body = JSONObject().put("workspaceSlug", slug)
        val conn = rawPost(
            "$mobileBaseUrl/send/workspace-content", body, "",
            "application/json", mobileHeaders()
        )
        try {
            if (conn.code !in 200..299) {
                val err = try {
                    conn.reader.readText()
                } catch (e: Exception) {
                    ""
                }
                throw IllegalStateException(
                    tr("server_error").format(conn.code, err.take(200)))
            }
            val threadsJson = extractThreadsArray(conn.reader)
                ?: throw IllegalStateException(
                    tr("thread_list_unread"))
            val arr = JSONArray(threadsJson)
            val out = mutableListOf<ThreadItem>()
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { o ->
                    threadItemFromObj(o)?.let { out.add(it) }
                }
            }
            return out.distinctBy { it.slug }
        } finally {
            conn.close()
        }
    }

    private fun extractThreadsArray(reader: BufferedReader): String? =
        extractTopLevelArrays(reader, setOf("threads"))["threads"]

    // JSONの最上位キーの配列だけを流し読みで取り出す
    private fun extractTopLevelArrays(
        reader: BufferedReader, keys: Set<String>
    ): Map<String, String> {
        val found = mutableMapOf<String, String>()
        var scanned = 0L
        var depth = 0
        var inString = false
        var escape = false
        var expectingKey = false
        var stringCapture: StringBuilder? = null
        var pendingKey: String? = null
        var expectingValueFor: String? = null
        var capture: StringBuilder? = null
        var captureKey: String? = null
        var captureDepth = 0
        var captureInString = false
        var captureEscape = false
        while (true) {
            val ci = reader.read()
            if (ci < 0) break
            val c = ci.toChar()
            scanned++
            if (scanned > 67_108_864L) {
                throw IllegalStateException(
                    tr("ws_too_large"))
            }
            val cap = capture
            if (cap != null) {
                cap.append(c)
                val capLimit = if (captureKey == "chats") 16_777_216
                    else 2_097_152
                if (cap.length > capLimit) {
                    throw IllegalStateException(
                        tr("ws_too_large"))
                }
                if (captureInString) {
                    if (captureEscape) captureEscape = false
                    else if (c == '\\') captureEscape = true
                    else if (c == '"') captureInString = false
                } else {
                    when (c) {
                        '"' -> captureInString = true
                        '[' -> captureDepth++
                        ']' -> {
                            captureDepth--
                            if (captureDepth == 0) {
                                captureKey?.let { found[it] = cap.toString() }
                                capture = null
                                captureKey = null
                                if (found.keys.containsAll(keys)) {
                                    return found
                                }
                            }
                        }
                    }
                }
                continue
            }
            if (inString) {
                if (escape) {
                    escape = false
                } else if (c == '\\') {
                    escape = true
                } else if (c == '"') {
                    inString = false
                    val sc = stringCapture
                    if (sc != null) {
                        pendingKey = sc.toString().takeIf { it in keys }
                        stringCapture = null
                    }
                } else {
                    stringCapture?.let {
                        if (it.length < 64) it.append(c)
                    }
                }
                continue
            }
            when (c) {
                '"' -> {
                    inString = true
                    escape = false
                    stringCapture =
                        if (depth == 1 && expectingKey) StringBuilder()
                        else null
                    expectingKey = false
                }
                '{' -> {
                    depth++
                    if (depth == 1) expectingKey = true
                    pendingKey = null
                }
                '[' -> {
                    val ev = expectingValueFor
                    if (ev != null && depth == 1) {
                        capture = StringBuilder("[")
                        captureKey = ev
                        captureDepth = 1
                        captureInString = false
                        captureEscape = false
                        expectingValueFor = null
                    } else {
                        depth++
                        pendingKey = null
                    }
                }
                '}', ']' -> {
                    depth--
                    pendingKey = null
                }
                ',' -> {
                    if (depth == 1) expectingKey = true
                    pendingKey = null
                }
                ':' -> {
                    if (depth == 1 && pendingKey != null) {
                        expectingValueFor = pendingKey
                    }
                    pendingKey = null
                }
                else -> {
                    if (expectingValueFor != null && !c.isWhitespace()) {
                        expectingValueFor = null
                    }
                }
            }
        }
        return found
    }

    private fun createMobileThread(slug: String) {
        status(tr("new_thread_creating"))
        thread {
            try {
                val body = JSONObject().put("workspaceSlug", slug)
                val resp = httpPostText(
                    "$mobileBaseUrl/send/new-thread", body, "",
                    mobileHeaders()
                )
                val item = parseCreatedThread(resp)
                    ?: throw IllegalStateException(
                        tr("new_thread_unread").format(resp.take(200)))
                runOnUiThread { selectThread(slug, item.slug, item.name) }
            } catch (e: Exception) {
                runOnUiThread {
                    status(tr("new_thread_fail").format(
                        describeError(e, "$mobileBaseUrl/send/new-thread")))
                }
            }
        }
    }

    // QR連携での送信。再送すると指示が二重に実行される恐れがあるため、
    // 失敗時の自動再送はしない。
    private fun mobileChat(
        slug: String, threadSlug: String, msg: String,
        onUpdate: (String) -> Unit
    ): StreamResult {
        val body = JSONObject()
            .put("workspaceSlug", slug)
            .put("message", msg)
        if (threadSlug.isNotEmpty()) body.put("threadSlug", threadSlug)
        val sentAt = System.currentTimeMillis()
        return streamAnythingLlmSse(
            "$mobileBaseUrl/send/stream-chat", body, "",
            mobileHeaders(), onUpdate
        ) { partial ->
            recoverMobileFromHistory(slug, threadSlug, msg, partial,
                sentAt, onUpdate)
        }
    }

    // QR連携で接続が切れた後、サーバー側に保存された応答を履歴から回収する。
    // 同じ指示は再送しない（二重実行を避けるため）。
    // エージェント実行は長くかかるため、最大10分待つ。
    private fun recoverMobileFromHistory(
        slug: String, threadSlug: String, sentMsg: String,
        partial: String, sentAt: Long, onUpdate: (String) -> Unit
    ): String? {
        inRecovery = true
        var polls = 0
        var lastError = ""
        try {
        val deadline = System.currentTimeMillis() + 600_000
        while (System.currentTimeMillis() < deadline) {
            polls++
            try {
                val arrays = fetchMobileContentArrays(slug)
                val text = findRecoveredChat(
                    arrays["threads"], arrays["chats"],
                    threadSlug, sentMsg, partial, sentAt)
                if (text != null) {
                    onUpdate(text)
                    return text
                }
            } catch (e: Exception) {
                lastError = "${e.javaClass.simpleName}: ${e.message}"
            }
            lastRecoveryDiag = tr("recovery_diag_polls").format(polls) +
                if (lastError.isNotEmpty()) tr("recovery_diag_last_error").format(lastError)
                else ""
            val remain = ((deadline - System.currentTimeMillis()) / 1000)
                .coerceAtLeast(0)
            runOnUiThread {
                status(tr("recovery_wait").format(remain))
            }
            try { Thread.sleep(10_000) } catch (e: InterruptedException) {
                break
            }
        }
        return null
        } finally {
            inRecovery = false
        }
    }

    private fun fetchMobileContentArrays(
        slug: String
    ): Map<String, String> {
        val body = JSONObject().put("workspaceSlug", slug)
        val conn = rawPost(
            "$mobileBaseUrl/send/workspace-content", body, "",
            "application/json", mobileHeaders()
        )
        try {
            if (conn.code !in 200..299) {
                throw IllegalStateException(tr("server_error_code").format(conn.code))
            }
            return extractTopLevelArrays(
                conn.reader, setOf("threads", "chats"))
        } finally {
            conn.close()
        }
    }

    // 送信した指示に対応する、保存済みの応答を探す
    private fun findRecoveredChat(
        threadsJson: String?, chatsJson: String?,
        threadSlug: String, sentMsg: String, partial: String,
        sentAt: Long
    ): String? {
        if (chatsJson == null) return null
        var threadId: Int? = if (threadSlug.isEmpty()) 0 else null
        if (threadSlug.isNotEmpty() && threadsJson != null) {
            try {
                val arr = JSONArray(threadsJson)
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    if (o.optString("slug") == threadSlug) {
                        threadId = o.optInt("id")
                        break
                    }
                }
            } catch (e: Exception) { /* スレッド特定なしで探す */ }
        }
        val needle = partial.trim().take(80)
        fun normalize(t: String): String = t.trim()
            .removePrefix("@agent").trim()
            .replace(Regex("\\s+"), " ")
        val sentCore = normalize(sentMsg)
        var best: String? = null
        var totalChats = 0
        var afterSent = 0
        var promptSeen = 0
        try {
            val arr = JSONArray(chatsJson)
            totalChats = arr.length()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val prompt = o.optString("prompt")
                val promptCore = normalize(prompt)
                val promptMatches = promptCore.isNotEmpty() &&
                    (promptCore == sentCore ||
                        promptCore.contains(sentCore) ||
                        sentCore.contains(promptCore))
                if (promptMatches) promptSeen++
                val threadMatches = threadId == null ||
                    !o.has("thread_id") || o.isNull("thread_id") ||
                    o.optInt("thread_id") == threadId
                if (!threadMatches && !promptMatches) continue
                val response = o.optString("response")
                if (response.isEmpty()) continue
                val text = if (response.trimStart().startsWith("{")) {
                    try {
                        val inner = JSONObject(response)
                        inner.optString("text")
                            .ifEmpty { inner.optString("textResponse") }
                    } catch (e: Exception) { "" }
                } else response
                if (text.isEmpty()) continue
                // 同じ指示の古い回答を拾わないよう、送信時刻以降の
                // 保存だけを対象にする（時刻が読めない場合は対象に含める）
                val createdAt = try {
                    java.time.Instant.parse(o.optString("createdAt"))
                        .toEpochMilli()
                } catch (e: Exception) { null }
                if (createdAt != null && createdAt < sentAt - 60_000) {
                    continue
                }
                afterSent++
                val partialMatches = needle.isNotEmpty() &&
                    text.trim().startsWith(needle) &&
                    text.trim().length > partial.trim().length
                if (promptMatches || partialMatches) {
                    if (best == null || text.length >= best.length) {
                        best = text
                    }
                }
            }
        } catch (e: Exception) { /* 解析できない履歴は回収なし */ }
        lastRecoveryDiag = tr("recovery_diag_summary").format(totalChats, afterSent, promptSeen)
        return best?.trim()?.takeIf { it.isNotEmpty() }
    }

    // 切断後、サーバー側に保存された会話履歴から続きを回収する。
    // 同じ指示は再送しない（二重実行を避けるため）。
    private fun recoverFromHistory(host: String, port: String, slug: String,
                                   threadSlug: String,
                                   apiKey: String, partial: String,
                                   onUpdate: (String) -> Unit): String? {
        val needle = partial.trim().take(80)
        if (needle.isEmpty()) return null
        val deadline = System.currentTimeMillis() + 300_000
        var best: String? = null
        var stableCount = 0
        while (System.currentTimeMillis() < deadline) {
            try {
                // 選択中スレッドの履歴を優先し、取れなければ
                // ワークスペース全体の履歴へフォールバックする
                val urls = mutableListOf(
                    allmBase(host, port, slug, threadSlug) + "/chats?limit=10")
                if (threadSlug.isNotEmpty()) {
                    urls.add(allmBase(host, port, slug, "") +
                        "/chats?limit=10")
                }
                var text = ""
                for (u in urls) {
                    try {
                        text = httpGetText(u, apiKey)
                        if (text.isNotEmpty()) break
                    } catch (e: Exception) { /* 次のURLを試す */ }
                }
                if (text.isNotEmpty()) {
                    for (cand in extractAssistantTexts(text)) {
                        val c = cand.trim()
                        if (c.length > partial.trim().length &&
                            c.startsWith(needle)) {
                            val b = best
                            if (b == null || c.length > b.length) {
                                best = c
                                stableCount = 0
                                onUpdate(c)
                            } else if (c == best) {
                                stableCount++
                            }
                        }
                    }
                    // 同じ全文が2回続けて得られたら完了とみなす
                    if (best != null && stableCount >= 1) return best
                }
            } catch (e: Exception) {
                // 履歴取得の失敗は無視して待つ
            }
            val remain = ((deadline - System.currentTimeMillis()) / 1000)
                .coerceAtLeast(0)
            val n = maxOf(partial.length, best?.length ?: 0)
            runOnUiThread {
                status(tr("recovery_wait_chars").format(n, remain))
            }
            try { Thread.sleep(5000) } catch (e: InterruptedException) { break }
        }
        return best
    }

    // 履歴JSONの形式差（配列 / history / chats、content / response等）を吸収する
    private fun extractAssistantTexts(json: String): List<String> {
        val out = mutableListOf<String>()
        fun fromObj(o: JSONObject) {
            val role = o.optString("role")
            for (key in listOf("content", "textResponse", "response", "text")) {
                val v = o.optString(key)
                if (v.isEmpty()) continue
                if (role.isNotEmpty() && role != "assistant") continue
                // responseがJSON文字列の場合は中身を取り出す
                if (v.trimStart().startsWith("{")) {
                    try {
                        val inner = JSONObject(v)
                        val innerText = inner.optString("text")
                            .ifEmpty { inner.optString("textResponse") }
                        if (innerText.isNotEmpty()) { out.add(innerText); continue }
                    } catch (e: Exception) { /* JSONでなければ元の文字列を使う */ }
                }
                out.add(v)
            }
        }
        fun fromArray(a: JSONArray) {
            for (i in 0 until a.length()) {
                a.optJSONObject(i)?.let { fromObj(it) }
            }
        }
        try {
            val trimmed = json.trimStart()
            if (trimmed.startsWith("[")) {
                fromArray(JSONArray(json))
            } else {
                val o = JSONObject(json)
                for (key in listOf("history", "chats", "messages")) {
                    o.optJSONArray(key)?.let { fromArray(it) }
                }
            }
        } catch (e: Exception) { /* 解析できない履歴は回収なしとして扱う */ }
        return out
    }

    // stream-chat を逐次受信して全文を組み立てる。
    // 途中まで受信できていれば、接続が切れてもその分を返す。
    private fun imageAttachments(imageBase64: String?): JSONArray? =
        if (imageBase64 == null) null else JSONArray().put(
            JSONObject().put("name", "image.jpg")
                .put("mime", "image/jpeg")
                .put("contentString",
                    "data:image/jpeg;base64,$imageBase64"))

    private fun anythingLlmStream(host: String, port: String, slug: String,
                                  threadSlug: String,
                                  apiKey: String, msg: String,
                                  onUpdate: (String) -> Unit,
                                  imageBase64: String? = null): StreamResult {
        val url = allmBase(host, port, slug, threadSlug) + "/stream-chat"
        val body = JSONObject().put("message", msg).put("mode", "chat")
        imageAttachments(imageBase64)?.let { body.put("attachments", it) }
        return streamAnythingLlmSse(url, body, apiKey, emptyMap(), onUpdate) {
            partial ->
            recoverFromHistory(host, port, slug, threadSlug,
                apiKey, partial, onUpdate)
        }
    }

    // AnythingLLMのSSE応答を逐次受信して全文を組み立てる。
    // APIキー方式とQR連携方式で共通。recoverは切断時の履歴回収。
    private fun streamAnythingLlmSse(
        url: String, body: JSONObject, auth: String,
        extraHeaders: Map<String, String>,
        onUpdate: (String) -> Unit,
        recover: ((String) -> String?)?
    ): StreamResult {
        val conn = rawPost(url, body, auth, "text/event-stream", extraHeaders)
        val code = conn.code
        if (code !in 200..299) {
            val err = try { conn.reader.readText() } catch (e: Exception) { "" }
            conn.close()
            throw IllegalStateException(tr("server_error").format(code, err.take(200)))
        }
        val sb = StringBuilder()
        var finalFull = ""
        var sawFinalize = false
        var warning: String? = null
        var parseErrors = 0
        var pendingData = ""
        var lastStatusAt = 0L
        val startedAt = System.currentTimeMillis()
        var lastChunkAt = startedAt
        var chunkCount = 0
        try {
            conn.reader.useLines { lines ->
                for (rawLine in lines) {
                    var line = rawLine.trim()
                    if (line.isEmpty() || line.startsWith(":")) continue
                    if (line.startsWith("data:")) line = line.substring(5).trim()
                    if (line.isEmpty() || line == "[DONE]") continue
                    // JSONが複数行に割れている場合はつないで再試行する
                    val candidate = if (pendingData.isEmpty()) line
                                    else pendingData + line
                    val obj = try { JSONObject(candidate) } catch (e: Exception) {
                        pendingData = candidate
                        if (pendingData.length > 1_000_000) {
                            parseErrors++
                            pendingData = ""
                        }
                        continue
                    }
                    pendingData = ""
                    when (obj.optString("type")) {
                        "textResponseChunk" ->
                            sb.append(obj.optString("textResponse"))
                        "textResponse" -> {
                            // 単発応答・エージェント最終応答は全文として保持する
                            val full = obj.optString("textResponse")
                            if (full.isNotEmpty()) {
                                finalFull = full
                                if (sb.isEmpty() ||
                                    full.startsWith(sb.toString())) {
                                    sb.setLength(0); sb.append(full)
                                }
                            }
                        }
                        "abort" -> {
                            warning = tr("server_interrupted") +
                                obj.optString("error").let {
                                    if (it.isNotEmpty()) "（$it）" else ""
                                }
                            break
                        }
                        "finalizeResponseStream" -> {
                            // 完了通知にも最終全文が入る。これを正とする
                            sawFinalize = true
                            val full = obj.optString("textResponse")
                            if (full.isNotEmpty()) finalFull = full
                            break
                        }
                        // agentThought / statusResponse 等は表示しない
                        else -> {
                            if (obj.optBoolean("error", false)) {
                                val e = obj.optString("error")
                                if (e.isNotEmpty() && e != "true") {
                                    warning = tr("server_error_e").format(e)
                                    break
                                }
                            }
                        }
                    }
                    if (sb.isNotEmpty()) {
                        onUpdate(sb.toString())
                        chunkCount++
                        lastChunkAt = System.currentTimeMillis()
                    }
                    val now = System.currentTimeMillis()
                    if (sb.isNotEmpty() && now - lastStatusAt > 500) {
                        lastStatusAt = now
                        val n = sb.length
                        runOnUiThread { status(tr("receiving_chars").format(n)) }
                    }
                }
            }
        } catch (e: Exception) {
            if (sb.isEmpty() && finalFull.isEmpty() && recover == null) {
                throw e
            }
            if (warning == null) {
                val elapsed = (System.currentTimeMillis() - startedAt) / 1000
                val silent = (System.currentTimeMillis() - lastChunkAt) / 1000
                warning = tr("stream_cut_detail").format(
                    e.javaClass.simpleName +
                        (e.message?.let { ": $it" } ?: ""),
                    sb.length, chunkCount, elapsed, silent)
            }
        } finally {
            conn.close()
        }
        if (pendingData.isNotEmpty()) parseErrors++
        // 完了通知なしに切れた場合は、再送せず履歴から続きの回収を試みる
        if (!sawFinalize && finalFull.isEmpty() && recover != null) {
            val recovered = recover(sb.toString())
            if (recovered != null) {
                finalFull = recovered
                warning = tr("recovered_continuation").format(recovered.length)
            } else if (lastRecoveryDiag.isNotEmpty()) {
                warning = (warning ?: tr("connection_lost")) +
                    tr("recovery_failed_diag").format(lastRecoveryDiag)
            }
        }
        // 最終全文が得られていればそれを正とし、表示・読み上げへ反映する
        val result = (if (finalFull.isNotEmpty()) finalFull
                      else sb.toString()).trim()
        if (result.isEmpty()) {
            if (warning != null) throw IllegalStateException(warning)
            throw IllegalStateException(tr("empty_response"))
        }
        if (result != sb.toString().trim()) onUpdate(result)
        if (!sawFinalize && warning == null) {
            warning = tr("stream_ended_no_complete")
        }
        if (parseErrors > 0 && finalFull.isEmpty() && warning == null) {
            warning = tr("parse_fail_count").format(parseErrors)
        }
        val w = warning
        if (w != null && !w.contains(tr("recovered_continuation").substringBefore("%"))) {
            warning += tr("partial_shown")
        }
        return StreamResult(result, warning)
    }

    // 通常の /chat（非ストリーミング）
    private fun anythingLlmOnce(host: String, port: String, slug: String,
                                threadSlug: String,
                                apiKey: String, msg: String,
                                imageBase64: String? = null): String {
        val url = allmBase(host, port, slug, threadSlug) + "/chat"
        val body = JSONObject().put("message", msg).put("mode", "chat")
        imageAttachments(imageBase64)?.let { body.put("attachments", it) }
        val conn = openPost(url, body, apiKey, "application/json")
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val respText = stream?.bufferedReader(Charsets.UTF_8)?.readText().orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException(tr("server_error").format(code, respText.take(200)))
            }
            return JSONObject(respText).optString("textResponse").trim()
                .ifEmpty { respText.take(200) }
        } finally {
            conn.disconnect()
        }
    }

    // まずストリーミングで送り、受信前に失敗したら1回だけ通常送信で再送する
    private fun anythingLlmChat(host: String, port: String, slug: String,
                                threadSlug: String,
                                apiKey: String, msg: String,
                                onUpdate: (String) -> Unit,
                                imageBase64: String? = null): StreamResult {
        try {
            return anythingLlmStream(host, port, slug, threadSlug,
                apiKey, msg, onUpdate, imageBase64)
        } catch (e: Exception) {
            // ここへ来るのは受信前失敗のみ（途中受信分はstream側で返す）ため
            // 読み上げ済み文との重複はない
            runOnUiThread { status(tr("stream_retry")) }
            val reply = anythingLlmOnce(host, port, slug, threadSlug,
                apiKey, msg, imageBase64)
            onUpdate(reply)
            return StreamResult(reply, null)
        }
    }

    // ---- LM Studio: ストリーミング（SSE）＋失敗時非ストリーミング ----

    private fun lmStudioStream(url: String, body: JSONObject, auth: String,
                               onUpdate: (String) -> Unit): StreamResult {
        val conn = rawPost(url, body, auth, "text/event-stream")
        try {
            val code = conn.code
            if (code !in 200..299) {
                val err = try { conn.reader.readText() } catch (e: Exception) { "" }
                throw IllegalStateException(tr("server_error").format(code, err.take(200)))
            }
            val sb = StringBuilder()
            var sawDone = false
            var finishReason = ""
            var warning: String? = null
            var parseErrors = 0
            var pendingData = ""
            var lastStatusAt = 0L
            try {
                conn.reader.useLines { lines ->
                    for (rawLine in lines) {
                        var line = rawLine.trim()
                        if (line.isEmpty() || line.startsWith(":")) continue
                        if (line.startsWith("data:")) line = line.substring(5).trim()
                        if (line.isEmpty()) continue
                        if (line == "[DONE]") { sawDone = true; break }
                        val candidate = if (pendingData.isEmpty()) line
                                        else pendingData + line
                        val obj = try { JSONObject(candidate) } catch (e: Exception) {
                            pendingData = candidate
                            if (pendingData.length > 1_000_000) {
                                parseErrors++
                                pendingData = ""
                            }
                            continue
                        }
                        pendingData = ""
                        val choices = obj.optJSONArray("choices") ?: continue
                        if (choices.length() == 0) continue
                        val choice = choices.optJSONObject(0) ?: continue
                        val fr = choice.optString("finish_reason")
                        if (fr.isNotEmpty() && fr != "null") finishReason = fr
                        val delta = choice.optJSONObject("delta")
                        val piece = delta?.optString("content").orEmpty()
                            .ifEmpty {
                                choice.optJSONObject("message")
                                    ?.optString("content").orEmpty()
                            }
                        if (piece.isNotEmpty()) {
                            // 単発応答（message形式）が全文の場合は置き換える
                            if (delta == null && sb.isNotEmpty() &&
                                piece.startsWith(sb.toString())) {
                                sb.setLength(0)
                            }
                            sb.append(piece)
                            onUpdate(sb.toString())
                            val now = System.currentTimeMillis()
                            if (now - lastStatusAt > 500) {
                                lastStatusAt = now
                                val n = sb.length
                                runOnUiThread { status(tr("receiving_chars").format(n)) }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                if (sb.isEmpty()) throw e
                warning = tr("stream_cut_simple").format(e.javaClass.simpleName)
            }
            if (pendingData.isNotEmpty()) parseErrors++
            val result = sb.toString().trim()
            if (result.isEmpty()) throw IllegalStateException(tr("empty_response"))
            if (warning == null && finishReason == "length") {
                warning = tr("output_limit")
            }
            if (warning == null && !sawDone && finishReason.isEmpty()) {
                warning = tr("stream_ended_no_complete")
            }
            if (warning == null && parseErrors > 0) {
                warning = tr("parse_fail_count").format(parseErrors)
            }
            if (warning != null && finishReason != "length") {
                warning += tr("partial_shown")
            }
            return StreamResult(result, warning)
        } finally {
            conn.close()
        }
    }

    private fun lmStudioOnce(url: String, body: JSONObject, auth: String): String {
        val conn = openPost(url, body, auth, "application/json")
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val respText = stream?.bufferedReader(Charsets.UTF_8)?.readText().orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException(tr("server_error").format(code, respText.take(200)))
            }
            return JSONObject(respText)
                .getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").getString("content").trim()
        } finally {
            conn.disconnect()
        }
    }

    // ---- 送信済み指示文の履歴（再利用用、最大50件・新しい順・重複は1件） ----

    private fun loadPromptHistory(): MutableList<String> {
        val raw = getSharedPreferences("settings", MODE_PRIVATE)
            .getString("promptHistory", null) ?: return mutableListOf()
        return try {
            val arr = JSONArray(raw)
            MutableList(arr.length()) { arr.optString(it) }
                .filter { it.isNotEmpty() }.toMutableList()
        } catch (e: Exception) {
            mutableListOf()
        }
    }

    private fun savePromptHistory(list: List<String>) {
        val arr = JSONArray()
        for (s in list.take(50)) arr.put(s)
        getSharedPreferences("settings", MODE_PRIVATE).edit()
            .putString("promptHistory", arr.toString()).apply()
    }

    private fun addPromptHistory(userText: String) {
        // @agentはチェックボックスで制御するため、除いた形で保存する
        var t = userText.trim()
        if (t.startsWith("@agent") &&
            (t.length == 6 || t[6].isWhitespace())) {
            t = t.removePrefix("@agent").trim()
        }
        if (t.isEmpty()) return
        val list = loadPromptHistory()
        list.removeAll { it == t }
        list.add(0, t)
        savePromptHistory(list)
    }

    private fun showPromptHistory() {
        val list = loadPromptHistory()
        if (list.isEmpty()) {
            status(tr("history_none"))
            return
        }
        // ListViewの項目クリックに頼らず、各項目へ直接クリック処理を付ける。
        // （項目タップが入力欄へ反映されない不具合への対策）
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#141922"))
        }
        val scrollView = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#141922"))
            addView(container)
        }
        lateinit var dialog: AlertDialog
        fun rebuild() {
            container.removeAllViews()
            for (t in list.toList()) {
                val item = TextView(this).apply {
                    text = t
                    setTextColor(Color.WHITE)
                    setBackgroundColor(Color.parseColor("#1E1E1E"))
                    textSize = 16f
                    setPadding(32, 28, 32, 28)
                    isClickable = true
                    isFocusable = true
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = 2 }
                    setOnClickListener {
                        dialog.dismiss()
                        // 設定欄が開いていると入力欄が画面外へ押し出されるため閉じる
                        settingsScroll.visibility = android.view.View.GONE
                        input.post {
                            input.setText(t)
                            input.setSelection(t.length)
                            input.requestFocus()
                            val imm = getSystemService(INPUT_METHOD_SERVICE)
                                as? android.view.inputmethod.InputMethodManager
                            imm?.showSoftInput(input,
                                android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
                            status(tr("history_inserted"))
                        }
                    }
                    setOnLongClickListener {
                        list.remove(t)
                        savePromptHistory(list)
                        status(tr("history_deleted").format(t.take(30)))
                        if (list.isEmpty()) dialog.dismiss() else rebuild()
                        true
                    }
                }
                container.addView(item)
            }
        }
        rebuild()
        dialog = AlertDialog.Builder(this)
            .setTitle(tr("history_title"))
            .setView(scrollView)
            .setNegativeButton(tr("close"), null)
            .create()
        dialog.show()
        dialog.window?.setBackgroundDrawable(
            ColorDrawable(Color.parseColor("#212121")))
        dialog.findViewById<TextView>(android.R.id.title)
            ?.setTextColor(Color.WHITE)
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
            ?.setTextColor(Color.parseColor("#80CBC4"))
    }

    // 送信を受け付けたらtrue。検証失敗・送信中はfalseで、入力は消えない
    private fun send(userText: String): Boolean {
        val host = hostField.text.toString().trim()
        val allm = modeGroup.checkedRadioButtonId == 102
        val port = portField.text.toString().trim().ifEmpty { "1234" }
        val token = tokenField.text.toString().trim()
        val model = modelField.text.toString().trim().ifEmpty { "local-model" }
        val allmPort = allmPortField.text.toString().trim().ifEmpty { "3001" }
        val apiKey = apiKeyField.text.toString().trim()
        val slug = slugField.text.toString().trim()
        val systemPrompt = systemField.text.toString().trim()
        val agentMode = agentCheck.isChecked
        val imageBase64 = pendingImageBase64
        val qr = allm && qrMode()
        if (sending) {
            status(tr("sending_wait"))
            return false
        }
        if (!qr && host.isEmpty()) {
            status(tr("enter_host"))
            return false
        }
        if (allm && !qr && slug.isEmpty()) {
            status(tr("enter_slug"))
            return false
        }
        if (qr && (mobileDeviceToken.isEmpty() || mobileBaseUrl.isEmpty())) {
            status(tr("qr_first"))
            ensureSettingsVisible()
            return false
        }
        if (qr && mobileWorkspaceSlug.isEmpty()) {
            status(tr("ws_first"))
            showWorkspacePicker()
            return false
        }
        sending = true
        addPromptHistory(userText)
        appendChat(tr("you"), userText)
        history.add("user" to userText)
        status(tr("thinking"))
        streamStartedAt = System.currentTimeMillis()
        streamLastChunkAt = streamStartedAt
        streamReceivedChars = 0
        inRecovery = false
        val streamer = ReplyStreamer()
        activeStreamer = streamer
        streamer.begin()
        val onUpdate: (String) -> Unit = { text ->
            streamLastChunkAt = System.currentTimeMillis()
            streamReceivedChars = text.length
            streamer.update(text)
        }
        speakStatus(tr("sent_wait"))
        // 長い生成・エージェント実行中も止まって見えないよう経過を表示する
        thread {
            var lastVoiceAt = System.currentTimeMillis()
            while (sending) {
                try { Thread.sleep(5000) } catch (e: InterruptedException) {
                    break
                }
                if (!sending || inRecovery) continue
                val now = System.currentTimeMillis()
                val silent = (now - streamLastChunkAt) / 1000
                if (silent < 10) continue
                if (now - lastVoiceAt >= 30000) {
                    lastVoiceAt = now
                    runOnUiThread {
                        if (sending) speakStatus(
                            tr("still_wait"))
                    }
                }
                val elapsed = (now - streamStartedAt) / 1000
                val received = streamReceivedChars
                runOnUiThread {
                    if (sending && !inRecovery) {
                        status(if (received > 0) {
                            tr("thinking_detail").format(elapsed, received, silent)
                        } else {
                            tr("waiting_detail").format(elapsed)
                        })
                    }
                }
            }
        }
        thread {
            var url = ""
            try {
                if (allm) {
                    val effSlug = if (qr) mobileWorkspaceSlug else slug
                    val threadSlug = effectiveThreadSlug(effSlug)
                    url = if (qr) "$mobileBaseUrl/send/stream-chat"
                          else allmBase(host, allmPort, slug, threadSlug) +
                              "/stream-chat"
                    val firstWithSystem = systemPrompt.isNotEmpty() && history.size == 1
                    val alreadyAgent = userText.trimStart().startsWith("@agent")
                    val msg = when {
                        agentMode && firstWithSystem && alreadyAgent ->
                            "@agent " + systemPrompt + "\n" +
                                userText.trimStart().removePrefix("@agent").trimStart()
                        agentMode && firstWithSystem ->
                            "@agent " + systemPrompt + "\n" + userText
                        agentMode && alreadyAgent -> userText
                        agentMode -> "@agent " + userText
                        firstWithSystem -> systemPrompt + "\n\n" + userText
                        else -> userText
                    }
                    if (qr && imageBase64 != null) {
                        runOnUiThread {
                            status(tr("qr_image_unsupported"))
                        }
                    }
                    val result = if (qr) {
                        mobileChat(effSlug, threadSlug, msg, onUpdate)
                    } else {
                        anythingLlmChat(host, allmPort, slug,
                            threadSlug, apiKey, msg, onUpdate, imageBase64)
                    }
                    val reply = result.text
                    runOnUiThread {
                        history.add("assistant" to reply)
                        status(result.warning ?: "")
                    }
                    streamer.finish(reply)
                    return@thread
                }
                val messages = JSONArray()
                if (systemPrompt.isNotEmpty()) {
                    messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
                }
                for ((index, pair) in history.withIndex()) {
                    val (role, content) = pair
                    if (imageBase64 != null &&
                        index == history.lastIndex && role == "user") {
                        val parts = JSONArray()
                        parts.put(JSONObject().put("type", "text")
                            .put("text", content))
                        parts.put(JSONObject().put("type", "image_url")
                            .put("image_url", JSONObject().put("url",
                                "data:image/jpeg;base64,$imageBase64")))
                        messages.put(JSONObject().put("role", role)
                            .put("content", parts))
                    } else {
                        messages.put(JSONObject().put("role", role)
                            .put("content", content))
                    }
                }
                url = "http://$host:$port/v1/chat/completions"
                val streamBody = JSONObject()
                    .put("model", model)
                    .put("messages", messages)
                    .put("stream", true)
                val result = try {
                    lmStudioStream(url, streamBody, token, onUpdate)
                } catch (e: Exception) {
                    // 受信前失敗時のみここへ来る（途中受信分はstream側で返す）
                    // ため、読み上げ済み文との重複はない
                    runOnUiThread {
                        status(tr("stream_retry"))
                    }
                    val onceBody = JSONObject()
                        .put("model", model)
                        .put("messages", messages)
                        .put("stream", false)
                    val r = lmStudioOnce(url, onceBody, token)
                    streamer.update(r)
                    StreamResult(r, null)
                }
                val reply = result.text
                runOnUiThread {
                    history.add("assistant" to reply)
                    status(result.warning ?: "")
                }
                streamer.finish(reply)
            } catch (e: Exception) {
                streamer.fail()
                runOnUiThread { speakStatus(tr("error_occurred")) }
                runOnUiThread {
                    status(describeError(e, url) +
                        if (imageBase64 != null)
                            tr("maybe_no_vision")
                        else "")
                }
            } finally {
                runOnUiThread { sending = false }
            }
        }
        if (imageBase64 != null) {
            pendingImageBase64 = null
            imageBtn?.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#455A64"))
            }
            imageBtn?.setImageResource(resources.getIdentifier("ic_image", "drawable", packageName))
        }
        return true
    }

    // 読み上げ用にMarkdown記号を取り除く（画面表示は元のまま）
    private fun stripMarkdownForSpeech(src: String): String {
        var s = src.replace("\r\n", "\n").replace('\r', '\n')
        // 画像はaltのみ、リンクはテキストのみ
        s = Regex("""!\[([^\]]*)\]\([^)]*\)""").replace(s, "$1")
        s = Regex("""\[([^\]]+)\]\([^)]*\)""").replace(s, "$1")
        // 裸のURLは除去
        s = Regex("""https?://\S+""").replace(s, "")
        s = Regex("""www\.\S+""").replace(s, "")

        val outLines = mutableListOf<String>()
        for (raw in s.split("\n")) {
            var line = raw.trimEnd()
            // コードブロックの囲み（```と言語名）
            if (Regex("""^\s*(```|~~~).*$""").matches(line)) continue
            // 水平線
            if (Regex("""^\s*([-*_])(\s*\1){2,}\s*$""").matches(line)) continue
            // 表の区切り行
            if (line.contains('|') && line.contains('-') &&
                Regex("""^\s*\|?[\s:|-]+\|?\s*$""").matches(line)) continue
            // 引用
            line = line.replace(Regex("""^\s*>\s?"""), "")
            // 見出し
            line = line.replace(Regex("""^\s*#{1,6}\s+"""), "")
            // 箇条書き・番号付きリスト（チェックボックス含む）
            line = line.replace(Regex("""^\s*[-*+]\s+\[[ xX]\]\s+"""), "")
            line = line.replace(Regex("""^\s*[-*+]\s+"""), "")
            // 表の縦棒
            line = line.replace('|', ' ')
            // インラインコード
            line = Regex("""`([^`]*)`""").replace(line, "$1")
            line = line.replace("`", "")
            // 強調・打ち消し
            line = Regex("""\*\*([^*]+)\*\*""").replace(line, "$1")
            line = Regex("""__([^_]+)__""").replace(line, "$1")
            line = Regex("""~~([^~]+)~~""").replace(line, "$1")
            line = Regex("""\*([^*]+)\*""").replace(line, "$1")
            line = Regex("""(?<![A-Za-z0-9])_([^_]+)_(?![A-Za-z0-9])""")
                .replace(line, "$1")
            line = line.replace("*", "")
            // 空白整理
            line = line.replace(Regex("""[ \t]+"""), " ").trim()
            outLines.add(line)
        }
        return outLines.joinToString("\n")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
    }

    private fun describeError(e: Exception, url: String): String {
        val hint = when (e) {
            is SocketTimeoutException ->
                tr("err_timeout")
            is ConnectException ->
                tr("err_refused")
            is UnknownHostException ->
                tr("err_unknown_host")
            else -> tr("err_comm").format(e.javaClass.simpleName, e.message)
        }
        return if (url.isEmpty()) hint else hint + tr("err_destination").format(url)
    }

    private fun testConnection() {
        val allm = modeGroup.checkedRadioButtonId == 102
        val qr = allm && qrMode()
        if (qr && (mobileDeviceToken.isEmpty() || mobileBaseUrl.isEmpty())) {
            statusTest(tr("qr_first"))
            return
        }
        val host = if (qr) {
            try {
                Uri.parse(mobileBaseUrl).host.orEmpty()
            } catch (e: Exception) {
                ""
            }
        } else {
            hostField.text.toString().trim()
        }
        if (host.isEmpty()) {
            statusTest(tr("enter_host"))
            return
        }
        val portStr = when {
            qr -> try {
                val p = Uri.parse(mobileBaseUrl).port
                if (p > 0) p.toString() else "80"
            } catch (e: Exception) {
                "3001"
            }
            allm -> allmPortField.text.toString().trim().ifEmpty { "3001" }
            else -> portField.text.toString().trim().ifEmpty { "1234" }
        }
        val port = portStr.toIntOrNull() ?: -1
        val auth = when {
            qr -> ""
            allm -> apiKeyField.text.toString().trim()
            else -> tokenField.text.toString().trim()
        }
        val url = when {
            qr -> "$mobileBaseUrl/auth"
            allm -> "http://$host:$portStr/api/v1/workspaces"
            else -> "http://$host:$portStr/v1/models"
        }
        val sb = StringBuilder()
        sb.append(tr("diag_start").format(if (allm) tr("allm_via") else tr("lm_direct")))
        sb.append(tr("diag_host").format(host, host.length, portStr))
        sb.append("URL: $url\n")
        statusTest(sb.toString())
        fun show() { val s = sb.toString(); runOnUiThread { statusTest(s) } }
        thread {
            // (1) 名前解決
            var addr: InetAddress? = null
            var t0 = System.currentTimeMillis()
            try {
                val all = InetAddress.getAllByName(host)
                addr = all.firstOrNull()
                sb.append(tr("diag_resolve_ok").format(System.currentTimeMillis() - t0))
                sb.append(all.joinToString(", ") { it.hostAddress ?: "?" })
                sb.append("\n")
            } catch (e: Exception) {
                sb.append(tr("diag_resolve_fail").format(System.currentTimeMillis() - t0))
                sb.append("${e.javaClass.name}: ${e.message}\n")
            }
            show()
            // (2) 生ソケット接続
            t0 = System.currentTimeMillis()
            try {
                val target = if (addr != null) InetSocketAddress(addr, port)
                             else InetSocketAddress(host, port)
                Socket().use { it.connect(target, 5000) }
                sb.append(tr("diag_socket_ok").format(System.currentTimeMillis() - t0))
            } catch (e: Exception) {
                sb.append(tr("diag_socket_fail").format(System.currentTimeMillis() - t0))
                sb.append("${e.javaClass.name}: ${e.message}\n")
            }
            show()
            // (3) HTTP
            t0 = System.currentTimeMillis()
            try {
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                if (auth.isNotEmpty()) {
                    conn.setRequestProperty("Authorization", "Bearer $auth")
                }
                if (qr) {
                    for ((k, v) in mobileHeaders()) {
                        conn.setRequestProperty(k, v)
                    }
                }
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val respText = stream?.bufferedReader(Charsets.UTF_8)?.readText().orEmpty()
                sb.append("[3] HTTP $code (${System.currentTimeMillis() - t0}ms)\n")
                sb.append(respText.take(160))
            } catch (e: Exception) {
                sb.append(tr("diag_http_fail").format(System.currentTimeMillis() - t0))
                sb.append("${e.javaClass.name}: ${e.message}")
            }
            show()
        }
    }

    override fun onDestroy() {
        pairingGeneration++
        pairingPolling = false
        recognizer?.destroy()
        tts?.shutdown()
        super.onDestroy()
    }
}
