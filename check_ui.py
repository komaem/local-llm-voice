#!/usr/bin/env python3
"""音声会話アプリの実機なし品質チェック。

レイアウトがコード生成（MainActivity.kt）のため、ソースからラベル・文字サイズ・
色を読み取り、画面幅360dp想定で「収まるか」を計算で検証する。
あわせて配色のコントラスト比（WCAG）と、静的な問題パターンを確認する。

使い方: python3 check_ui.py [MainActivity.ktのパス]
終了コード: FAILがあれば1、なければ0（WARNは0）。
"""
import math
import re
import sys
import unicodedata
from pathlib import Path

SRC = Path(sys.argv[1]) if len(sys.argv) > 1 else (
    Path(__file__).parent / "app/src/main/java/jp/voicechat/MainActivity.kt")
code = SRC.read_text(encoding="utf-8")

# 翻訳表 tr("key") を日本語文言へ展開して従来検査を続ける
_strings = {}
for _m in re.finditer(r'"(\w+)" to listOf\("((?:[^"\\]|\\.)*)"', code):
    _strings[_m.group(1)] = _m.group(2)
code = re.sub(r'tr\("(\w+)"\)',
              lambda m: '"' + _strings.get(m.group(1), m.group(1)) + '"',
              code)

SCREEN_W = 360.0          # dp
DENSITY = 2.625           # 代表的な端末の密度（px→dp換算用）
results = []              # (level, message)


def report(level, msg):
    results.append((level, msg))
    print(f"[{level}] {msg}")


# ---------- 文字幅の概算 ----------
def text_width_dp(text, sp, font_scale=1.0):
    """全角=1em、半角英数=0.55em、空白=0.3em、絵文字=1.2emで概算。"""
    w = 0.0
    for ch in text:
        if ch == " ":
            w += 0.30
        elif ord(ch) >= 0x1F300 or ch in "🎤":
            w += 1.20
        elif unicodedata.east_asian_width(ch) in ("W", "F"):
            w += 1.00
        elif ch in "…・│─┼":
            w += 1.00
        else:
            w += 0.55
    return w * sp * font_scale


def root_padding_dp():
    m = re.search(r"val root = LinearLayout.*?setPadding\(dp\((\d+)\),",
                  code, re.S)
    if m:
        return float(m.group(1))
    m = re.search(r"val root = LinearLayout.*?setPadding\((\d+),", code, re.S)
    px = int(m.group(1)) if m else 24
    return px / DENSITY


def button_padding_dp(label):
    """styleButton既定は左右16dp。個別指定があればそれを使う。"""
    if f'rowButton("{label}"' in code:
        m = re.search(r"fun rowButton.*?setPadding\(dp\((\d+)\),",
                      code, re.S)
        if m:
            return float(m.group(1))
    m = re.search(r'text = "' + re.escape(label) +
                  r'".{0,300}?setPadding\(dp\((\d+)\),', code, re.S)
    if m:
        return float(m.group(1))
    m = re.search(r'text = "' + re.escape(label) + r'".{0,300}?setPadding\((\d+),',
                  code, re.S)
    if m:
        return int(m.group(1)) / DENSITY
    # styleButton既定の左右余白
    m = re.search(r"fun styleButton.*?setPadding\(dp\((\d+)\),", code, re.S)
    return float(m.group(1)) if m else 16 / DENSITY


def find_button(label):
    """ラベルから (textSize sp, 背景色hex or None) を取り出す。"""
    # rowButton("label", "#hex")
    m = re.search(r'rowButton\("' + re.escape(label) +
                  r'",\s*"(#[0-9A-Fa-f]{6})"\)', code)
    if m:
        # rowButton内の textSize
        rm = re.search(r"fun rowButton.*?textSize = ([\d.]+)f", code, re.S)
        return (float(rm.group(1)) if rm else 15.0), m.group(1)
    # styleButton(Button... text = "label" ... }, "#hex")
    m = re.search(r'text = "' + re.escape(label) +
                  r'"(.{0,2500}?)\},\s*"(#[0-9A-Fa-f]{6})"\)', code, re.S)
    if m:
        tm = re.search(r"textSize = ([\d.]+)f", m.group(1))
        return (float(tm.group(1)) if tm else 14.0), m.group(2)
    # 動的ラベル（認識中・スレッド名入り）は既知の文字サイズで評価する
    if label.startswith("聞いています") or label.startswith("スレッド選択"):
        return 15.0, None
    return None, None


def check_fit(name, label, avail_dp, font_scale=1.0, note=""):
    sp, _ = find_button(label)
    if sp is None:
        report("WARN", f"{name}: ラベル「{label}」がソースに見つからない")
        return
    pad2 = 2 * button_padding_dp(label)
    need = text_width_dp(label, sp, font_scale) + pad2
    if need > avail_dp and "setAutoSizeTextTypeUniformWithConfiguration" in code:
        need_min = text_width_dp(label, 10, font_scale) + pad2
        if need_min <= avail_dp:
            report("PASS", f"{name}: 「{label}」自動縮小で収まる"
                           f"（最小時{need_min:.0f}dp / 使用可能{avail_dp:.0f}dp）")
            return
    level = "PASS" if need <= avail_dp else "FAIL"
    report(level, f"{name}: 「{label}」必要{need:.0f}dp / 使用可能{avail_dp:.0f}dp"
                  f"（{sp:.0f}sp, 文字拡大{font_scale}倍）{note}")


# ---------- 1. レイアウトの収まり ----------
print("=== レイアウト（画面幅360dp想定） ===")
pad = root_padding_dp()
inner = SCREEN_W - 2 * pad
print(f"ルート余白 {pad:.1f}dp×2 → 内側 {inner:.0f}dp")

# 下段3ボタン（weight=1で均等）
each = (inner - 16) / 3  # ボタン間隔8dp×2
for label in ["🎤 話す", "読み上げ停止", "表示クリア"]:
    check_fit("下段3ボタン", label, each)
# 認識中ラベル（micBtn.textの差し替え）
m = re.search(r'micBtn\.text = if \(on\) "([^"]+)"', code)
if m:
    check_fit("下段3ボタン(認識中)", m.group(1), each)
# 文字拡大1.3倍でも切れないか（単一行ボタン）
for label in ["読み上げ停止", "表示クリア"]:
    check_fit("下段3ボタン(拡大時)", label, each, font_scale=1.3)

# 入力行: 入力欄(weight=1) + 指示文履歴 + 送信
hist_sp, _ = find_button("指示文履歴")
send_sp, _ = find_button("送信")
if hist_sp and send_sp:
    hist_w = text_width_dp("指示文履歴", hist_sp) + 2 * button_padding_dp("指示文履歴")
    # 送信はminWidth未解除ならMaterial既定88dp
    send_min = 72
    send_w = max(send_min,
                 text_width_dp("送信", send_sp) + 2 * button_padding_dp("送信"))
    input_w = inner - hist_w - send_w - 16  # ボタン間隔8dp×2
    level = "PASS" if input_w >= 120 else "FAIL"
    report(level, f"入力行: 入力欄に残る幅 {input_w:.0f}dp"
                  f"（指示文履歴{hist_w:.0f}dp + 送信{send_w:.0f}dp）")

# 全幅ボタン
for label in ["設定を保存", "接続テスト",
              "QRコードで連携", "ワークスペース選択", "QR連携を解除",
              "ライセンス表記"]:
    check_fit("全幅ボタン", label, inner)
# スレッド選択ボタンは省略表示あり。既定名で収まるかだけ見る
check_fit("スレッド選択", "スレッド選択: 既定スレッド", inner,
          note="（長い名前は末尾省略）")

# ラジオ行（横並び）
for row_name, labels in [("接続先", ["LM Studio直接", "AnythingLLM経由"]),
                         ("認証方式", ["QR連携", "APIキー"])]:
    radio_w = 0.0
    for label in labels:
        radio_w += text_width_dp(label, 14) + 32  # ボタン描画分
    report("PASS" if radio_w <= inner else "FAIL",
           f"{row_name}ラジオ行: 必要{radio_w:.0f}dp / 使用可能{inner:.0f}dp")

# チェックボックス行（全幅）
for label in ["エージェントとして送る（@agent）", "音声認識後すぐ送信する"]:
    need = text_width_dp(label, 14) + 32
    report("PASS" if need <= inner else "FAIL",
           f"チェック行: 「{label}」必要{need:.0f}dp / 使用可能{inner:.0f}dp")

# 設定欄の高さ: 項目数から概算し、スクロール可能かを確認
field_h = 52 + 8 + 22   # EditText＋下余白＋ラベル
items = [("接続先ラジオ", 48), ("ホスト", field_h),
         ("LM欄3つ/AnythingLLM欄", 3 * field_h),
         ("QR連携欄（ラジオ・ボタン3つ・状態）", 48 + 3 * 60 + 32),
         ("システムプロンプト3行", 3 * 24 + 32),
         ("読み上げ速度", 48), ("設定を保存", 52),
         ("自動送信チェック", 48), ("注記", 24), ("接続テスト", 52)]
settings_h = sum(h for _, h in items)
bottom_h = 52 + 48 + 52 + 52   # 設定トグル+チェック+スレッド+入力行+下段は別途
screen_h = 740
scrollable = bool(re.search(r"settingsScroll|ScrollView\(this\)\.apply \{\s*\n?\s*addView\(settingsBox\)", code))
if settings_h + bottom_h + 52 > screen_h and not scrollable:
    report("FAIL", f"設定欄: 高さ概算{settings_h:.0f}dp＋下部操作で画面高{screen_h}dpを"
                   "超えるのにスクロールできない（IME表示時はさらに狭い）")
else:
    report("PASS", f"設定欄: 高さ概算{settings_h:.0f}dp、"
                   f"スクロール{'可' if scrollable else '不要'}")

# ダイアログ（幅は画面の約9割）
dlg_w = SCREEN_W * 0.9
for title in re.findall(r'\.setTitle\("([^"]+)"\)', code):
    need = text_width_dp(title, 20) + 48
    report("PASS" if need <= dlg_w else "WARN",
           f"ダイアログ題名: 「{title}」必要{need:.0f}dp / 幅{dlg_w:.0f}dp"
           "（超える場合は折り返し・省略の可能性）")


# ---------- 2. コントラスト比 ----------
print("\n=== コントラスト比（WCAG、通常文字4.5以上） ===")


def luminance(hexcolor):
    h = hexcolor.lstrip("#")
    rgb = [int(h[i:i + 2], 16) / 255 for i in (0, 2, 4)]
    rgb = [c / 12.92 if c <= 0.03928 else ((c + 0.055) / 1.055) ** 2.4
           for c in rgb]
    return 0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2]


def contrast(fg, bg):
    l1, l2 = luminance(fg), luminance(bg)
    if l1 < l2:
        l1, l2 = l2, l1
    return (l1 + 0.05) / (l2 + 0.05)


# ボタン: 白文字 × 背景色（ソースから抽出）
for label in ["🎤 話す", "読み上げ停止", "表示クリア", "送信", "指示文履歴",
              "設定を保存", "接続テスト",
              "QRコードで連携", "ワークスペース選択", "QR連携を解除",
              "ライセンス表記"]:
    _, bg = find_button(label)
    if bg is None:
        report("WARN", f"ボタン「{label}」の背景色が取れない")
        continue
    r = contrast("#FFFFFF", bg)
    report("PASS" if r >= 4.5 else "FAIL",
           f"ボタン「{label}」白文字/{bg}: {r:.2f}")
m = re.search(r'threadBtn = styleButton\(.*?,\s*"(#[0-9A-Fa-f]{6})"\)', code, re.S)
if m:
    r = contrast("#FFFFFF", m.group(1))
    report("PASS" if r >= 4.5 else "FAIL",
           f"ボタン「スレッド選択」白文字/{m.group(1)}: {r:.2f}")

# 本文・状態・見出し等の既知の組み合わせ（色がソースにあることも確認）
pairs = [
    ("本文", "#EDF1F6", "#141922"),
    ("自分の発言", "#BBDEFB", "#141922"),
    ("自分の見出し", "#64B5F6", "#141922"),
    ("LLM見出し/見出し", "#A5D6A7", "#141922"),
    ("状態表示", "#FFCC80", "#141922"),
    ("リンク", "#82B1FF", "#141922"),
    ("引用/注記", "#B0BEC5", "#141922"),
    ("水平線/表罫線", "#9E9E9E", "#141922"),
    ("入力欄文字", "#FFFFFF", "#1D232E"),
    ("入力欄ヒント", "#8A97A8", "#1D232E"),
    ("コード文字", "#FFCC80", "#263238"),
    ("コードブロック", "#ECEFF1", "#263238"),
    ("スピナー選択/ドロップダウン", "#FFFFFF", "#263238"),
    ("ダイアログ題名", "#FFFFFF", "#212121"),
    ("ダイアログ閉じる", "#80CBC4", "#212121"),
    ("履歴項目", "#FFFFFF", "#1D232E"),
    ("スレッド項目", "#FFFFFF", "#141922"),
    ("QR連携状態", "#A7C4BC", "#171B22"),
    ("ワークスペース項目", "#FFFFFF", "#141922"),
]
for name, fg, bg in pairs:
    if fg not in code and fg != "#FFFFFF":
        report("WARN", f"{name}: 前景色{fg}がソースにない（要確認）")
        continue
    r = contrast(fg, bg)
    report("PASS" if r >= 4.5 else "FAIL", f"{name} {fg}/{bg}: {r:.2f}")


# ---------- 3. 静的チェック ----------
print("\n=== 静的チェック ===")

# 文字色未指定のTextView/EditText/CheckBox/RadioButton生成
for m in re.finditer(r"(TextView|EditText|CheckBox|RadioButton)\(this\)\.apply \{",
                     code):
    block = code[m.start():m.start() + 600]
    # applyブロックの終わりは大雑把に次の空行まで
    block = block.split("\n        }\n")[0].split("\n    }\n")[0]
    if "setTextColor" not in block:
        line = code[:m.start()].count("\n") + 1
        report("FAIL", f"文字色未指定の{m.group(1)}生成（{line}行目付近）")
report("PASS", "文字色指定の確認完了（上記以外は指定あり）")

# 未使用import
body = re.sub(r"^import .*$", "", code, flags=re.M)
for m in re.finditer(r"^import ([\w.]+)$", code, re.M):
    name = m.group(1).split(".")[-1]
    if name == "*":
        continue
    if not re.search(r"\b" + re.escape(name) + r"\b", body):
        report("WARN", f"未使用import: {m.group(1)}")

# !! の使用（null安全性）
for m in re.finditer(r"!!", code):
    line = code[:m.start()].count("\n") + 1
    report("WARN", f"!! 使用（{line}行目）: "
                   + code.splitlines()[line - 1].strip()[:70])

# 空catch
for m in re.finditer(r"catch \(e: \w+\) \{ ?\}", code):
    line = code[:m.start()].count("\n") + 1
    report("WARN", f"空catch（{line}行目）")

# 重複setPadding（同じ変数へ連続）
for m in re.finditer(r"(\w+)\.setPadding\(([^)]+)\)", code):
    var, args = m.group(1), m.group(2)
    if re.search(re.escape(var) + r" = styleButton\(Button\(this\)\.apply \{"
                 r".{0,400}?setPadding\(" + re.escape(args) + r"\)", code, re.S):
        line = code[:m.start()].count("\n") + 1
        report("WARN", f"setPadding重複（{line}行目、{var}）")

# 送信時の入力消失: 入力欄を空にしてから検証で戻る経路
if re.search(r'input\.setText\(""\)\s*;\s*send\(t\)', code) and \
        "設定でホストを入力してください" in code:
    report("FAIL", "送信ボタンは検証前に入力欄を空にするため、"
                   "ホスト未入力等で送信できないと入力が消える")
else:
    report("PASS", "送信失敗時に入力が消える経路なし")

# 同時送信の防止
if re.search(r"\bsending\b|isSending|sendInProgress", code):
    report("PASS", "同時送信の防止あり")
else:
    report("FAIL", "同時送信の防止がない（履歴・表示領域の競合が起きうる）")

# ワークスペースslugのURLエンコード
if "Uri.encode(slug)" in code or "Uri.encode(workspaceSlug)" in code:
    report("PASS", "ワークスペースslugをURLエンコードしている")
else:
    report("WARN", "ワークスペースslugがURLエンコードされていない"
                   "（空白等を含むと壊れる）")

# ポート欄の入力タイプ
if "TYPE_CLASS_NUMBER" in code:
    report("PASS", "ポート欄に数値入力タイプ指定あり")
else:
    report("WARN", "ポート欄に数値入力タイプ指定がない")

# QR連携: 必須の処理と権限がそろっているか
qr_checks = [
    ("QR読み取り画面の起動", "QrScanActivity" in code),
    ("連携URLの検証（/api/mobile）", '"/api/mobile"' in code),
    ("localhost QRの拒否", '"localhost"' in code),
    ("端末登録（/register）", '"/register"' in code or
     'baseUrl}/register' in code or '$baseUrl/register' in code),
    ("承認待ち確認（/auth）", "$mobileBaseUrl/auth" in code),
    ("端末トークンヘッダー",
     "x-anythingllm-mobile-device-token" in code),
    ("ワークスペース一覧（send/workspaces）",
     "send/workspaces" in code),
    ("QR連携送信（send/stream-chat）", "send/stream-chat" in code),
    ("新規スレッド（send/new-thread）", "send/new-thread" in code),
    ("連携解除（send/unregister-device）",
     "send/unregister-device" in code),
    ("ライセンス表記（ZXing/Apache-2.0）",
     "ZXing core" in code and "Apache License" in code),
    ("ワークスペース未選択時の案内",
     "ワークスペースが未選択です" in code),
    ("ワークスペース一覧からAPIキーへ戻る",
     "APIキーへ戻る" in code),
    ("設定ギアボタン（contentDescription付き）",
     "ic_gear" in code and
     'contentDescription = "設定"' in code),
    ("設定欄は画面全体を使う",
     "setSettingsOpen" in code and "mainViews" in code),
    ("横向きはコンテンツ領域を最大化",
     "topRowView.visibility" in code and "gearBtnView" in code),
    ("横向きでも並び順は縦向きと同じ",
     "縦向きと同じ並び順のまま2行" in code),
    ("アプリ名の左にアプリアイコン",
     "ic_launcher" in code and "appIcon" in code),
    ("横向きは会話欄全幅",
     "横長の表が見えるよう会話欄を全幅" in code),
    ("横向き2列レイアウト",
     "layoutForOrientation" in code and
     "onConfigurationChanged" in code),
    ("生成中の経過表示",
     "モデルのロードに時間がかかる場合があります" in code and "streamLastChunkAt" in code),
    ("回転でアクティビティを破棄しない",
     "configChanges" in (SRC.parents[3] / "AndroidManifest.xml")
     .read_text(encoding="utf-8").split("MainActivity")[1]
     .split("</activity>")[0] and
     "onSaveInstanceState" in code),
    ("スレッド長押し削除",
     "confirmDeleteThread" in code and "httpDelete" in code),
    ("履歴回収の診断情報",
     "lastRecoveryDiag" in code and "履歴回収できず" in code),
    ("QR連携の履歴回収",
     "recoverMobileFromHistory" in code and
     "findRecoveredChat" in code),
    ("音声認識の使い回しと自動再開",
     "ERROR_SERVER_DISCONNECTED" in code and
     "startListening(retry = true)" in code and
     "recognizer?.destroy()" not in code.split(
         "private fun startListening")[1].split("private class")[0]),
    ("アプリ名と副題", "ローカルLLMと話す" in code),
    ("設定カードと入力欄ラベル",
     "rounded(\"#171B22\"" in code and 'label("ホスト' in code),
]
for name, ok in qr_checks:
    report("PASS" if ok else "FAIL", f"QR連携: {name}")
manifest = SRC.parents[3] / "AndroidManifest.xml"
if manifest.exists():
    mtext = manifest.read_text(encoding="utf-8")
    report("PASS" if "android.permission.CAMERA" in mtext else "FAIL",
           "QR連携: AndroidManifestにCAMERA権限")
    report("PASS" if ".QrScanActivity" in mtext else "FAIL",
           "QR連携: AndroidManifestにQrScanActivity登録")
    qr_src = SRC.parent / "QrScanActivity.kt"
    qr_code = qr_src.read_text(encoding="utf-8") if qr_src.exists() else ""
    report("PASS" if "読み取る" in qr_code and
           "manualRequested" in qr_code else "FAIL",
           "QR連携: 手動「読み取る」ボタン")
    report("PASS" if "InvertedLuminanceSource" in qr_code and
           "GlobalHistogramBinarizer" in qr_code else "FAIL",
           "QR連携: 反転・別二値化の解析方式")
    gear_asset = SRC.parents[3] / "res" / "drawable" / "ic_gear.xml"
    report("PASS" if gear_asset.exists() else "FAIL",
           "歯車アイコン（res/drawable/ic_gear.xml）")
    license_asset = (SRC.parents[3] / "assets" / "licenses" /
                     "Apache-2.0.txt")
    report("PASS" if license_asset.exists() else "FAIL",
           "QR連携: Apache-2.0ライセンス文（assets）")
else:
    report("WARN", "QR連携: AndroidManifestが見つからない")

print()
fails = [m for lv, m in results if lv == "FAIL"]
warns = [m for lv, m in results if lv == "WARN"]
print(f"結果: FAIL {len(fails)}件 / WARN {len(warns)}件 / "
      f"PASS {sum(1 for lv, _ in results if lv == 'PASS')}件")
sys.exit(1 if fails else 0)
