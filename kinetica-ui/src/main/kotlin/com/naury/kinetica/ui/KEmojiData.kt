package com.naury.kinetica.ui

/*
 * [KEmojiPicker]에 내장한 이모지 표. 리소스 크기를 줄이려고 유니코드 15 전체가 아니라 자주 쓰는 대표 세트(약 600개)만 둔다.
 * 한 줄이 이모지 하나이며 `이모지|영어 이름|한국어 이름` 모양이다. 줄 앞의 `*`는 피부색을 바꿀 수 있다는 표시다.
 * 큰 목록을 코드로 늘어놓으면 클래스 초기화 메서드 크기 한도에 걸리므로 분류마다 글 하나로 두고 처음 쓸 때 나눈다.
 */
internal const val EMOJI_PEOPLE = """
😀|grinning face|활짝 웃는 얼굴
😃|grinning face with big eyes|크게 웃는 얼굴
😄|grinning face with smiling eyes|눈웃음 짓는 얼굴
😁|beaming face with smiling eyes|이를 드러내고 웃는 얼굴
😆|grinning squinting face|눈 감고 웃는 얼굴
😅|grinning face with sweat|식은땀 흘리며 웃는 얼굴
🤣|rolling on the floor laughing|데굴데굴 구르며 웃는 얼굴
😂|face with tears of joy|기뻐서 우는 얼굴
🙂|slightly smiling face|살짝 웃는 얼굴
🙃|upside-down face|거꾸로 된 얼굴
😉|winking face|윙크하는 얼굴
😊|smiling face with smiling eyes|미소 짓는 얼굴
😇|smiling face with halo|천사 얼굴
🥰|smiling face with hearts|하트에 둘러싸인 얼굴
😍|smiling face with heart-eyes|하트 눈 얼굴
🤩|star-struck|반한 얼굴
😘|face blowing a kiss|뽀뽀하는 얼굴
😋|face savoring food|맛있어하는 얼굴
😛|face with tongue|혀를 내민 얼굴
😜|winking face with tongue|윙크하며 혀를 내민 얼굴
🤪|zany face|정신없는 얼굴
🤗|smiling face with open hands|포옹하는 얼굴
🤭|face with hand over mouth|입을 가린 얼굴
🤫|shushing face|쉿 하는 얼굴
🤔|thinking face|생각하는 얼굴
🫡|saluting face|경례하는 얼굴
🤐|zipper-mouth face|입을 지퍼로 잠근 얼굴
😐|neutral face|무표정한 얼굴
😑|expressionless face|표정 없는 얼굴
😶|face without mouth|입이 없는 얼굴
😏|smirking face|비웃는 얼굴
😒|unamused face|시큰둥한 얼굴
🙄|face with rolling eyes|눈을 굴리는 얼굴
😬|grimacing face|이를 악문 얼굴
😌|relieved face|안도하는 얼굴
😔|pensive face|수심에 잠긴 얼굴
😪|sleepy face|졸린 얼굴
😴|sleeping face|자는 얼굴
😷|face with medical mask|마스크 쓴 얼굴
🤒|face with thermometer|체온계를 문 얼굴
🤢|nauseated face|메스꺼운 얼굴
🥵|hot face|더운 얼굴
🥶|cold face|추운 얼굴
🥴|woozy face|어지러운 얼굴
😵|face with crossed-out eyes|기절한 얼굴
🤯|exploding head|머리가 터지는 얼굴
🥳|partying face|파티하는 얼굴
😎|smiling face with sunglasses|선글라스 낀 얼굴
🤓|nerd face|범생이 얼굴
😕|confused face|당황한 얼굴
😟|worried face|걱정하는 얼굴
😮|face with open mouth|입을 벌린 얼굴
😲|astonished face|깜짝 놀란 얼굴
😳|flushed face|얼굴이 빨개진 얼굴
🥺|pleading face|애원하는 얼굴
🥹|face holding back tears|눈물을 참는 얼굴
😢|crying face|우는 얼굴
😭|loudly crying face|엉엉 우는 얼굴
😱|face screaming in fear|겁에 질려 비명 지르는 얼굴
😤|face with steam from nose|씩씩대는 얼굴
😠|angry face|화난 얼굴
😡|enraged face|몹시 화난 얼굴
🤬|face with symbols on mouth|욕하는 얼굴
😈|smiling face with horns|웃는 악마
💀|skull|해골
💩|pile of poo|똥
🤡|clown face|광대 얼굴
👻|ghost|유령
👽|alien|외계인
🤖|robot|로봇
😺|grinning cat|웃는 고양이
🙈|see-no-evil monkey|눈 가린 원숭이
*👋|waving hand|손 흔들기
*🤚|raised back of hand|손등 들기
*✋|raised hand|손바닥 들기
*🖖|vulcan salute|벌컨식 인사
*👌|OK hand|오케이 손
*🤌|pinched fingers|손가락 모으기
*✌️|victory hand|브이
*🤞|crossed fingers|손가락 꼬기
*🫰|hand with index finger and thumb crossed|손가락 하트
*🤟|love-you gesture|사랑해 손
*🤘|sign of the horns|록 손
*🤙|call me hand|전화해 손
*👈|backhand index pointing left|왼쪽 가리키기
*👉|backhand index pointing right|오른쪽 가리키기
*👆|backhand index pointing up|위 가리키기
*👇|backhand index pointing down|아래 가리키기
*☝️|index pointing up|검지 들기
*👍|thumbs up|좋아요
*👎|thumbs down|싫어요
*✊|raised fist|주먹 들기
*👊|oncoming fist|주먹
*👏|clapping hands|박수
*🙌|raising hands|만세
*🫶|heart hands|손 하트
*👐|open hands|두 손 펼치기
*🤲|palms up together|두 손 모으기
🤝|handshake|악수
*🙏|folded hands|기도
*✍️|writing hand|글 쓰는 손
*💪|flexed biceps|이두박근
👀|eyes|눈
🧠|brain|뇌
*👶|baby|아기
*🧒|child|어린이
*🧑|person|사람
*👩|woman|여자
*👨|man|남자
*🧓|older person|노인
*👮|police officer|경찰관
*🧑‍💻|technologist|개발자
*🧑‍🍳|cook|요리사
*🧑‍🎓|student|학생
*🧑‍🏫|teacher|선생님
*🧑‍⚕️|health worker|의료인
*🙋|person raising hand|손 든 사람
*🙆|person gesturing OK|오케이 하는 사람
*🙅|person gesturing no|안 된다는 사람
*🤷|person shrugging|어깨를 으쓱하는 사람
*🤦|person facepalming|이마를 짚는 사람
*🙇|person bowing|절하는 사람
*🏃|person running|달리는 사람
*💃|woman dancing|춤추는 여자
"""

internal const val EMOJI_NATURE = """
🐶|dog face|강아지
🐱|cat face|고양이
🐭|mouse face|생쥐
🐹|hamster|햄스터
🐰|rabbit face|토끼
🦊|fox|여우
🐻|bear|곰
🐼|panda|판다
🐨|koala|코알라
🐯|tiger face|호랑이
🦁|lion|사자
🐮|cow face|소
🐷|pig face|돼지
🐸|frog|개구리
🐵|monkey face|원숭이
🐔|chicken|닭
🐧|penguin|펭귄
🐦|bird|새
🐤|baby chick|병아리
🦆|duck|오리
🦅|eagle|독수리
🦉|owl|부엉이
🐺|wolf|늑대
🐗|boar|멧돼지
🐴|horse face|말
🦄|unicorn|유니콘
🐝|honeybee|꿀벌
🐛|bug|애벌레
🦋|butterfly|나비
🐌|snail|달팽이
🐞|lady beetle|무당벌레
🐢|turtle|거북
🐍|snake|뱀
🦖|T-Rex|티라노사우루스
🐙|octopus|문어
🦑|squid|오징어
🦀|crab|게
🐠|tropical fish|열대어
🐟|fish|물고기
🐬|dolphin|돌고래
🐳|spouting whale|물 뿜는 고래
🦈|shark|상어
🐊|crocodile|악어
🦓|zebra|얼룩말
🦒|giraffe|기린
🐘|elephant|코끼리
🦔|hedgehog|고슴도치
🐿️|chipmunk|다람쥐
🐾|paw prints|발자국
🌵|cactus|선인장
🎄|Christmas tree|크리스마스트리
🌲|evergreen tree|상록수
🌳|deciduous tree|나무
🌴|palm tree|야자수
🌱|seedling|새싹
🌿|herb|허브
🍀|four leaf clover|네잎클로버
🍁|maple leaf|단풍잎
🍂|fallen leaf|낙엽
🍄|mushroom|버섯
💐|bouquet|꽃다발
🌷|tulip|튤립
🌹|rose|장미
🌺|hibiscus|히비스커스
🌸|cherry blossom|벚꽃
🌼|blossom|꽃
🌻|sunflower|해바라기
🌞|sun with face|웃는 해
🌝|full moon face|웃는 보름달
🌙|crescent moon|초승달
⭐|star|별
🌟|glowing star|반짝이는 별
✨|sparkles|반짝반짝
⚡|high voltage|번개
🔥|fire|불
🌈|rainbow|무지개
☀️|sun|해
⛅|sun behind cloud|구름 뒤 해
☁️|cloud|구름
🌧️|cloud with rain|비구름
⛈️|cloud with lightning and rain|뇌우
❄️|snowflake|눈송이
☃️|snowman|눈사람
🌊|water wave|파도
💧|droplet|물방울
"""

internal const val EMOJI_FOOD = """
🍏|green apple|풋사과
🍎|red apple|사과
🍐|pear|배
🍊|tangerine|귤
🍋|lemon|레몬
🍌|banana|바나나
🍉|watermelon|수박
🍇|grapes|포도
🍓|strawberry|딸기
🫐|blueberries|블루베리
🍈|melon|멜론
🍒|cherries|체리
🍑|peach|복숭아
🥭|mango|망고
🍍|pineapple|파인애플
🥥|coconut|코코넛
🥝|kiwi fruit|키위
🍅|tomato|토마토
🥑|avocado|아보카도
🍆|eggplant|가지
🥔|potato|감자
🥕|carrot|당근
🌽|ear of corn|옥수수
🌶️|hot pepper|고추
🥒|cucumber|오이
🥬|leafy green|잎채소
🥦|broccoli|브로콜리
🧄|garlic|마늘
🧅|onion|양파
🥐|croissant|크루아상
🍞|bread|빵
🥖|baguette bread|바게트
🥨|pretzel|프레첼
🧀|cheese wedge|치즈
🥚|egg|달걀
🍳|cooking|달걀 프라이
🥞|pancakes|팬케이크
🧇|waffle|와플
🥓|bacon|베이컨
🍗|poultry leg|닭다리
🍖|meat on bone|고기
🌭|hot dog|핫도그
🍔|hamburger|햄버거
🍟|french fries|감자튀김
🍕|pizza|피자
🥪|sandwich|샌드위치
🌮|taco|타코
🌯|burrito|부리토
🥗|green salad|샐러드
🍝|spaghetti|스파게티
🍜|steaming bowl|라면
🍲|pot of food|찌개
🍛|curry rice|카레라이스
🍣|sushi|초밥
🍱|bento box|도시락
🥟|dumpling|만두
🍙|rice ball|주먹밥
🍚|cooked rice|밥
🍘|rice cracker|쌀과자
🍤|fried shrimp|새우튀김
🍦|soft ice cream|소프트아이스크림
🍩|doughnut|도넛
🍪|cookie|쿠키
🎂|birthday cake|생일 케이크
🍰|shortcake|조각 케이크
🧁|cupcake|컵케이크
🍫|chocolate bar|초콜릿
🍬|candy|사탕
🍭|lollipop|막대사탕
🍯|honey pot|꿀
🍿|popcorn|팝콘
☕|hot beverage|커피
🍵|teacup without handle|녹차
🧋|bubble tea|버블티
🥤|cup with straw|음료수
🍺|beer mug|맥주
🍻|clinking beer mugs|맥주 건배
🥂|clinking glasses|샴페인 건배
🍷|wine glass|와인
🥃|tumbler glass|위스키
🍸|cocktail glass|칵테일
🍶|sake|정종
🥢|chopsticks|젓가락
🍴|fork and knife|포크와 나이프
"""

internal const val EMOJI_ACTIVITY = """
⚽|soccer ball|축구공
🏀|basketball|농구공
🏈|american football|미식축구공
⚾|baseball|야구공
🥎|softball|소프트볼
🎾|tennis|테니스
🏐|volleyball|배구공
🏉|rugby football|럭비공
🎱|pool 8 ball|당구공
🏓|ping pong|탁구
🏸|badminton|배드민턴
🏒|ice hockey|아이스하키
⛳|flag in hole|골프
🏹|bow and arrow|활
🎣|fishing pole|낚시
🥊|boxing glove|권투 장갑
🥋|martial arts uniform|도복
⛸️|ice skate|스케이트
🎿|skis|스키
🛹|skateboard|스케이트보드
*🏂|snowboarder|스노보드
*🏋️|person lifting weights|역도
*🚴|person biking|자전거 타는 사람
*🏊|person swimming|수영하는 사람
*🧘|person in lotus position|요가
🏆|trophy|트로피
🥇|1st place medal|금메달
🥈|2nd place medal|은메달
🥉|3rd place medal|동메달
🏅|sports medal|메달
🎖️|military medal|훈장
🎫|ticket|티켓
🎟️|admission tickets|입장권
🎪|circus tent|서커스
🎭|performing arts|공연
🎨|artist palette|팔레트
🎬|clapper board|영화
🎤|microphone|마이크
🎧|headphone|헤드폰
🎼|musical score|악보
🎵|musical note|음표
🎹|musical keyboard|피아노
🥁|drum|드럼
🎷|saxophone|색소폰
🎺|trumpet|트럼펫
🎸|guitar|기타
🎻|violin|바이올린
🎲|game die|주사위
♟️|chess pawn|체스
🎯|bullseye|과녁
🎳|bowling|볼링
🎮|video game|게임
🧩|puzzle piece|퍼즐
🎉|party popper|축하
🎊|confetti ball|색종이
🎈|balloon|풍선
🎁|wrapped gift|선물
🎀|ribbon|리본
🎃|jack-o-lantern|호박 등
🎆|fireworks|불꽃놀이
🎇|sparkler|불꽃 막대
🧨|firecracker|폭죽
"""

internal const val EMOJI_TRAVEL = """
🚗|automobile|자동차
🚕|taxi|택시
🚙|sport utility vehicle|SUV
🚌|bus|버스
🏎️|racing car|경주용 자동차
🚓|police car|경찰차
🚑|ambulance|구급차
🚒|fire engine|소방차
🚚|delivery truck|트럭
🚜|tractor|트랙터
🛵|motor scooter|스쿠터
🏍️|motorcycle|오토바이
🚲|bicycle|자전거
🛴|kick scooter|킥보드
🚨|police car light|경광등
🚥|horizontal traffic light|신호등
🚧|construction|공사 중
⛽|fuel pump|주유소
🚏|bus stop|버스 정류장
🚆|train|기차
🚇|metro|지하철
🚄|high-speed train|고속열차
🚊|tram|트램
✈️|airplane|비행기
🛫|airplane departure|이륙
🛬|airplane arrival|착륙
🚁|helicopter|헬리콥터
🚀|rocket|로켓
🛸|flying saucer|비행접시
⛵|sailboat|요트
🚤|speedboat|모터보트
🛳️|passenger ship|여객선
⚓|anchor|닻
🗺️|world map|세계 지도
🧭|compass|나침반
🏔️|snow-capped mountain|설산
⛰️|mountain|산
🌋|volcano|화산
🏕️|camping|캠핑
🏖️|beach with umbrella|해변
🏝️|desert island|무인도
🏠|house|집
🏡|house with garden|정원이 있는 집
🏢|office building|사무실 건물
🏥|hospital|병원
🏦|bank|은행
🏨|hotel|호텔
🏪|convenience store|편의점
🏫|school|학교
🏰|castle|성
🗼|Tokyo tower|도쿄 타워
🗽|Statue of Liberty|자유의 여신상
⛪|church|교회
🕌|mosque|모스크
⛲|fountain|분수
🎡|ferris wheel|대관람차
🎢|roller coaster|롤러코스터
🌃|night with stars|밤 풍경
🌆|cityscape at dusk|해 질 녘 도시
🌅|sunrise|일출
🌉|bridge at night|밤 다리
🌍|globe showing Europe-Africa|지구
🌏|globe showing Asia-Australia|아시아가 보이는 지구
"""

internal const val EMOJI_OBJECTS = """
⌚|watch|손목시계
📱|mobile phone|휴대전화
💻|laptop|노트북
⌨️|keyboard|키보드
🖥️|desktop computer|데스크톱
🖨️|printer|프린터
🖱️|computer mouse|마우스
💾|floppy disk|플로피 디스크
💿|optical disk|CD
📷|camera|카메라
📸|camera with flash|플래시 카메라
📹|video camera|비디오카메라
🎥|movie camera|영화 카메라
📺|television|텔레비전
📻|radio|라디오
⏰|alarm clock|알람 시계
⏳|hourglass not done|모래시계
🔋|battery|배터리
🔌|electric plug|플러그
💡|light bulb|전구
🔦|flashlight|손전등
🕯️|candle|양초
💸|money with wings|날아가는 돈
💵|dollar banknote|지폐
💰|money bag|돈 자루
💳|credit card|신용카드
💎|gem stone|보석
🔧|wrench|렌치
🔨|hammer|망치
🛠️|hammer and wrench|공구
⚙️|gear|톱니바퀴
🧲|magnet|자석
🔑|key|열쇠
🔒|locked|자물쇠
🚪|door|문
🛏️|bed|침대
🛋️|couch and lamp|소파
🧸|teddy bear|곰 인형
🛒|shopping cart|쇼핑 카트
🎒|backpack|배낭
👓|glasses|안경
👕|t-shirt|티셔츠
👖|jeans|청바지
👗|dress|원피스
👟|running shoe|운동화
👠|high-heeled shoe|하이힐
👑|crown|왕관
🎩|top hat|실크해트
💄|lipstick|립스틱
💍|ring|반지
🌂|closed umbrella|접은 우산
☂️|umbrella|우산
📚|books|책
📖|open book|펼친 책
📝|memo|메모
✏️|pencil|연필
🖊️|pen|펜
📎|paperclip|클립
📌|pushpin|압정
📅|calendar|달력
📊|bar chart|막대그래프
📈|chart increasing|상승 그래프
📉|chart decreasing|하락 그래프
📁|file folder|폴더
📦|package|상자
📮|postbox|우체통
✉️|envelope|봉투
📧|e-mail|이메일
🔔|bell|종
📣|megaphone|확성기
🔍|magnifying glass tilted left|돋보기
💊|pill|알약
💉|syringe|주사기
🧪|test tube|시험관
🔬|microscope|현미경
🔭|telescope|망원경
🧹|broom|빗자루
🧻|roll of paper|휴지
🧼|soap|비누
🛁|bathtub|욕조
🗑️|wastebasket|휴지통
"""

internal const val EMOJI_SYMBOLS = """
❤️|red heart|빨간 하트
🧡|orange heart|주황 하트
💛|yellow heart|노란 하트
💚|green heart|초록 하트
💙|blue heart|파란 하트
💜|purple heart|보라 하트
🖤|black heart|검은 하트
🤍|white heart|흰 하트
🤎|brown heart|갈색 하트
🩷|pink heart|분홍 하트
🩵|light blue heart|하늘색 하트
💔|broken heart|깨진 하트
❣️|heart exclamation|하트 느낌표
💕|two hearts|두 하트
💞|revolving hearts|도는 하트
💓|beating heart|뛰는 하트
💗|growing heart|커지는 하트
💖|sparkling heart|반짝이는 하트
💘|heart with arrow|화살 맞은 하트
💝|heart with ribbon|리본 하트
💯|hundred points|100점
💢|anger symbol|화남 표시
💥|collision|쾅
💫|dizzy|어지러움
💬|speech balloon|말풍선
💭|thought balloon|생각 풍선
💤|zzz|쿨쿨
✅|check mark button|체크 표시
☑️|check box with check|체크 상자
✔️|check mark|체크
❌|cross mark|엑스
❎|cross mark button|엑스 버튼
➕|plus|더하기
➖|minus|빼기
➗|divide|나누기
✖️|multiply|곱하기
❓|red question mark|물음표
❔|white question mark|흰 물음표
❗|red exclamation mark|느낌표
‼️|double exclamation mark|느낌표 두 개
⁉️|exclamation question mark|느낌표 물음표
⚠️|warning|경고
🚫|prohibited|금지
⛔|no entry|진입 금지
🔞|no one under eighteen|청소년 관람 불가
♻️|recycling symbol|재활용
🔄|counterclockwise arrows button|새로 고침
🔁|repeat button|반복
▶️|play button|재생
⏸️|pause button|일시 정지
⏹️|stop button|정지
⏩|fast-forward button|빨리 감기
⬆️|up arrow|위쪽 화살표
⬇️|down arrow|아래쪽 화살표
⬅️|left arrow|왼쪽 화살표
➡️|right arrow|오른쪽 화살표
🔴|red circle|빨간 원
🟠|orange circle|주황 원
🟡|yellow circle|노란 원
🟢|green circle|초록 원
🔵|blue circle|파란 원
🟣|purple circle|보라 원
⚫|black circle|검은 원
⚪|white circle|흰 원
🟥|red square|빨간 사각형
🟩|green square|초록 사각형
🟦|blue square|파란 사각형
🔶|large orange diamond|주황 마름모
🔷|large blue diamond|파란 마름모
⭕|hollow red circle|동그라미
🆗|OK button|OK 버튼
🆕|NEW button|NEW 버튼
🆒|COOL button|COOL 버튼
🆓|FREE button|FREE 버튼
🆘|SOS button|SOS 버튼
🔝|TOP arrow|TOP 화살표
©️|copyright|저작권
®️|registered|등록 상표
™️|trade mark|상표
#️⃣|keycap number sign|샵
1️⃣|keycap 1|숫자 1
2️⃣|keycap 2|숫자 2
3️⃣|keycap 3|숫자 3
🔟|keycap 10|숫자 10
☮️|peace symbol|평화
☯️|yin yang|음양
♈|Aries|양자리
♉|Taurus|황소자리
🏧|ATM sign|ATM
🚾|water closet|화장실
♿|wheelchair symbol|휠체어
🅿️|P button|주차
"""

internal const val EMOJI_FLAGS = """
🏁|chequered flag|체크무늬 깃발
🚩|triangular flag|삼각 깃발
🎌|crossed flags|교차한 깃발
🏴|black flag|검은 깃발
🏳️|white flag|흰 깃발
🏳️‍🌈|rainbow flag|무지개 깃발
🏴‍☠️|pirate flag|해적 깃발
🇰🇷|flag: South Korea|대한민국 국기
🇺🇸|flag: United States|미국 국기
🇯🇵|flag: Japan|일본 국기
🇨🇳|flag: China|중국 국기
🇹🇼|flag: Taiwan|대만 깃발
🇭🇰|flag: Hong Kong SAR China|홍콩 깃발
🇬🇧|flag: United Kingdom|영국 국기
🇫🇷|flag: France|프랑스 국기
🇩🇪|flag: Germany|독일 국기
🇮🇹|flag: Italy|이탈리아 국기
🇪🇸|flag: Spain|스페인 국기
🇵🇹|flag: Portugal|포르투갈 국기
🇳🇱|flag: Netherlands|네덜란드 국기
🇧🇪|flag: Belgium|벨기에 국기
🇨🇭|flag: Switzerland|스위스 국기
🇦🇹|flag: Austria|오스트리아 국기
🇸🇪|flag: Sweden|스웨덴 국기
🇳🇴|flag: Norway|노르웨이 국기
🇩🇰|flag: Denmark|덴마크 국기
🇫🇮|flag: Finland|핀란드 국기
🇮🇪|flag: Ireland|아일랜드 국기
🇵🇱|flag: Poland|폴란드 국기
🇺🇦|flag: Ukraine|우크라이나 국기
🇷🇺|flag: Russia|러시아 국기
🇹🇷|flag: Türkiye|튀르키예 국기
🇬🇷|flag: Greece|그리스 국기
🇨🇦|flag: Canada|캐나다 국기
🇲🇽|flag: Mexico|멕시코 국기
🇧🇷|flag: Brazil|브라질 국기
🇦🇷|flag: Argentina|아르헨티나 국기
🇨🇱|flag: Chile|칠레 국기
🇦🇺|flag: Australia|호주 국기
🇳🇿|flag: New Zealand|뉴질랜드 국기
🇮🇳|flag: India|인도 국기
🇮🇩|flag: Indonesia|인도네시아 국기
🇹🇭|flag: Thailand|태국 국기
🇻🇳|flag: Vietnam|베트남 국기
🇵🇭|flag: Philippines|필리핀 국기
🇲🇾|flag: Malaysia|말레이시아 국기
🇸🇬|flag: Singapore|싱가포르 국기
🇸🇦|flag: Saudi Arabia|사우디아라비아 국기
🇦🇪|flag: United Arab Emirates|아랍에미리트 국기
🇮🇱|flag: Israel|이스라엘 국기
🇪🇬|flag: Egypt|이집트 국기
🇿🇦|flag: South Africa|남아프리카 공화국 국기
🇳🇬|flag: Nigeria|나이지리아 국기
🇰🇪|flag: Kenya|케냐 국기
🇺🇳|flag: United Nations|국제연합 깃발
🇪🇺|flag: European Union|유럽연합 깃발
"""
