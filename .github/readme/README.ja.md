<div align="center">

<img src="../../docs/assets/feature.png" width="720" alt="Senstrument">

**スマートフォンのすべてのセンサー、システム情報、温度ゾーンを、ひとつのアプリでリアルタイムに。**

[![Latest release](https://img.shields.io/github/v/release/DrummingBird1/Senstrument)](https://github.com/DrummingBird1/Senstrument/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/DrummingBird1/Senstrument/total)](https://github.com/DrummingBird1/Senstrument/releases)
[![Android CI](https://github.com/DrummingBird1/Senstrument/actions/workflows/android-ci.yml/badge.svg)](https://github.com/DrummingBird1/Senstrument/actions/workflows/android-ci.yml)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](../../LICENSE)

[English](../../README.md) · [עברית](README.he.md) · [Español](README.es.md) · [العربية](README.ar.md) · [Français](README.fr.md) · [Deutsch](README.de.md) · [Português](README.pt.md) · [Русский](README.ru.md) · [中文](README.zh.md) · **日本語** · [हिन्दी](README.hi.md)

### [⬇ APK をダウンロード](https://github.com/DrummingBird1/Senstrument/releases/latest) · [ウェブサイト](https://senstrument.pages.dev/ja/) · [ウェブダッシュボード](https://senstrument-web.pages.dev) · [プライバシーポリシー](https://senstrument.pages.dev/privacy)

<sub>Senstrument · PhoneLab (1.x)</sub>

</div>

Senstrument は、端末のハードウェアがいま何をしているかを知りたい人のためのアプリです。センサーを試す開発者、温度を気にする人、中古端末を買う人、そして好奇心旺盛な人に。

**広告なし · アカウント不要 · インターネット権限なし。** 測定値は端末の外に出ません。

## スクリーンショット

<div align="center">
<img src="../../fastlane/metadata/android/en-US/images/phoneScreenshots/1_measure.png" width="15%" alt="measure"> <img src="../../fastlane/metadata/android/en-US/images/phoneScreenshots/2_monitor.png" width="15%" alt="monitor"> <img src="../../fastlane/metadata/android/en-US/images/phoneScreenshots/3_device_check.png" width="15%" alt="device check"> <img src="../../fastlane/metadata/android/en-US/images/phoneScreenshots/4_tools.png" width="15%" alt="tools"> <img src="../../fastlane/metadata/android/en-US/images/phoneScreenshots/5_device.png" width="15%" alt="device"> <img src="../../fastlane/metadata/android/en-US/images/phoneScreenshots/6_record.png" width="15%" alt="record">
</div>

## 機能

| 画面 | できること |
|---|---|
| 📡 **測定** | 最大 24 種類のセンサー、GPS の速度と高度、音量を、グラフやメーターでリアルタイム表示。カードの検索、並べ替え、非表示。 |
| ✅ **チェック** | 18 種類のガイド付きテストを、クイック、フル、中古端末の 3 コースで。履歴と、テキスト・画像・PDF のレポート。 |
| ⏺ **記録** | センサーと頻度を選び、マーカーを追加、または動き出したら開始。GPS ルートも含めて表示・比較・分析し、CSV で共有。 |
| 🔋 **モニター** | 充放電の電力、時間の見積もり、充電アラート、1 週間の履歴を備えたバッテリーラボ。温度上限つきの負荷テスト。 |
| 🌡 **端末** | 温度、CPU、ストレージ速度も測るベンチマーク、カメラ、コーデック、画面モード、DRM レベル、全センサー。 |
| 🧰 **ツール** | 水準器、傾斜計、定規、真北対応のコンパス、金属探知、照度計、振動、音のスペクトル。 |
| 🔔 **アラートとウィジェット** | 独自のアラート、バッテリー・CPU 温度・任意のセンサーのウィジェット、クイック設定タイル。 |

センサーは端末ごとに異なり、ない項目はアプリが示します。アプリの表示言語は英語、ヘブライ語、スペイン語、アラビア語です。

## 入手方法

| 入手元 | 状況 |
|---|---|
| [GitHub Releases](https://github.com/DrummingBird1/Senstrument/releases) | ✅ Android 8.0 以降向け APK |
| [Obtainium](https://github.com/ImranR98/Obtainium) | ✅ 次を追加： `https://github.com/DrummingBird1/Senstrument` |
| F-Droid | 🕓 予定（レシピは準備済み） |
| IzzyOnDroid | ⏸ 保留中 |
| Google Play | 🕓 近日公開 |

Play 版は Google が署名するため、Play 版と APK を切り替えるには先にアンインストールが必要です。

## 🌐 Senstrument Web

ブラウザーで読み取れる情報を表示する姉妹ダッシュボードです。動き、向き、GPS、明るさ、通信速度テスト、CSV・PNG 出力に対応。インストール不要で、何も送信しません： **[senstrument-web.pages.dev](https://senstrument-web.pages.dev)**

## 開発

Java、Android Views、Material 3 で作られ、ウェブダッシュボードは Vite と TypeScript です。ビルド手順は [CONTRIBUTING](../CONTRIBUTING.md)、設計は [AGENTS.md](../../AGENTS.md)、予定は[ロードマップ](../../ROADMAP.md)（英語）にあります。AI の支援を受けて作成し、開発者が確認しています。

## ライセンス

**[GNU General Public License v3.0](../../LICENSE)**（GPL-3.0-only）の自由ソフトウェアです。

<!-- solvaris-links:start -->

---

<p align="center">
  <b>制作：Solvaris</b><br>
  <a href="https://solvaris-website.pages.dev/projects/phonelab/">プロジェクトページ</a> · <a href="https://solvaris-website.pages.dev/">ほかのアプリ、ゲーム、拡張機能</a>
</p>

<p align="center">
  <a href="https://www.youtube.com/@solvaris-studio"><img src="https://img.shields.io/badge/YouTube-FF0000?logo=youtube&amp;logoColor=white" alt="YouTube"></a>
  <a href="https://www.instagram.com/sol.varis/"><img src="https://img.shields.io/badge/Instagram-E4405F?logo=instagram&amp;logoColor=white" alt="Instagram"></a>
  <a href="https://www.tiktok.com/@solvaris1"><img src="https://img.shields.io/badge/TikTok-000000?logo=tiktok&amp;logoColor=white" alt="TikTok"></a>
</p>

<p align="center">
  このプロジェクトは無料です。役に立ったら、開発を支援できます：
</p>

<p align="center">
  <a href="https://ko-fi.com/solvaris1"><img src="https://img.shields.io/badge/Ko--fi-FF5E5B?logo=kofi&amp;logoColor=white" alt="Ko-fi"></a>
  <a href="https://buymeacoffee.com/solvaris"><img src="https://img.shields.io/badge/Buy%20Me%20a%20Coffee-FFDD00?logo=buymeacoffee&amp;logoColor=black" alt="Buy Me a Coffee"></a>
  <a href="https://www.patreon.com/c/Solvaris"><img src="https://img.shields.io/badge/Patreon-FF424D?logo=patreon&amp;logoColor=white" alt="Patreon"></a>
</p>

<!-- solvaris-links:end -->
