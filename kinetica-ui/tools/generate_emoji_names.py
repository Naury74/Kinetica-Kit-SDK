"""KEmojiPicker 언어별 이모지 이름 자료를 만든다.

이름은 유니코드 CLDR의 짧은 이름(tts)을 쓴다. 한국어와 영어 이름은 KEmojiData.kt 표에 이미 있으므로 그 밖의
11개 언어만 만든다. 출력은 kinetica-ui/src/main/assets/kinetica_emoji/<언어>.txt이며 첫 줄은 머리글,
그 뒤로 KEmojis.all 순서대로 한 줄에 이름 하나다. CLDR에 이름이 없으면 빈 줄로 두고, 앱은 그 줄을 영어 이름으로 읽는다.

CLDR 판을 바꿀 때:

1. 비어 있는 새 폴더에 npm 묶음 두 개를 내려받아 푼다. 판 번호는 CLDR_VERSION과 같아야 한다.
     https://registry.npmjs.org/cldr-annotations-full/-/cldr-annotations-full-<판>.tgz
     https://registry.npmjs.org/cldr-annotations-derived-full/-/cldr-annotations-derived-full-<판>.tgz
   각각 <폴더>/full, <폴더>/derived 아래에 풀면 package/annotations, package/annotationsDerived가 생긴다.
2. 저장소 밖에서, 내려받은 폴더도 현재 폴더로 두지 않은 채 돌린다.
     python3 -I kinetica-ui/tools/generate_emoji_names.py <폴더>
3. 바뀐 assets와 이 파일의 CLDR_VERSION을 함께 커밋한다. 저장소 NOTICE의 판 번호를 고치고, 묶음의 LICENSE가
   바뀌었으면 assets/kinetica_emoji/LICENSE-unicode.txt도 새것으로 바꾼다. 이 파일은 AAR에 함께 들어가 앱에도 실린다.

내려받은 JSON은 자료로만 읽는다. 표준 라이브러리 밖의 모듈은 쓰지 않는다.
"""

import json
import os
import re
import sys

CLDR_VERSION = "49.0.0"

# 앱이 찾는 파일 이름 -> CLDR 로캘 폴더. zh-CN은 CLDR zh(간체), zh-TW는 zh-Hant, pt-BR은 CLDR pt(브라질)다.
LOCALES = {
    "ja": "ja",
    "zh": "zh",
    "zh-Hant": "zh-Hant",
    "de": "de",
    "es": "es",
    "fr": "fr",
    "pt": "pt",
    "ru": "ru",
    "id": "id",
    "th": "th",
    "vi": "vi",
}

VS16 = "️"
HERE = os.path.dirname(os.path.abspath(__file__))
MODULE = os.path.dirname(HERE)
DATA_KT = os.path.join(MODULE, "src/main/kotlin/com/naury/kinetica/ui/KEmojiData.kt")
OUT_DIR = os.path.join(MODULE, "src/main/assets/kinetica_emoji")


def read_table():
    """KEmojiData.kt의 표에서 (이모지, 영어 이름)을 KEmojis.all 순서대로 읽는다."""
    with open(DATA_KT, encoding="utf-8") as f:
        text = f.read()
    order = ["PEOPLE", "NATURE", "FOOD", "ACTIVITY", "TRAVEL", "OBJECTS", "SYMBOLS", "FLAGS"]
    rows = []
    for name in order:
        match = re.search(r'internal const val EMOJI_%s = """\n(.*?)"""' % name, text, re.S)
        if not match:
            sys.exit("KEmojiData.kt에서 EMOJI_%s를 찾지 못했습니다." % name)
        for line in match.group(1).splitlines():
            if not line.strip():
                continue
            parts = line.lstrip("*").split("|")
            if len(parts) != 3:
                sys.exit("표 줄 모양이 맞지 않습니다: " + line)
            rows.append((parts[0], parts[1]))
    return rows


def load(root, kind, locale):
    folder = "annotations" if kind == "full" else "annotationsDerived"
    path = os.path.join(root, kind, "package", folder, locale, "annotations.json")
    if not os.path.exists(path):
        return {}
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    return data[folder]["annotations"]


def check_version(root):
    for kind in ("full", "derived"):
        path = os.path.join(root, kind, "package", "package.json")
        with open(path, encoding="utf-8") as f:
            version = json.load(f)["version"]
        if version != CLDR_VERSION:
            sys.exit("%s 묶음 판이 %s입니다. CLDR_VERSION(%s)과 맞추세요." % (kind, version, CLDR_VERSION))


def short_name(tables, emoji):
    """CLDR 키는 모양 선택자(U+FE0F)를 빼고 적기도 하므로 그대로, 뺀 모양 순으로 찾는다."""
    for key in (emoji, emoji.replace(VS16, "")):
        for table in tables:
            entry = table.get(key)
            if entry and entry.get("tts"):
                return entry["tts"][0]
    return None


def clean(name):
    # 한 줄에 이름 하나이므로 줄 바꿈은 띄어쓰기로 바꾼다.
    return " ".join(name.split())


def main():
    if len(sys.argv) != 2:
        sys.exit("사용법: python3 -I generate_emoji_names.py <CLDR를 내려받아 푼 폴더>")
    root = os.path.abspath(sys.argv[1])
    check_version(root)
    rows = read_table()

    english = [load(root, "full", "en"), load(root, "derived", "en")]
    differs = [(e, ours, short_name(english, e)) for e, ours in rows if short_name(english, e) != ours]
    if differs:
        print("영어 이름이 CLDR와 다른 이모지 %d개(표의 이름을 그대로 둔다):" % len(differs))
        for emoji, ours, cldr in differs:
            print("  %s  표=%s  CLDR=%s" % (emoji, ours, cldr))

    os.makedirs(OUT_DIR, exist_ok=True)
    for file_name, cldr_locale in LOCALES.items():
        tables = [load(root, "full", cldr_locale), load(root, "derived", cldr_locale)]
        if not tables[0]:
            sys.exit("CLDR에 %s 로캘이 없습니다." % cldr_locale)
        names = []
        missing = 0
        for emoji, _ in rows:
            name = short_name(tables, emoji)
            if name is None:
                missing += 1
                name = ""
            names.append(clean(name))
        path = os.path.join(OUT_DIR, file_name + ".txt")
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            f.write("# CLDR %s %s %d\n" % (CLDR_VERSION, cldr_locale, len(rows)))
            f.write("\n".join(names))
            f.write("\n")
        print("%s: %d개, 빠진 이름 %d개" % (file_name, len(rows), missing))


if __name__ == "__main__":
    main()
