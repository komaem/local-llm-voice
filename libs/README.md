# 同梱ライブラリ

## zxing-core-3.5.3.jar

QRコード読み取りに使う ZXing core 3.5.3。

- 上流: https://github.com/zxing/zxing （タグ `zxing-3.5.3`、コミット `f0f1a94439db0300ff0c4618f4e0a41aa630aeac`）
- ライセンス: Apache License 2.0（jar内の `META-INF/LICENSE` に同梱）
- このjarは、上流の `core/src/main/java` を無改変で
  `javac --release 8 -encoding UTF-8` によりコンパイルして作成した。
  Maven Centralへ接続できない環境のため、公式配布jarではなく自前ビルドである。
- SHA-256: `8864fcc9233c8432758f0f9a5e5f9099f54fe7ba97742c44e70f30db990dce18`

再作成手順:

```bash
git clone --depth 1 --branch zxing-3.5.3 https://github.com/zxing/zxing.git
find zxing/core/src/main/java -name '*.java' > sources.txt
javac --release 8 -encoding UTF-8 -d classes @sources.txt
mkdir -p classes/META-INF && cp zxing/LICENSE classes/META-INF/LICENSE
jar --create --file libs/zxing-core-3.5.3.jar -C classes .
```

GitHub公開時は、公式配布の `com.google.zxing:core:3.5.3` へ差し替えてもよい。

ライセンス表記: アプリの設定「ライセンス表記」から、ZXingの帰属表示と
Apache License 2.0全文（`app/src/main/assets/licenses/Apache-2.0.txt`）を
読めるようにしてある。同じ文面を `libs/LICENSE-zxing.txt` にも置く。
