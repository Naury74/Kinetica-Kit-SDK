# 플랫폼 버전별 동작

Kinetica는 Android 8.0(API 26)부터 돌아갑니다. 블러, 셰이더, 알림처럼 플랫폼 기능에 기대는 부분은 버전이 낮으면 같은 자리에 더 단순한 모양을 그리고, 기능이 사라져서 화면이 깨지거나 예외가 나지는 않습니다.
이 문서는 버전과 기기 설정에 따라 보이는 모습이 달라지는 곳을 한 표에 모았습니다. 표에 없는 컴포넌트는 모든 버전에서 같게 동작합니다.

열의 뜻은 이렇습니다.

- **API 26–30**: Android 8.0~11. `RenderEffect`가 없어 블러와 셰이더를 쓸 수 없습니다.
- **31–32**: Android 12, 12L. 블러(`RenderEffect`)와 시스템 창 블러를 쓸 수 있습니다.
- **33–35**: Android 13~15. AGSL 셰이더(`RuntimeShader`)를 쓸 수 있습니다. 34(Android 14)부터 달라지는 항목은 칸 안에 적었습니다.
- **36+**: Android 16 이상.
- **창 블러 꺼짐**: 기기가 시스템 창 블러를 지원하지 않거나, 개발자 옵션이나 절전 모드로 꺼진 경우입니다(`WindowManager.isCrossWindowBlurEnabled == false`). Galaxy Z Fold7처럼 기본으로 꺼진 기기도 있습니다. 같은 창 안에서 그리는 글래스에는 영향이 없습니다.
- **애니메이션 삭제**: 접근성의 '애니메이션 삭제' 설정(애니메이터 길이 배율 0)입니다. 앱이 `LocalKineticaReducedMotion`에 값을 주면 시스템 설정 대신 그 값을 따릅니다.

`—`는 왼쪽 열이나 기본 동작과 다르지 않다는 뜻입니다.

## 표면과 글래스

| 기능 | API 26–30 | 31–32 | 33–35 | 36+ | 창 블러 꺼짐 | 애니메이션 삭제 |
| --- | --- | --- | --- | --- | --- | --- |
| 글래스 표면(`SurfaceStyle.Glass`, `Modifier.glass`) | 블러 없이 `GlassStyle.fallback` 색으로 칠한다 | 배경 기록을 블러로 비춘다. `KineticaScaffold` 안이면 블러를 한 번만 하고 함께 쓴다 | 블러에 더해 `refraction`이 0보다 크면 가장자리를 굴절시킨다 | — | 영향 없음(같은 창 안에서 기록한다) | 영향 없음 |
| `LiteGlass`, `LiteGlassDark`, 단색(`Solid`), 톤(`Tonal`) | 배경을 기록하지 않아 모든 버전에서 같은 모양 | — | — | — | 영향 없음 | 영향 없음 |
| `KineticaScaffold` 밖에서 연 다이얼로그, 시트, 메뉴(별도 Dialog 창) | 뒤를 어둡게만 하고 판은 불투명한 `fallback` 색 | 시스템 창 블러(`blurBehindRadius`)로 뒤를 흐리고 판은 `tint`를 조금 진하게 칠한다 | — | — | 뒤를 어둡게만 하고 판은 불투명한 `fallback` 색 | 바로 열고 닫는다 |
| XML의 `KSheets`, `KDialogs`, `KSurfaceView` | 블러 없이 `fallback` 색 | 액티비티 화면 위 레이어에서 아래 View를 블러로 비춘다 | — | — | 영향 없음(같은 창) | 바로 열고 닫는다 |
| `Modifier.glassLens`, `KLensThumb`, 컨트롤의 `lens` | 확대 없이 반투명 방울만 부풀린다 | 확대 없이 반투명 방울 | 렌즈 영역을 셰이더로 확대하고 가장자리를 굴절시킨다 | — | 영향 없음 | — |
| `KGlassGroup`, `Modifier.glassId` | 판마다 따로 `Modifier.glass`로 그린다(녹아 붙지 않고, 겹친 곳이 진해진다) | 판마다 따로 그린다 | 셰이더 하나로 판이 녹아 붙고 갈라진다 | — | 영향 없음 | 영향 없음 |
| `Modifier.scrollEdgeBlur`, `KProgressiveBlur` | 흐림 없이 투명도로만 사라진다 | 끝 띠를 점진 블러 | — | — | 영향 없음 | 영향 없음 |

글래스가 비칠 배경 없이 놓이면 버전과 상관없이 `fallback` 색으로 칠합니다. 자세한 설정은 [UI 키트: 표면 스타일](35-ui-kit.md)을 봅니다.

## 효과와 화면 전환

| 기능 | API 26–30 | 31–32 | 33–35 | 36+ | 창 블러 꺼짐 | 애니메이션 삭제 |
| --- | --- | --- | --- | --- | --- | --- |
| 화면 전환 `BlurDissolve`(`KScreenTransition`, `KNavTransitions`) | 블러 없이 페이드만 | 블러로 흐려지며 바뀐다 | — | — | 영향 없음 | 전환 없이 바로 바뀐다 |
| `KBlurTextReveal` | 블러 없이 투명도와 이동만 | 단어마다 블러가 풀린다 | — | — | 영향 없음 | 단어 등장 애니메이션 없이 글을 바로 보여 준다 |
| `Modifier.rippleDistortion` | 굴절 대신 밝은 고리가 퍼진다 | 밝은 고리 | AGSL 셰이더로 내용을 굴절시킨다 | — | 영향 없음 | 영향 없음 |
| `KBlobGroup`, `Modifier.blob` | 방울을 따로 그린다 | 가까운 방울끼리 녹아 붙는다 | — | — | 영향 없음 | 영향 없음 |
| `MeshGradientBackground` | 색 덩어리를 겹쳐 그린다 | 색 덩어리를 겹쳐 그린다 | AGSL 셰이더로 섞는다(소프트웨어 캔버스에서는 겹쳐 그리기) | — | 영향 없음 | 움직이지 않고 정지한 모양 |
| 모션 효과 등장 `appear = Blur`(Compose `kineticaEffects`, 장면 노드) | 블러 없이 페이드만 | 흐린 상태에서 선명해진다 | — | — | 영향 없음 | 효과 없이 바로 보인다 |
| 모션 효과 등장 `appear = Blur`(XML `ViewEffects`) | 블러 없이 투명도 등장만 | 흐린 상태에서 선명해진다 | — | — | 영향 없음 | 효과 없이 바로 보인다 |
| 장면 노드의 `blur` 스타일(`SceneLayout`) | 노드 전체 블러를 쓸 수 없어 채우기와 선만 직접 흐리게 그린다(이미지와 자식은 선명) | 노드 전체를 블러 | — | — | 영향 없음 | 영향 없음 |
| 반복 효과, 기울기, 컨페티, 움직이는 배경 | — | — | — | — | 영향 없음 | 멈추거나 정지한 모양으로 그린다 |
| 장면 재생기(`KineticaPlayer`, `AnimatedScene`)의 장면 전환 | — | — | — | — | 영향 없음 | 전환 없이 바로 바뀐다 |

## 시스템 연동

| 기능 | API 26–30 | 31–32 | 33–35 | 36+ | 창 블러 꺼짐 | 애니메이션 삭제 |
| --- | --- | --- | --- | --- | --- | --- |
| 예측 뒤로 가기(`PushNavigation`, `KDrawer`, 시트, 전체 화면 모달) | 뒤로 가기를 누르면 닫히는 애니메이션만 | — | 34부터 손가락을 따라 움직이는 미리보기. targetSdk 36 미만 앱은 매니페스트에 `android:enableOnBackInvokedCallback="true"`가 있어야 한다 | targetSdk 36 이상이면 기본으로 켜진다 | 영향 없음 | `PushNavigation`은 전환 애니메이션 없이 바로 바뀐다 |
| 햅틱(`KHaptics`, `kHapticFeedback`) | 29까지는 성공과 오류가 `CONTEXT_CLICK`, `LONG_PRESS`. 30부터 `CONFIRM`, `REJECT` | — | 34부터 선택, 틱, 가장자리가 `SEGMENT_TICK`, `SEGMENT_FREQUENT_TICK`, `GESTURE_THRESHOLD_ACTIVATE`(그 전에는 `CLOCK_TICK`, `TEXT_HANDLE_MOVE`) | — | 영향 없음 | 영향 없음 |
| 토스트, 스낵바, 아일랜드, 툴팁, 스토리 자동 넘김 시간 | 28까지는 정한 시간 그대로. 29부터 '조치를 취할 시간' 접근성 설정만큼 늘어난다 | — | — | — | 영향 없음 | 시간은 그대로, 나타나고 사라지는 움직임만 없다 |
| 펼침 상태를 읽는 컴포넌트(`KExpandable`, 아코디언 등)의 TalkBack | 펼침 상태 문구를 상태 설명(`stateDescription`)으로 넣는다 | — | — | TalkBack이 펼치기, 접기 동작에서 상태를 직접 읽으므로 상태 설명을 넣지 않는다(두 번 읽지 않게) | 영향 없음 | 영향 없음 |
| `KLiveActivityNotifications`(`kinetica-ui-notifications`) | 일반 진행 막대가 붙은 진행 중 알림. 구간, 지점, 아이콘, `shortText`는 보이지 않는다 | — | 33부터 `POST_NOTIFICATIONS`를 실행 중에 받아야 알림이 올라간다 | `Notification.ProgressStyle` 알림. 36.1부터 `POST_PROMOTED_NOTIFICATIONS`가 있으면 Live Update로 승격을 요청한다. 36 미만에서 `canPostPromoted`는 늘 false | 영향 없음 | 영향 없음 |
| 사진 불러오기(`ContentImageLoader`, 장면 이미지) | 26–27은 `BitmapFactory`로 읽고 EXIF 방향(회전, 뒤집기)을 직접 반영한다. 28부터 `ImageDecoder` | — | — | — | 영향 없음 | 영향 없음 |

## 다른 문서

- 각 컴포넌트의 옵션: [UI 키트](35-ui-kit.md)
- 움직임 줄이기 설정을 앱이 직접 정하기: [UI 키트: 다른 SDK 안에서 쓸 때](35-ui-kit.md#다른-sdk-안에서-쓸-때)
- 접근성 기준과 확인 범위: [접근성](accessibility.md)
- 확인한 기기와 알려진 제한: [검증 가이드](evaluation.md#6-알려진-제한)
