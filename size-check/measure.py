"""size-check가 만든 APK의 크기를 apkanalyzer와 zip 목록으로 나눠 표로 낸다.

사용: python3 measure.py <apk 폴더>
폴더 안의 <맛>.apk를 읽어 base.apk와의 차이를 KB(1000바이트)로 보인다.
"""

import os
import subprocess
import sys
import zipfile

ORDER = ["base", "ui", "ui10", "board", "player", "editor", "notifications", "all", "ui10-locales", "all-locales"]
LABELS = {
    "base": "빈 Compose 앱(기준)",
    "ui": "kinetica-ui, 테마와 버튼만",
    "ui10": "kinetica-ui, 대표 컴포넌트 10개",
    "board": "ui10 + kinetica-board-compose",
    "player": "ui10 + kinetica-player-compose",
    "editor": "ui10 + kinetica-editor-compose",
    "notifications": "ui10 + kinetica-ui-notifications",
    "all": "ui10 + 보드, 플레이어, 에디터",
    "ui10-locales": "ui10, localeFilters en·ko",
    "all-locales": "all, localeFilters en·ko",
}


def apkanalyzer():
    sdk = os.environ.get("ANDROID_HOME") or os.path.expanduser("~/Library/Android/sdk")
    return os.path.join(sdk, "cmdline-tools", "latest", "bin", "apkanalyzer")


def analyze(path):
    tool = apkanalyzer()
    raw = int(subprocess.check_output([tool, "apk", "file-size", path], text=True).strip())
    download = int(subprocess.check_output([tool, "apk", "download-size", path], text=True).strip())
    dex = res = 0
    with zipfile.ZipFile(path) as z:
        for info in z.infolist():
            name = info.filename
            if name.startswith("classes") and name.endswith(".dex"):
                dex += info.compress_size
            elif name == "resources.arsc" or name.startswith("res/"):
                res += info.compress_size
    return {"raw": raw, "download": download, "dex": dex, "res": res}


def kb(value):
    return f"{value / 1000:,.0f}"


def delta(value):
    return f"+{value / 1000:,.0f}" if value >= 0 else f"−{-value / 1000:,.0f}"


def main():
    folder = sys.argv[1]
    sizes = {}
    for name in ORDER:
        path = os.path.join(folder, name + ".apk")
        if os.path.exists(path):
            sizes[name] = analyze(path)
    base = sizes["base"]
    print("| 앱 | APK | 기준 대비 | 내려받기 크기 | 기준 대비 | dex 기준 대비 | 리소스 기준 대비 |")
    print("| --- | ---: | ---: | ---: | ---: | ---: | ---: |")
    for name, s in sizes.items():
        print(
            f"| {LABELS[name]} | {kb(s['raw'])} | {delta(s['raw'] - base['raw'])} | {kb(s['download'])} | "
            f"{delta(s['download'] - base['download'])} | {delta(s['dex'] - base['dex'])} | {delta(s['res'] - base['res'])} |"
        )


if __name__ == "__main__":
    main()
