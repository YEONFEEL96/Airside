# Airside

[English](README.md) | [한국어](README.ko.md) | 日本語

モバイルデータ通信やインターネット接続がない機内モードの環境でも、BluetoothとWi-Fiだけで近くの友達とグループチャットや写真共有ができるAndroid向けオフラインメッセンジャーです。

---

## スクリーンショット

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/ja_oobe.png" width="200" alt="起動画面" /><br /><sub>1. スタート画面</sub></td>
    <td align="center"><img src="docs/screenshots/ja_lobby.png" width="200" alt="搭乗券プロフィール設定" /><br /><sub>2. 搭乗券 (プロフィール)</sub></td>
    <td align="center"><img src="docs/screenshots/ja_gates.png" width="200" alt="ゲートを探す" /><br /><sub>3. ゲートを探す</sub></td>
    <td align="center"><img src="docs/screenshots/ja_chat.png" width="200" alt="オフライングループチャット" /><br /><sub>4. グループチャット</sub></td>
    <td align="center"><img src="docs/screenshots/ja_chat_dark.png" width="200" alt="ダークモードチャット" /><br /><sub>5. ダークモード</sub></td>
  </tr>
</table>

---

## ダウンロードとインストール

[GitHub Releases](https://github.com/YEONFEEL96/Airside/releases/latest) ページから最新の署名済みAPKをダウンロードし、Android 8.0 (API 26) 以上の端末にインストールしてください。

---

## 使い方

1. 端末の準備: 機内モードをオンにした状態でも、BluetoothとWi-Fiをオンにしてください。Wi-Fiルーターへの接続やモバイルデータ通信は必要ありません。
2. 権限の許可: 近くの端末を見つけて接続するため、付近のデバイス(BluetoothとWi-Fi)の権限を許可してください。通知権限は任意ですが、許可するとバックグラウンドでの接続維持とメッセージ通知が安定します。
3. 搭乗券(プロフィール)の設定: ニックネーム、プロフィールアイコン、背景カラーを選びます。
4. ゲートを開く、または参加する:
   - ホスト: ルームを作るをタップし、ゲート名(必要に応じてパスワードも設定可能)を入力してルームを開きます。
   - ゲスト: ルームに参加をタップすると、近くで開かれているゲートが空港の案内表示板のように一覧表示されます。参加したいゲートをタップして入室します。
5. チャットと写真共有: テキストメッセージや `@メンション`、圧縮画質またはオリジナル画質での写真送信ができます。画面上部の盾アイコンをタップすると、ルームの暗号化セキュリティコードをいつでも確認できます。

---

## 主な機能

- 完全オフラインのグループチャット: インターネットやモバイル通信なしで、BluetoothとWi-Fi Directを通じて近くのAndroid端末同士を直接接続します。
- エンドツーエンド暗号化 (E2EE): すべてのメッセージと写真は参加者間で暗号化して送受信され、パスワード付きルームやセキュリティコード確認にも対応しています。
- 高速な写真共有: 先行サムネイルプレビューを表示しながら画像を送信し、圧縮またはオリジナル画質の選択、送信失敗時の再送信、全画面ビューアからのギャラリー保存に対応しています。
- ホスト自動引き継ぎと接続維持: フォアグラウンドサービスで接続を保ち、ホストが抜けた場合も残りのメンバーから新しいホストを自動で引き継ぎます。一時的に分断されたルームも自動で統合されます。
- 快適なチャットUX: 動物や旅行テーマのプロフィールアイコン、`@メンション` のオートコンプリートと通知、スクロール時の未読メッセージジャンプチップ、端末内のローカル履歴保存、システムの12/24時間表示連動、ダークモード(`#0E0E0E`)に対応しています。
- 多言語対応: 端末のシステム言語に応じて、日本語、英語、韓国語(その他の言語は英語)に自動切り替えされます。

---

## よくある質問 (Q&A)

### Q. どの端末で動作しますか？ (動作条件)
Airsideは Android 8.0 (API 26) 以上で動作し、オフライン探索と通信に Google [Nearby Connections](https://developers.google.com/nearby/connections/overview) を使用しているため、Googleモバイルサービス(GMS)が必要です。
- 一般的なAndroid端末: Samsung、Google Pixel、Motorolaなど、GMSを搭載したほとんどのAndroidスマートフォンで動作します。
- GMS対応の中国メーカー端末: Xiaomi、OPPO、vivoなど、GMSが有効になっている端末でも動作します。
- HuaweiなどのGMS非搭載端末: Google Play開発者サービスがないHuawei端末では、近くのルームの探索や接続が動作しない場合があります。
- 最近の中国端末でのAPKインストール制限について: 最近発売またはアップデートされた一部の中国Android端末では、自己署名(self-signed)APKの直接インストールがブロックされ、開発者証明書がない旨の警告が表示される場合があります。直接インストールできない場合は端末のセキュリティ設定を確認するか、PCから `adb install` をお試しください。関連する方針については [Android Developer Verification 公式発表](https://android-developers.googleblog.com/2026/06/android-developer-verification.html) および [公式ドキュメント](https://developer.android.com/developer-verification) をご参照ください。

### Q. 対応している言語は何ですか？
端末のシステム言語に合わせて日本語、英語、韓国語を自動サポートします(その他の言語環境では英語で表示されます)。

### Q. 本当に機内モードのままインターネットなしで動きますか？
はい。機内モードをオンにしたあと、BluetoothとWi-Fiのスイッチだけをオンにしてください(Wi-Fiネットワークへの接続は不要です)。端末同士が直接通信します。

### Q. アプリが求める権限は何に使われますか？
- 付近のデバイス (Bluetooth、Wi-Fi): 近くの端末をオフラインで探索および接続するための必須権限です。Android 12以降では位置情報の取得に使用しないことが明示されています。
- 位置情報 (Android 11以下のみ): 旧バージョンのAndroid仕様上、BluetoothやWi-Fiのスキャンに必要となります。GPSなどの位置情報を収集したり送信したりすることはありません。
- 通知 (任意): 新着メッセージや `@メンション` の通知、およびバックグラウンド接続サービスの維持に使用します。
- ストレージ (Android 9以下のみ): 受信した写真をギャラリーに保存するときのみ使用します。

### Q. チャットではどのような機能が使えますか？
- カスタムプロフィールアイコンとカラーを使ったリアルタイムグループチャット
- `@メンション` の入力補完、ハイライト表示、通知
- 写真共有 (先行サムネイルプレビュー、圧縮/オリジナル選択、失敗時の再送信、全画面表示、ギャラリー保存)
- 過去の履歴を見ているときに新着メッセージへ戻るチップ表示
- 暗号化セキュリティコード確認ダイアログと参加者一覧ドロワー
- 端末内へのチャット履歴保存

### Q. だいたい何メートルくらい離れていても使えますか？
- 室内や飛行機の機内: 座席や壁などの障害物や周囲の電波環境にもよりますが、目安として約10mから30m程度の範囲で安定して使えます。
- 見通しのよい屋外: Wi-Fi Directで接続が維持されている環境では、最大で約50mから100m程度まで通信できる場合があります。
- 最初にルームを探して参加するときはBluetooth探索が先に行われるため、ホストから約10mから20m以内にいると最もスムーズに接続できます。

### Q. 1つのグループに最大何人まで参加できますか？
アプリ側で固定の人数上限は設けていません。Google Nearby Connectionsのスター型トポロジ(`P2P_STAR`、ホスト端末が各参加者へ中継する方式)を採用しているため、実際の端末ハードウェア(Wi-Fi DirectやBluetoothチップ)や周囲の電波状況により、同時接続はおよそ5人から8人前後が安定して使いやすい目安です。参加者が多い場合、大容量のオリジナル写真送信には時間がかかることがあります。

### Q. ホストが退出したり接続が切れたりすると会話は終わりますか？
ホストが明示的にルームを閉じずに離脱したり通信が途切れたりした場合、残りの参加者から自動的に新しいホストが選ばれて会話を続けられます。一時的にグループが分かれても、再び近づくと自動で統合されます。

### Q. メッセージや写真は外部サーバーに送信されますか？
いいえ。Airsideは外部サーバーやクラウドを使用していません。すべてのメッセージと写真は暗号化された状態で近くの端末同士の間だけで直接やり取りされます。

---

## ソースからビルドする

JDK 17 と Android SDK (API 36) が必要です。

```bash
# ユニットテストの実行
./gradlew testDebugUnitTest

# デバッグAPKのビルド
./gradlew assembleDebug
```

出力先: `app/build/outputs/apk/debug/app-debug.apk`

> Android Studio以外からビルドする場合は、プロジェクトルートに `local.properties`(`sdk.dir=/path/to/Android/Sdk`)を作成してください。

---

## 技術スタック

- 言語とUI: Kotlin, Jetpack Compose (Material 3)
- オフライン通信: Google Play Services Nearby Connections (`19.3.0`)
- ローカル保存: AndroidX Room (`2.7.1`) + KSP
- メディアとアイコン: Coil Compose, AndroidX ExifInterface, Lucide Icons Compose
- 動作環境: Android 8.0以上 (`minSdk 26`, `targetSdk 36`, JDK 17)

---

## サードパーティ素材とクレジット

- Noonnu Basic Gothic: SIL Open Font License 1.1
- Wanted Sans: SIL Open Font License 1.1 ([wanteddev/wanted-sans](https://github.com/wanteddev/wanted-sans))
- Pretendard & Pretendard JP: SIL Open Font License 1.1 ([orioncactus/pretendard](https://github.com/orioncactus/pretendard))
- Fluent Emoji (3D): MIT License ([microsoft/fluentui-emoji](https://github.com/microsoft/fluentui-emoji))
- Lucide Icons: ISC License ([lucide-icons/lucide](https://github.com/lucide-icons/lucide))

## ライセンス

[MIT License](LICENSE) の下で公開されています。
