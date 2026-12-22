# 검증 가이드

Kinetica가 무엇을 하는지, SDK로 쓸 만한지 직접 확인하는 순서입니다. 항목마다 해 볼 것, 기대 결과, 같은 동작을 검사하는 자동 테스트를 적었습니다.
기대 결과와 다르면 그 자리에서 메모해 두세요.

## 0. 준비

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew check                                   # 테스트 2,100여 개, lint, 코드 형식, 공개 API 검사
./gradlew :sample-showcase:installDebug
```

- Android 8.0(API 26) 이상 기기가 필요합니다. Android 16 에뮬레이터, API 26 에뮬레이터, Galaxy Z Fold7 실기기(Android 16, 커버 화면과 메인 화면)에서 확인했습니다.
  Android 16 에뮬레이터에서는 화면 만들기 1, 3, 4, 5, 10, 11, 12, 13, 15, 16, 17(저장까지), 18, 19, 20번과 장면 전환 23, 24, 25번을 손으로 해 봤습니다. 넣은 사진과 고친 글자는 앱을 다시 실행해도 남아 있었습니다.
- 설치되는 앱은 **Kinetica** 하나입니다. 첫 화면에서 표면 스타일(글래스, 단색, 톤)과 밝기를 고른 뒤 UI 키트, 모션 효과, 대시보드 보드, 앱 화면 예, 컴포넌트, 화면 이동, 장면 전환, 서버 화면, 화면 만들기 가운데 하나를 엽니다. XML로 만든 화면은 맨 아래 **XML 레이아웃으로 만든 화면 보기**에 있습니다.
- 에뮬레이터는 GPU 가속(`-gpu host`)으로 띄웁니다. 소프트웨어 렌더러인 SwiftShader에서는 블러 때문에 프레임 시간이 크게 늘어납니다.

## 1. UI 키트와 모션 효과 (첫 화면 → UI 키트, 모션 효과, 컴포넌트, 앱 화면 예, 화면 이동, docs 35)

| # | 해 볼 것 | 기대 결과 | 자동 테스트 |
| --- | --- | --- | --- |
| G0 | 첫 화면 **표면 스타일**에서 글래스, 단색, 톤과 밝게, 어둡게를 차례로 고른 뒤 아무 데모나 열기. 데모 상단 바의 표면 버튼으로 다시 바꾸기 | 첫 화면과 모든 데모가 같은 표면을 따름. 단색과 톤에서는 배경 블러 없이 카드가 바탕과 구분되고, 글자와 시스템 바 아이콘이 바탕 밝기에 맞음. 시트나 다이얼로그를 연 채 바꿔도 닫히지 않음 | `SurfaceStyleTest`, consumer-check `SurfaceStylesTest` |
| G1 | 글래스에서 프리셋을 Liquid, Acrylic, One UI, Vision으로, 밝게와 어둡게로 바꾸기 | 상단 바, 탭 바, 카드 뒤로 배경이 블러되어 비치고, 프리셋마다 투명도, 블러, 글로우 테두리가 다름 | `KineticaUiTest` |
| G2 | **팝업** | 누른 버튼에서 패널이 커져 나오고 바를 포함한 배경이 흐려지며 어두워짐. 바깥을 누르거나 뒤로 가기로 닫힘 | `KineticaUiTest` |
| G3 | **시트** → 아래로 끌기 | 뒤쪽 콘텐츠가 물러나며 모서리가 둥글어짐. 30% 넘게 끌거나 빠르게 튕기면 닫힘 | — (수동) |
| G4 | **알림**, 탭 바 누르기 | 위에서 토스트가 내려옴. 선택한 탭의 인디케이터가 늘어났다 줄어들며 이동함 | — (수동) |
| G5 | 글로우 테두리, 화면 가장자리 효과 켜기 | 색이 가장자리를 따라 돎 | — (수동) |
| G6 | 젤리 버튼 누르기, 자석 버튼 끌기 | 젤리 버튼은 납작해졌다가 출렁이며 돌아오고, 자석 버튼은 손가락을 따라오다가 튕기며 제자리로 돌아옴 | — (수동) |
| G7 | 숫자 굴리기의 + 주문, − 환불 | 바뀐 자릿수만 위아래로 굴러감 | — (수동) |
| G8 | 축하하기 | 색종이가 위로 터졌다 떨어짐 | — (수동) |
| G9 | 사진 카드 길게 누르기, 컨트롤 카드의 세그먼트와 스위치 | 사진이 떠오르고 배경이 흐려지며 메뉴가 뜸. 세그먼트 인디케이터가 늘어났다가 이동함 | `KineticaUiTest` |
| G10 | 슬라이더를 끝 너머로 끌기, 눈금 슬라이더 | 트랙이 고무줄처럼 늘어났다가 튕겨 돌아옴. 눈금 슬라이더는 눈금 위치에만 멈춤 | `KNavigationTest` |
| G11 | UI 키트 맨 위에서 아래로 당기기 | 글래스 물방울이 차오르고 기준 거리에서 햅틱이 옴. 놓으면 잠시 돌다가 "새로 고쳤어요" 토스트가 뜸 | `KNavigationTest` |
| G12 | **화면 이동** → 카드 누르기 → 아래로 끌기 | 카드가 제자리에서 커져 상세 화면이 되고 배경이 흐려짐. 끌면 작아지고, 놓으면 원래 카드 위치로 돌아감 | `KNavigationTest` |
| G13 | **화면 이동** → 목록 항목 → 왼쪽 가장자리에서 끌기 | 새 화면이 옆에서 들어오고 아래 화면은 물러나며 어두워짐. 끌면 손가락을 따라 되돌아가고 아래 화면의 스크롤 위치가 그대로 남음 | `KNavigationTest` |
| G14 | **컴포넌트** → 기본 탭을 위에서부터 차례로 눌러 보기 | 큰 제목이 스크롤하면 위 바로 접힘. 버튼 로딩, 스테퍼 길게 누르기, 휠 피커 스냅과 진동, 이메일 오류 흔들림, 캐러셀, 카드 던지기와 되돌리기, 아일랜드 알림(타이머 캡슐을 누르면 펼쳐짐), 되돌리기 스낵바, 오른쪽 아래 펼침 메뉴 | `KButtonsTest`, `KInputsTest`, `KLayoutTest`, `KNotifyTest`, `EffectsTest` |
| G15 | **앱 화면 예** → 음악 | 곡 목록이 스켈레톤에서 내용으로 바뀜. 목록을 내리면 아래 탭 바가 시작 쪽 작은 캡슐로 줄고 미니 플레이어가 그 옆으로 내려와 한 줄이 됨. 위로 올리거나 캡슐을 누르면 다시 펼쳐짐. 미니 플레이어를 누르면 플레이어 시트가 열리고 재생 버튼 모양이 바뀌며 좋아요 하트가 터짐 | `KAdaptiveTest`, `KMediaTest` |
| G16 | **앱 화면 예** → 지도 | 시트 손잡이를 끌면 여러 높이에 멈춤, 상단 탭을 넘기면 인디케이터가 따라감 | `KNavExtrasTest` |
| G17 | **앱 화면 예** → 메일 | 처음 열면 기능 안내. 메일을 밀면 보관이나 삭제, 끝까지 밀면 줄어들며 삭제되고 되돌리기 가능, 길게 눌러 순서 바꾸기, 메뉴로 서랍. 메일을 누르면 본문이 옆에서 밀려 들어오고, 왼쪽 가장자리를 밀거나 뒤로 가기로 목록에 돌아옴 | `KListsTest`, `KNavExtrasTest` |
| G18 | **앱 화면 예** → 건강 | 활동 링, 선, 막대, 도넛 차트 애니메이션, 달력에서 두 날을 누르면 기간 띠, 플립 카운트다운, 밀어서 시작 | `KChartsTest`, `KCalendarTest`, `KListsTest` |
| G19 | **앱 화면 예** → 메일을 펼친 폴더블, 태블릿, 가로 화면에서 열기. 열린 채로 접고 펴기 | 폭이 600dp 이상이면 목록과 본문이 두 칸으로 나란히 보이고, 아무것도 고르지 않았으면 오른쪽에 빈 화면 안내가 보임. 반쯤 접으면 두 칸 경계가 힌지에 맞춰짐. 접었다 펴도 고른 메일과 목록 스크롤 위치가 그대로 | `KAdaptiveTest` |
| G20 | **컴포넌트** → 입력 탭: 인증번호에 123456, 다른 번호 넣기 | 숫자가 칸마다 튀어 들어오고, 다 채우면 링이 돌다가 체크가 그려지며 파티클이 튐. 틀린 번호면 칸이 빨개지며 흔들리고 × 표시가 그려짐 | `KInputs2Test`, `KMedia2Test` |
| G21 | **컴포넌트** → 입력 탭: 태그, 색 선택, 서명, 비밀번호 | 쉼표나 완료 키로 칩이 생기고 같은 태그는 흔들림. 색을 고르면 미리보기 카드 색이 바로 바뀜. 서명 후 저장을 누르면 흰 바탕 이미지가 아래에 보임. 비밀번호를 입력하면 강도 막대와 조건 체크가 바뀜 | `KInputs2Test` |
| G22 | **컴포넌트** → 미디어 탭: 썸네일 누르기, 두 손가락 확대, 두 번 탭, 아래로 끌기 | 썸네일 자리에서 사진이 커지며 열리고, 확대한 채 끌면 가장자리에서 고무줄처럼 늘어남. 아래로 끌면 배경이 옅어지며 닫히고 사진이 썸네일 자리로 줄어듦 | `KMedia2Test` |
| G23 | **컴포넌트** → 미디어 탭: 전후 비교, 온보딩 다시 보기, 빈 화면 칩 | 손잡이를 끄는 동안 세로 스크롤이 막히지 않음. 온보딩은 넘길 때 그림이 늦게 따라오고 배경색이 섞이며, 마지막 페이지에서 버튼이 '시작하기'로 늘어남. 빈 화면 그림이 칩마다 바뀌고 천천히 떠 있음 | `KMedia2Test` |
| G24 | **컴포넌트** → 효과 탭: 물결 카드 연타, 파티클 칩과 불꽃놀이 버튼, 뒤집는 카드 끌기, 액체 버튼과 방울, 홀로그램 카드 센서 켜기 | Android 13 이상에서 그림이 물결처럼 굴절됨(이하에서는 빛 고리). 프리셋이 바뀌고 버튼을 누르면 폭죽이 터짐. 카드는 손을 따라 돌고 놓으면 가까운 면에 멈춤. 방울은 가까워지면 녹아 붙음. 센서를 켜면 기기를 기울여도 광택이 움직임 | `Effects2Test` |

## 2. 위젯 보드 (첫 화면 → 대시보드 보드, docs 31)

| # | 해 볼 것 | 기대 결과 | 자동 테스트 |
| --- | --- | --- | --- |
| B1 | 앱 실행 | 매출, 주문, 주간 매출, 시계 위젯이 빈 슬롯에 채워지고 숫자가 2초마다 바뀜 | `KineticaBoardStateTest` |
| B2 | **편집** → 위젯 끌기 | 손가락을 따라오고 다른 위젯이나 가장자리에 스냅됨. 위젯 안 버튼은 눌리지 않음 | `KineticaBoardTest`, `BoardGeometryTest` |
| B3 | 위젯을 화면 오른쪽 끝이나 모서리로 끌어 놓기 | 화면의 절반이나 4분의 1 영역을 미리 보여 주고 그 위치에 들어감. 겹친 위젯은 아래로 밀림 | `KineticaBoardTest`, `BoardGeometryTest` |
| B3a | 위젯을 위쪽 가장자리로 끌기 → 스냅 레이아웃 선택판의 칸에 손가락을 올렸다가 놓기 | 스냅 레이아웃 7가지가 뜨고, 손가락을 올린 칸이 강조되며 들어갈 위치를 미리 보여 줌. 놓으면 그 위치에 들어감 | `KineticaBoardTest`(스냅 레이아웃) |
| B4 | 오른쪽 아래 손잡이, 왼쪽 위 −, **+ 위젯 추가** | 각각 크기 변경, 위젯 제거, 메모나 공지 추가 | `KineticaBoardTest` |
| B5 | **되돌리기**, **다시** | 끌기 한 번이 한 단계 | `KineticaBoardStateTest` |
| B6 | 메모에 글을 쓰고 다른 위젯 옮기기 | 쓴 글이 그대로 남음 | `SceneLayoutTest` |
| B7 | **격자 배치** | 격자 칸에 맞춰 놓이고, 겹치면 아래로 밀림 | `KineticaBoardStateTest` |
| B8 | **완료** → 앱 종료 → 다시 실행, 폴더블 접고 펴기 | 같은 배치로 열림. 넓은 화면에서는 가로 비율에 맞춰 펼쳐짐 | `KineticaBoardStateTest` |
| B9 | 첫 화면 맨 아래 **XML 레이아웃으로 만든 화면 보기** | XML View 위젯도 같은 방식으로 편집됨 | `KineticaBoardViewTest` |
| B10 | 편집 모드가 아닐 때 위젯을 길게 누르기 | 편집 모드가 켜짐. 짧게 누르거나 스크롤하면 원래대로 동작 | `KineticaBoardTest` |
| B11 | 편집 중 위젯을 화면 아래 끝으로 끌고 머물기 | 보드가 아래로 스크롤되고 위젯이 따라감 | `KineticaBoardTest` |
| B12 | TalkBack을 켜고 편집 중에 위젯의 동작 메뉴 열기 | 이동, 크기 키우기, 크기 줄이기, 보드에서 삭제 동작이 있음 | `KineticaBoardTest` |
| B13 | **+ 위젯 추가** → 메모를 두 번 | 메모 1과 메모 2가 따로 생기고 각각 쓴 글이 유지됨 | `KineticaBoardStateTest` |
| B14 | 키보드 연결 → 편집 중 Tab으로 위젯 고르고 방향키, Shift+방향키, Delete | 각각 위젯 이동, 크기 변경, 제거 | `KineticaBoardTest` |
| B15 | 첫 화면 → **모션 효과** → **프리셋 효과** 카드의 타일, XML 화면의 편집 버튼 | 리플, 눌림, 터지기, 떠오르기, 두근거림, 반짝임, 글로우, 흔들기가 보이고 누른 횟수가 올라감 | `NodeEffectsTest`, `ViewEffectsTest` |
| B16 | 편집 중 위젯을 다른 위젯 가운데로 끌어 놓기 → 완료 → 스택을 옆으로 넘기기 → 다시 편집 모드에서 숫자 배지 누르기 | 한 슬롯 안에서 위젯을 넘겨 볼 수 있고 페이지 점이 표시됨. 배지를 누르면 다시 따로 놓임 | `BoardStacksTest`, `KineticaBoardTest` |

## 3. 화면 만들기 (첫 화면 → 화면 만들기, docs 32)

600dp 이상인 넓은 화면에서는 오른쪽에 레이어 패널과 속성 패널이 붙습니다. 좁은 화면에서는 도구 줄의 "레이어", "속성" 버튼으로 바텀 시트를 엽니다.

| # | 해 볼 것 | 기대 결과 | 자동 테스트 |
| --- | --- | --- | --- |
| 1 | 도구 줄 **예제** | 글자, 카드, 원, 곡선, 칩 그룹이 있는 장면이 열림 | — (수동) |
| 2 | **사각형**, **타원**, **글자** 추가 | 보이는 영역 가운데에 추가되고 선택됨 | `KineticaEditorTest` |
| 3 | 도형 끌기 | 손가락을 따라 움직이고, 다른 도형이나 artboard의 가장자리나 가운데 근처에서 보라색 안내선과 함께 스냅됨 | `CanvasGestureControllerTest`, `MoveSnapperTest` |
| 4 | 선택 후 모서리나 변 손잡이 끌기 | 반대쪽 손잡이는 제자리에 있고 크기만 바뀜. 회전한 도형도 같음 | `TransformOpsTest`(2,400가지 무작위) |
| 5 | 위쪽 동그란 손잡이 끌기 | 가운데를 축으로 회전 | `CanvasGestureControllerTest` |
| 6 | 빈 곳에서 끌기 | 드래그한 사각 영역에 걸친 도형이 함께 선택됨 | 같음 |
| 7 | 두 손가락 벌리기와 이동, 마우스 휠 | 두 손가락 사이 지점을 고정한 채 확대하고 이동함 | `ViewportTest`, `CanvasGestureControllerTest` |
| 8 | 둘 이상 선택 → 선택 툴바 **그룹**, 다시 **그룹 해제** | 화면 위치를 유지한 채 그룹이 되고 풀림 | `GroupCommandTest` |
| 9 | 선택 툴바 **정렬** 메뉴(맞춤, 간격 균등하게), **앞으로 가져오기**, **뒤로 보내기** | 선택 범위 기준으로 정렬(하나만 골랐으면 artboard 기준), 순서 이동 | `ArrangeOpsTest`, `EditorActionsTest` |
| 10 | 속성 패널에서 X, Y, 너비, 높이, 회전, 불투명도, 채우기 입력 | 완료 키를 누르거나 포커스를 옮기면 적용. `abc` 같은 값은 거부하고 이전 값 유지 | `PropertyEditsTest`, `EditorPanelsTest` |
| 11 | 글자를 고르고 속성 패널 **내용**, **글자 크기** 수정 | 캔버스 글자가 바뀜 | `PropertyEditsTest` |
| 12 | 레이어 패널 **보임**, **잠금** | 숨기면 그려지지 않고, 잠그면 캔버스에서 선택되지 않음 | `EditorPanelsTest`, `HitTesterTest` |
| 13 | **실행 취소**, **다시 실행** (Ctrl+Z, Ctrl+Shift+Z) | 끌기 한 번이 한 단계. 계속 되돌리면 처음 장면으로 돌아감 | `KineticaSessionTest`(무작위 1,000회) |
| 14 | 외부 키보드나 에뮬레이터 키보드로 화살표, Shift+화살표, Delete, Esc | 1 또는 10 단위 이동, 삭제, 선택 해제 | — (수동) |
| 15 | **사진** → 사진 고르기 | 원본 비율 그대로 들어옴. 큰 사진은 메모리 상한(4 MP)에 맞춰 줄여 읽음 | `ContentImageLoaderTest` |
| 16 | **저장** → 앱 완전 종료 → 다시 실행 | 같은 장면이 열림(실행 취소 기록은 새로 시작) | `FileSceneRepositoryTest` |
| 17 | 도구 줄 **PNG** → 위치 고르기 | 너비 1080 px PNG가 화면과 같은 모습으로 저장됨 | `PngExporterTest` |

### 호스트 UI 조립 (docs 30)

| # | 해 볼 것 | 기대 결과 | 자동 테스트 |
| --- | --- | --- | --- |
| H1 | 도구 줄 **대시보드** | 인사말, 매출과 주문 카드, 매출 그래프와 시계, 날씨 위젯, 새로고침 버튼이 있는 화면이 열림 | `ShowcaseLayoutTest` |
| H2 | 2초 기다리기 | 호스트 데이터가 바인딩되어 매출과 주문 숫자가 바뀌고 그래프 막대가 움직임 | `HostComposerTest` |
| H3 | 위젯을 끌어 옮기고 크기와 회전 바꾸기 | 위젯이 계속 동작하는 상태로 따라옴. 편집 중에는 위젯 안 버튼이 눌리지 않음 | `HostComposerTest` |
| H4 | **호스트 뷰** 메뉴 → 카운터 | 카운터 위젯이 들어옴 | `HostComposerTest` |
| H5 | 텍스트를 두 번 누르기 | 텍스트 편집 창이 뜨고, 고친 뒤 실행 취소 한 번에 되돌아감 | `HostComposerTest` |
| H6 | 속성 패널 **데이터**에서 내용 키, 보임 키, 탭 동작 입력 | 키를 넣으면 그 데이터 값이 보이고, 동작 이름이 저장됨 | `PropertyEditsTest` |
| H7 | **미리보기** → 카운터 +1, 새로고침 버튼 | 호스트 상태인 카운터 숫자가 오르고, 새로고침을 누르면 "호스트가 받은 동작: refresh" 알림과 함께 값이 바뀜 | `PlayerHostTest` |
| H8 | 대시보드에서 "widgets" 레이어 고르기 → 속성 **자동 레이아웃**을 가로↔세로로 바꾸기 | 위젯이 행 또는 열로 다시 쌓임. 실행 취소 한 번에 되돌아감 | `AutoLayoutEditorTest`, `LayoutsTest` |
| H9 | 도형 두 개 고르기 → 선택 툴바 **자동 레이아웃** | 위치 순서대로 쌓인 Frame으로 감싸짐. 간격, 패딩, 정렬은 속성에서 바꿀 수 있음 | `AutoLayoutEditorTest`, `LayoutsTest` |
| H10 | 데이터에 따라 "영업 중"이 숨겨질 때(2초마다 무작위) | "배달 가능"이 빈 곳으로 당겨지고 카드 높이가 줄어듦 | `BindingsTest` |
| H11 | **미리보기**를 폴더블을 펼치거나 접은 상태, 가로 화면에서 보기 | 화면 모양에 맞게 배치됨. 카드와 위젯은 반씩 채우고, 그래프와 버튼은 좌우로 늘어나며, 버튼은 아래에 붙음 | `LayoutsTest`, `SceneLayoutTest` |

### 디자인 (docs 32)

| # | 해 볼 것 | 기대 결과 | 자동 테스트 |
| --- | --- | --- | --- |
| D1 | **도형 더보기** → 별, 다각형, 화살표 | 별, 육각형, 끝에 화살표가 달린 선이 들어옴 | `StyleInspectorTest` |
| D2 | 속성 **채우기**에서 선형과 원형, 시작 색과 끝 색, 각도 바꾸기 | 그라디언트가 바로 보임 | `StyleEditsTest`, `SceneLayoutTest` |
| D3 | **효과**에서 + 바깥 그림자, + 안쪽 그림자, 확산과 블러 조절 | 그림자가 여러 개 쌓이고 값대로 바뀜 | `StyleEditsTest`, `SceneLayoutTest` |
| D4 | 사각형 **모서리별**, 선 **점선** | 모서리마다 둥글기가 다르게, 선은 점선으로 바뀜 | `StyleEditsTest` |
| D5 | 텍스트 **텍스트 편집** → 일부를 골라 굵게 하거나 색 바꾸기 | 고른 부분만 바뀌고, 이어 쓰면 서식 구간이 늘어남. 실행 취소 한 번에 되돌아감 | `RichTextTest`, `TextSpansTest` |
| D6 | 속성 **글꼴**에서 명조, 기울임, 밑줄 | 글자 전체 모양이 바뀜 | `RichTextTest` |
| D7 | 도구 줄 **목업** | 휴대폰 프레임 안에 장면이 들어간 PNG | `PngExporterTest` |
| D8 | 빈 곳 눌러 선택 해제 → **기본 키트 추가**, 토큰 `color.brand` 색 바꾸기 | 키트 9종이 artboard 오른쪽에 생기고, 토큰 색을 바꾸면 버튼과 토글 색이 함께 바뀜 | `ComponentEditorTest`, `UiKitTest` |
| D9 | 카드 원본 **추가** → 인스턴스 글자 고치기 → 원본 색 바꾸기 | 인스턴스 글자는 유지되고 색은 원본을 따라감. **오버라이드 재설정**을 누르면 원래 글자로 돌아감 | `ComponentsTest` |
| D10 | Frame 고르고 **컴포넌트 만들기** | 컴포넌트 원본이 되고, **추가**로 인스턴스를 넣을 수 있음 | `ComponentEditorTest` |
| D11 | 흐림을 준 도형을 PNG로 내보내기 | 내보낸 그림에도 흐림이 보임 | `SceneCanvasTest` |
| D12 | 자동 레이아웃 Frame **줄 바꿈** 켜기 | 폭을 넘는 자식이 다음 줄로 넘어감 | `LayoutsTest`, `AutoLayoutEditorTest` |
| D13 | 노드 **크기 제한** 최소 너비 150 | 너비가 150 아래로 줄지 않음 | `LayoutsTest`, `AutoLayoutEditorTest` |
| D14 | 글자 **너비 자동** 후 글자 늘이기 | 상자가 글자에 맞춰 넓어짐 | `RichTextTest`, `LayoutsTest` |
| D15 | 레이어 패널로 자동 배치 안 노드를 고르고 캔버스에서 옆으로 끌기 | 형제 순서가 바뀌고, 실행 취소 한 번에 되돌아감 | `CanvasGestureControllerTest` |

### 모션

| # | 해 볼 것 | 기대 결과 | 자동 테스트 |
| --- | --- | --- | --- |
| 18 | 예제 장면에서 **모션** 켜기 → **재생** | 글자가 아래에서 올라오며 등장하고, 카드가 튕기며 커지고, 원이 돌며 색이 바뀌고, 칩이 차례로 올라옴 | `TimelineEvaluatorTest`, `EasingTest` |
| 19 | 눈금자를 누르거나 끌기 | 그 시각의 장면이 보임(캔버스는 움직이지 않음) | `TimelinePanelTest` |
| 20a | 도형을 고르고 타임라인에서 **너비**, **모서리** 키 추가 → 다른 시각에서 값 바꾸기 | 재생하면 크기와 둥글기가 바뀜 | `StyleAnimationTest` |
| 20 | 도형을 고르고 **X +** → 눈금자 1초 → 캔버스에서 도형 끌기 | 1초에 X 키가 자동으로 생기고, 재생하면 두 키 사이를 움직임 | `AutoKeyTest`, `TimelinePanelTest` |
| 21 | 키 다이아몬드 끌기, 누른 뒤 easing 바꾸기와 **키 삭제** | 키 시간이 옮겨지고(같은 시각의 키와 겹치면 거부), 곡선이 바뀌고, 키가 삭제됨 | `TimelineCommandTest` |
| 22 | 여러 도형 선택 → **프리셋** → 차례로 등장 | 재생 위치부터 80 ms 간격으로 차례로 등장함. 실행 취소 한 번에 사라짐 | `PresetRegistryTest`, `AutoKeyTest` |

## 4. 장면 전환과 서버 화면 (재생기만 쓰는 화면)

| # | 해 볼 것 | 기대 결과 | 자동 테스트 |
| --- | --- | --- | --- |
| 23 | 첫 화면 → **장면 전환** → 카드 누르기 | 카드가 상세 화면으로 자연스럽게 바뀜. 같은 morphKey끼리 보간되고 본문은 새로 등장함 | `SceneMorphTest` |
| 24 | 상세에서 조금 끌고 놓기 | 다시 열린 상태로 돌아감 | `TransitionDriverTest`(35%) |
| 25 | 크게 아래로 끌기, 빠르게 튕기기, 뒤로 가기 | 닫히고 목록으로 돌아감. 닫힘 처리는 한 번만 일어남 | `TransitionDriverTest`(80%, 속도), `SceneTransitionTest` |
| 26 | 첫 화면 맨 아래 **XML 레이아웃으로 만든 화면 보기** | XML 레이아웃에 넣은 `KineticaPlayerView`가 서버 화면을 그림 | `KineticaPlayerViewTest` |
| 27 | 화면 회전, 다른 앱 다녀오기 | 보던 화면이 유지됨 | — (수동) |
| 28 | 첫 화면 → **서버 화면** → **새 버전 받기**, **JSON 보기**, 주문 버튼 | 앱 업데이트 없이 글자와 색이 바뀜. 매출 숫자는 "1,284,000원" 형식으로 실시간으로 올라감. 버튼을 누르면 앱이 받은 동작이 알림으로 보임 | `RemoteKineticaPlayerTest`, `SceneJsonDocTest` |
| 29 | (자동) 깨진 JSON, 오프라인 | 화면은 그대로 두고 이유를 `lastError`에 남김. 앱을 다시 켜면 캐시된 화면이 먼저 보임 | `RemoteSceneLoaderTest` |
| 30 | (코드) `SceneVerifier.signature(publicKey)` | 서명이 없거나 틀린 본문은 `Unverified`로 거부됨 | `RemoteSceneLoaderTest` |

## 5. SDK로서 쓸 만한지

| 관점 | 확인 방법 | 지금 상태 |
| --- | --- | --- |
| 연동 난이도 | [README 사용법](../README.md#사용법)의 예를 새 앱에 붙여 보기 | 의존성 1줄과 코드 20줄 안팎. 같은 코드를 `ReadmeTest`가, docs/35의 예를 `UiKitDocExamplesTest`가 컴파일해 그려 봅니다. `consumer-check/`는 배포 artifact만으로 UI 키트, 보드, 재생기, 편집기를 쓰는 호스트 앱을 빌드하고, 기기에서 계측 테스트 138개를 돌립니다 |
| 필요한 것만 쓰기 | `./gradlew :kinetica-player-compose:verifyReleaseClasspath` | `kinetica-ui`는 다른 Kinetica 모듈 없이 들어갑니다. 재생만 쓰면 core, motion, render, serialization, player 5개 모듈만 들어갑니다 |
| 앱 크기 | `size-check/measure.sh` | 빈 Compose 앱에 `kinetica-ui`와 대표 컴포넌트 10개를 넣으면 R8 release APK가 약 740 KB(내려받기 약 530 KB) 늘어납니다. 모듈별 크기는 [아래 표](#앱-크기) |
| R8, 난독화 | `./gradlew -p consumer-check :app:assembleRelease` | 리플렉션을 쓰지 않아 추가 keep 규칙 없이 빌드됩니다 |
| 알림 권한 없이 lint 통과 | 아래 명령 | `consumer-check` 앱은 매니페스트에 `POST_NOTIFICATIONS`가 없고 `kinetica-ui`만 씁니다. lint `NotificationPermission`을 fatal로 두었으므로 `kinetica-ui`에 알림 호출이 다시 들어가면 `lintDebug`와 release 빌드의 `lintVitalRelease`가 실패하고, release 빌드는 병합한 매니페스트에 권한이 끼어들지 않았는지도 봅니다. 알림 모듈만 더한 `:notifications` 앱은 반대로 병합 결과에 `POST_NOTIFICATIONS`와 `POST_PROMOTED_NOTIFICATIONS`가 있는지 봅니다. 저장소 안에서는 `:kinetica-ui:verifyNoNotificationPosting`이 같은 것을 먼저 막습니다 |
| Material 3 없는 앱 | 아래 명령 | `:nomaterial` 앱은 Material 3 없이 `kinetica-ui`를 R8 release로 빌드하고, 런타임 클래스패스에 Material 3가 없는지 봅니다. `kinetica-presets`를 일부러 옛 판(1.0.0-alpha06)으로 적어 두어 `kinetica-bom`이 모든 Kinetica 모듈을 한 버전으로 맞추는지도 확인합니다 |
| 설계 문서 | [architecture.md](architecture.md), [integration.md](integration.md), [adr/](adr) | 모듈 경계, 좌표계, 데이터 흐름, 설계 결정 이유 |
| 공개 API 관리 | `<모듈>/api/*.api` | 배포 라이브러리 16개(JVM 7개, Android 9개) 모두 `check`가 dump와 비교합니다. 코드가 없는 `kinetica-bom`은 dump가 없습니다([ADR-0005](adr/0005-abi-dumps.md)) |
| 안정성 | `./gradlew check` | 단위 테스트, Robolectric 화면 테스트, 적대적 입력 fuzz 테스트를 합쳐 2,100여 개 |
| 안전 | [SECURITY.md](../SECURITY.md) | SDK는 네트워크를 직접 쓰지 않고, 서버 화면도 호스트가 받아 옵니다. 외부 문서는 크기 상한과 검증을 거치고, 웹 URL과 파일 URI 이미지는 열지 않습니다 |
| 성능 | [performance.md](performance.md), [docs 35 성능](35-ui-kit.md#성능), [아래 Baseline Profile](#시작-시간과-baseline-profile) | 실기기 쇼케이스 스크롤 끊김 0.5% 미만, 보드 스크롤 p50 5 ms, JVM에서 노드 2,000개 장면의 명령 처리 p95 약 0.4 ms. Android 모듈 aar에 Baseline Profile이 들어 있습니다 |
| Java | [integration.md#java](integration.md#java) | `kinetica-java`의 정적 진입점과 Java 테스트가 있습니다 |

호스트 앱 빌드와 lint는 배포 artifact로 확인합니다. 기존 판을 덮지 않도록 따로 버전을 줍니다. consumer-check는 저장소 밖 빌드라 `ANDROID_HOME`이 필요합니다.

```bash
export ANDROID_HOME=~/Library/Android/sdk
V=1.0.0-alpha08-hygiene
./gradlew publishToMavenLocal -PKINETICA_VERSION=$V --max-workers=2
./gradlew -p consumer-check :app:assembleRelease :app:lintDebug :app:assembleDebugAndroidTest \
  :notifications:assembleRelease :nomaterial:assembleRelease -PKINETICA_VERSION=$V
./gradlew -p consumer-check :floor:assembleRelease -Pkinetica.floor=true -PKINETICA_VERSION=$V
```

- `:app:assembleDebugAndroidTest`는 계측 테스트를 컴파일만 합니다. 기기에서 돌리려면 에뮬레이터를 띄우고 `ANDROID_SERIAL=<기기> ./gradlew -p consumer-check :app:connectedDebugAndroidTest -PKINETICA_VERSION=$V`를 씁니다. 클래스 하나만 돌릴 때는 `-Pandroid.testInstrumentationRunnerArguments.class=com.example.consumer.NewKit3FormTest`처럼 클래스마다 따로 줍니다(쉼표로 여러 개를 주면 첫 클래스만 돕니다).
- 1.0.0-alpha08 API를 쓰는 호스트 시나리오는 `NewKit3Host.kt`와 `NewKit3HostTest.kt`입니다. Material 3 가입 화면(`rememberKFormState`와 `kFormField`의 첫 오류 포커스, `KPhoneInput`, `LazyColumn`과 `kLoadMoreFooter`, `KineticaColors.from`과 `SurfaceStyles.material`), 대화 목록과 Compose `Dialog`, `Popup` 창 안의 `KEmojiPicker`, 자르기와 스캐너 덮개, 꼭짓점 편집, 탐색 막대를 쓰고 테스트는 `kinetica-ui-testing`의 `onKDetentSheet`, `dismissKDialog`, `kTalkBackStops`, `kSpokenText`를 씁니다.
- mavenLocal에 남은 시험 판(`~/.m2/repository/com/naurylab/*/1.0.0-alpha08-*`)은 확인이 끝나면 지워도 됩니다.

### 앱 크기

빈 Compose 앱(`activity-compose`와 foundation의 글자 하나)을 기준으로, Kinetica를 넣고 쓴 앱의 R8 release APK가 얼마나 커지는지 쟀습니다. 모든 앱은 Compose BOM `2026.09.00`, AGP 9.4.1, minSdk 26이고 R8과 리소스 축소를 켰습니다. 크기는 KB(1,000바이트)이고, 내려받기 크기는 `apkanalyzer apk download-size`, dex와 리소스는 APK 안 `classes*.dex`와 `resources.arsc`, `res/`의 압축 크기입니다(2026-11-20, 1.0.0-alpha08 개발 판).

| 앱 | APK | 기준 대비 | 내려받기 | 기준 대비 | dex 기준 대비 | 리소스 기준 대비 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 빈 Compose 앱(기준) | 696 | | 592 | | | |
| `kinetica-ui`, 테마와 버튼만 | 1,013 | +316 | 720 | +128 | +122 | +185 |
| `kinetica-ui`, 대표 컴포넌트 10개 | 1,433 | +736 | 1,124 | +532 | +523 | +196 |
| 10개 + `kinetica-board-compose` | 1,629 | +933 | 1,299 | +706 | +697 | +223 |
| 10개 + `kinetica-player-compose` | 1,483 | +786 | 1,181 | +589 | +580 | +196 |
| 10개 + `kinetica-editor-compose` | 1,949 | +1,253 | 1,508 | +915 | +896 | +348 |
| 10개 + `kinetica-ui-notifications` | 1,433 | +737 | 1,127 | +535 | +526 | +196 |
| 10개 + 보드, 플레이어, 에디터 | 2,036 | +1,340 | 1,583 | +990 | +969 | +352 |
| 10개, `localeFilters` 영어와 한국어 | 1,207 | +511 | 1,106 | +513 | +523 | −30 |
| 10개 + 보드, 플레이어, 에디터, `localeFilters` 영어와 한국어 | 1,686 | +990 | 1,563 | +971 | +969 | +2 |

대표 컴포넌트 10개는 상단 바, 버튼, 입력란, 스위치, 슬라이더, 목록 행, 카드, 시트, 다이얼로그, 탭 바이고 `KineticaScaffold`와 `KineticaTheme` 안에 둡니다. 모듈을 더한 앱은 그 모듈의 대표 진입점(`KineticaBoard`, `KineticaPlayer`, `KineticaEditor`, `KLiveActivityNotificationEffect`)을 한 번 씁니다.

- R8이 쓰지 않는 코드를 지우므로 크기는 모듈 수보다 실제로 쓰는 컴포넌트 수를 따라 늘어납니다. 테마와 버튼만 쓰면 dex가 약 120 KB, 10개를 쓰면 약 520 KB 늘어납니다.
- 리소스 몫의 대부분은 13개 언어 문자열입니다. `androidResources.localeFilters`로 앱 언어만 남기면 APK가 약 230 KB 줄어듭니다. 문자열 표는 APK 안에서 압축하지 않고 두지만 내려받을 때는 압축되므로, 내려받기 크기는 약 20 KB만 줄어듭니다.
- 1.0.0-alpha08부터 `KEmojiPicker`의 11개 언어 이모지 이름(CLDR)이 `assets/kinetica_emoji`에 들어 APK가 압축해 약 48 KB 늘어납니다(위 표는 그 전에 잰 값). assets는 R8과 `localeFilters`가 지우지 않으므로, 이모지 선택판을 안 쓰거나 영어와 한국어 이름만 쓰는 앱은 `androidResources.ignoreAssetsPattern`으로 `kinetica_emoji`를 뺄 수 있습니다. 빼면 이름은 영어로 물러납니다. 오픈 소스 고지에 쓸 `LICENSE-unicode.txt`도 같은 폴더에 있으니 함께 빠집니다.
- 알림 모듈은 진입점 하나만 쓰면 3 KB 안팎입니다. 실제 알림 내용을 만들면 그만큼 더 늘어납니다.

다시 재려면 아래를 실행합니다. 측정용 버전(`1.0.0-alpha08-size`)으로 mavenLocal에 올리므로 루트의 `KINETICA_VERSION`을 덮어쓰지 않습니다.

```bash
export ANDROID_HOME=~/Library/Android/sdk
size-check/measure.sh                 # 올리고 재기
SKIP_PUBLISH=1 size-check/measure.sh  # 이미 올린 판으로 다시 재기
```

### 시작 시간과 Baseline Profile

Android 라이브러리 모듈의 aar에는 `baseline-prof.txt`가 들어 있습니다. 호스트 앱을 빌드하면 AGP가 이 규칙을 앱 프로파일에 합치고, 설치할 때 그 메서드를 미리 컴파일하므로 첫 실행과 첫 스크롤에서 JIT를 덜 거칩니다. Play로 설치하면 그대로 적용되고, adb나 APK로 설치하는 앱은 `androidx.profileinstaller`가 있어야 적용됩니다(Compose를 쓰면 이미 들어 있습니다). JVM 모듈(core, motion 등)은 jar라 프로파일을 실을 수 없어서, 그 코드는 호스트 앱이 직접 만든 프로파일에만 들어갑니다.

| 프로파일 | 규칙 수(줄) | 들어가는 곳 |
| --- | --- | --- |
| `kinetica-ui/src/main/baseline-prof.txt` | 8,475 | `kinetica-ui` aar |
| `kinetica-ui-notifications/src/main/baseline-prof.txt` | 20 | `kinetica-ui-notifications` aar |
| `kinetica-render-compose/src/main/baseline-prof.txt` | 5 | `kinetica-render-compose` aar |
| `sample-showcase/src/main/generated/baselineProfiles/` | 34,964(시작 프로파일 14,576) | 쇼케이스 앱(배포하지 않음) |

보드, 편집기, 재생기 화면은 아직 시나리오에 없어서 `kinetica-board-compose`, `kinetica-editor-compose`, `kinetica-player-compose`에는 프로파일이 없습니다.

프로파일은 `:baselineprofile` 모듈(배포하지 않음)이 sample-showcase를 움직여 만듭니다. 시나리오는 앱 시작, UI 키트 허브 스크롤, 컴포넌트 탭 열 개 스크롤, 다이얼로그와 동작 시트 열고 닫기, 표면과 디자인(글래스) 화면, 메신저 대화 목록, 화면 이동 전환입니다. 갱신 명령은 다음과 같습니다. API 33 이상 기기나 에뮬레이터 하나만 골라 둡니다.

```bash
export ANDROID_SERIAL=emulator-5554   # adb devices에 보이는 기기 하나
./gradlew updateBaselineProfiles      # 기기에서 생성 → sample-showcase/src/main/generated/baselineProfiles → 모듈별 src/main/baseline-prof.txt
./gradlew splitBaselineProfiles       # 기기 없이 모듈별 파일만 다시 나누기
```

시작 시간과 프레임 시간은 같은 모듈의 Macrobenchmark로 잽니다. 프로파일 없이(`CompilationMode.None`)와 Baseline Profile만 적용해서(`CompilationMode.Partial`)를 한 번에 잽니다.

```bash
./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest
# 결과: baselineprofile/build/outputs/connected_android_test_additional_output/benchmarkRelease/connected/<기기>/*.json
```

2026-11-20 측정값입니다. 폴드 에뮬레이터(kinetica_fold, Android 15, 펼친 화면 2076×2152, `-gpu host`)에서 호스트 부하 5~16일 때 쟀습니다. 에뮬레이터는 호스트 CPU를 쓰므로 실제 기기보다 JIT 비용이 작게 보이고 값이 크게 흔들립니다. 참고용으로만 보세요.

| 측정(반복 10회) | 지표 | 프로파일 없음 | Baseline Profile |
| --- | --- | --- | --- |
| 콜드 스타트 | 첫 화면 표시 시간 중앙값(최대) | 336 ms(541), 다른 회차 344 ms(814) | 325 ms(408), 다른 회차 355 ms(539) |
| 허브 스크롤(앱을 새로 띄워 위아래로 세 번씩) | 프레임 CPU 시간 P50 / P90 / P95 / P99 | 33.4 / 51.8 / 59.8 / 84.2 ms | 32.5 / 35.5 / 38.4 / 51.9 ms |
| 동작 시트 열고 닫기(앱을 새로 띄운 뒤 처음) | 프레임 CPU 시간 P50 / P90 / P95 / P99 | 28.1 / 54.3 / 75.5 / 134.7 ms | 32.6 / 36.5 / 55.8 / 135.0 ms |

시작 시간은 이 에뮬레이터에서 차이가 회차 사이 흔들림보다 작았습니다. 처음 그리는 화면을 스크롤하거나 시트를 처음 열 때는 느린 프레임(P90, P95)이 줄었습니다. P50은 두 경우 모두 30 ms 안팎으로 비슷했습니다.

저사양 실기기 측정은 사람이 기기를 준비해야 합니다. 화면을 켜 두고 잠금을 풀고, 배터리를 넉넉히 충전해 둡니다. 개발자 옵션에서 애니메이션 배율을 1배로 두고, 다른 앱을 닫은 뒤 위 명령을 `ANDROID_SERIAL=<기기>`로 돌립니다. 같은 기기에서 프로파일 유무를 번갈아 재는 이 테스트 구조를 그대로 쓰면 되고, 값은 기기 이름과 Android 버전을 함께 적어 이 표에 더합니다.

## 6. 알려진 제한

- 실기기는 Galaxy Z Fold7 한 대에서 확인했습니다(프레임 측정, 키보드 편집, TalkBack 초점 이동). Android 12 미만은 API 26 에뮬레이터에서 확인했고, API 27 실기기와 저사양 실기기는 확인하지 않았습니다.
- Fold7은 시스템 창 블러가 꺼져 있습니다. 그래서 `KineticaScaffold` 밖에서 연 다이얼로그와 시트는 블러 대신 불투명한 판으로 그립니다. 버전과 기기 설정에 따라 달라지는 모습은 [플랫폼 버전별 동작](platform-behavior.md)에 모았습니다.
- TalkBack 사용자 정의 동작 메뉴는 adb로 넣은 터치로는 열 수 없어 Robolectric 테스트로만 검증했습니다.
- 편집기: 그룹 안의 도형은 캔버스에서 따로 고를 수 없고 레이어 패널에서 고릅니다. 그룹은 자식을 잘라 내지 않으므로 잘라 내려면 Frame을 씁니다. 그 밖의 편집기 제한은 [docs 32](32-studio.md#알려진-제한)에 있습니다.
- 숨긴 노드 안의 호스트 뷰는 상태를 지키려고 컴포지션에 남겨 두고 측정도 계속합니다. 무거운 호스트 뷰를 오래 숨겨 둔다면 `SceneLayout(hiddenSlots = HiddenSlotPolicy.Dispose)`로 뺄 수 있습니다. 이때는 다시 보일 때 상태가 처음부터 시작됩니다.
- RTL: 보드는 배치, 끌기, 추가 버튼, 삭제 버튼, 크기 핸들까지 좌우를 뒤집고, UI 키트도 방향을 따릅니다. 장면(`SceneLayout`) 좌표는 디자인한 그대로 두고 뒤집지 않습니다.
- UI 키트의 문구와 TalkBack 문구는 기본 영어를 포함해 13개 언어로 들어 있지만, 편집기와 보드 안내 문구는 영어와 한국어뿐입니다. 다른 언어는 같은 이름의 문자열 리소스를 앱에 정의해 덮어씁니다.

## 7. 판단을 위한 질문

- 앱에 필요한 것이 **UI 컴포넌트와 효과**인가? 그렇다면 `kinetica-ui` 하나로 충분한지, 원하는 표면(글래스, 단색, 톤)과 브랜드 색이 맞는지 쇼케이스에서 확인해 보세요.
- 사용자가 화면을 직접 꾸미는 **위젯 보드**나 운영자가 화면을 바꾸는 **편집기, 서버 화면**이 필요한가? 재생만 필요하다면 Lottie, Rive, DivKit과도 비교해 보세요.
- 위 제한 가운데 출시를 막는 것이 있는가?
