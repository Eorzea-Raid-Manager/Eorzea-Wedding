// 스크린샷 장소 후보. 출처와 한글 지명 대조는 docs 의 조사 기록을 따른다. 게임에서 직접 확인하기 전의 정보다.

export type Spot = {
  id: number;
  expansion: string;
  region: string;
  name: string;
  nameEn: string;
  coords: string;
  mood: string;
  tip: string;
  kind: string;
  source: string;
  status: string;
};

export const SPOTS: Spot[] = [
  { id: 1, expansion: "신생", region: "중부 라노시아", name: "바다노래 석굴", nameEn: "Seasong Grotto", coords: "(20.3, 18.8)", mood: "조용하고 아늑한 동굴 은신처", tip: "동굴 입구의 빛을 등지지 말고 안쪽에서 입구 쪽을 향해 찍으면 실루엣이 살아납니다. 두 사람이 가까이 서는 컷에 어울립니다.", kind: "자연", source: "GINX 탐방기", status: "좌표 출처 있음" },
  { id: 2, expansion: "신생", region: "서부 라노시아", name: "바다뱀 소굴", nameEn: "The Serpent's Tongue", coords: "(12.7, 17.1)", mood: "거칠고 약간 긴장되지만 배 앞머리에서는 느긋한 분위기", tip: "배 앞머리에서 바다를 향해 서는 구도가 무난합니다. 해적 소굴이라 적이 있을 수 있으니 촬영 전에 주변을 정리하세요.", kind: "해안", source: "GINX 탐방기", status: "좌표 출처 있음" },
  { id: 3, expansion: "신생", region: "고지 라노시아", name: "살라오스의 유해", nameEn: "Thalaos", coords: "(13.0, 22.4)", mood: "차분하고 음산한 분위기, 비 올 때 특히 어울림", tip: "날씨를 비로 고정하면 분위기가 살아납니다. 밝은 의상보다 어두운 의상이 배경과 잘 맞습니다.", kind: "유적", source: "GINX 탐방기", status: "좌표 출처 있음" },
  { id: 4, expansion: "신생", region: "외지 라노시아", name: "은둔자의 암자", nameEn: "The Hermit's Hovel", coords: "(15.9, 9.3)", mood: "외딴 열대 석호와 폭포, 한적하고 평온함", tip: "물가를 앞에 두고 인물을 작게 넣으면 풍경이 강조됩니다. 한적한 곳이라 단체 촬영 자리로 쓰기 좋습니다.", kind: "자연", source: "GINX 탐방기 / Game Rant 목록", status: "좌표 출처 있음" },
  { id: 5, expansion: "신생", region: "동부 라노시아", name: "로타노 해 위의 배", nameEn: "Boat on the Rhotano Sea", coords: "(38.6, 24.7)", mood: "가볍고 경쾌한, 일출 풍경이 좋은 선상", tip: "일출 시간대에 맞춰 시간을 고정해 찍으면 하늘 색이 곱습니다. 갑판 난간을 활용해 인물 위치를 잡으세요.", kind: "해안", source: "GINX 탐방기", status: "좌표 출처 있음 (한글명 없음, 설명형 이름)" },
  { id: 6, expansion: "신생", region: "동부 라노시아", name: "코스타 델 솔", nameEn: "Costa del Sol", coords: "지역 단위", mood: "엽서 같은 하얀 모래와 맑은 바다, 노을 풍경", tip: "노을 시간대에 해변선을 따라 걷는 구도나 물가에 앉은 구도가 잘 어울립니다.", kind: "해안", source: "Game Rant 목록", status: "지역 단위, 세부 위치는 직접 확인" },
  { id: 7, expansion: "신생", region: "중부 라노시아", name: "여름여울", nameEn: "Summerford", coords: "(17, 20)", mood: "탁 트인 바다 너머로 림사 로민사가 보이는 전망", tip: "물가 쪽에서 도시가 배경으로 들어오는 구도를 잡아 보세요.", kind: "해안", source: "SE 포럼(2014) 글", status: "좌표는 2014년 글 기준, 현재 확인 필요" },
  { id: 8, expansion: "신생", region: "서부 라노시아", name: "해골 골짜기(등대 뒤)", nameEn: "Skull Valley", coords: "(30, 30)", mood: "등대 뒤편에서 보는 바다 전망", tip: "등대를 한쪽에 두고 수평선을 넓게 넣으면 안정적인 구도가 됩니다.", kind: "해안", source: "SE 포럼(2014) 글", status: "좌표는 2014년 글 기준, 현재 확인 필요" },
  { id: 9, expansion: "신생", region: "서부 라노시아", name: "맥주 항구", nameEn: "Aleport", coords: "(25, 28)", mood: "항구 마을 분위기(원문에 사진 없음)", tip: "마을 분위기라 인물 중심의 캐주얼한 컷에 쓸 만합니다.", kind: "마을", source: "SE 포럼(2014) 글", status: "좌표는 2014년 글 기준, 현재 확인 필요, 후보 수준" },
  { id: 10, expansion: "신생", region: "동부 라노시아", name: "핏빛해안", nameEn: "Bloodshore", coords: "(32, 32)", mood: "해안가 풍경", tip: "물가 쪽에서 해안선을 따라 찍는 구도를 시도해 보세요.", kind: "해안", source: "SE 포럼(2014) 글", status: "좌표는 2014년 글 기준, 현재 확인 필요" },
  { id: 11, expansion: "신생", region: "동부 라노시아", name: "숨겨진 폭포", nameEn: "Hidden Falls", coords: "(31, 23)", mood: "숨은 폭포 풍경", tip: "폭포가 배경이 되는 정면 구도, 물소리가 있는 한적한 컷에 어울립니다.", kind: "자연", source: "SE 포럼(2014) 글", status: "좌표는 2014년 글 기준, 현재 확인 필요" },
  { id: 12, expansion: "신생", region: "동부 라노시아", name: "붉은사마귀 폭포(빗물받이 숲)", nameEn: "Red Mantis Falls / Raincatcher Gully", coords: "(15, 27)", mood: "폭포가 있는 숲 풍경", tip: "폭포를 중심에 두고 인물을 한쪽으로 비켜 서게 하세요.", kind: "자연", source: "SE 포럼(2014) 글", status: "좌표는 2014년 글 기준, 현재 확인 필요" },
  { id: 13, expansion: "신생", region: "외지 라노시아", name: "무쇠호수", nameEn: "Iron Lake", coords: "(24, 18)", mood: "호숫가 풍경", tip: "물에 비친 하늘을 활용하는 구도가 어울립니다.", kind: "자연", source: "SE 포럼(2014) 글", status: "좌표는 2014년 글 기준, 현재 확인 필요" },
  { id: 14, expansion: "신생", region: "북부삼림", name: "오리나무 샘", nameEn: "Alder Springs", coords: "(15, 27)", mood: "한적하고 아름다워 로맨틱한 숲속 샘", tip: "잔잔한 물을 배경으로 둘이 나란히 앉는 컷이 무난합니다.", kind: "자연", source: "SE 포럼(2014) 글", status: "좌표는 2014년 글 기준, 현재 확인 필요" },
  { id: 15, expansion: "신생", region: "북부삼림", name: "이크살군 벌채장", nameEn: "Ixali Logging Grounds", coords: "(18.5, 19.5)", mood: "소박하고 따뜻한 모닥불과 별빛", tip: "밤 시간대로 고정하고 모닥불 곁에 앉는 구도가 어울립니다.", kind: "야영지", source: "GINX 탐방기", status: "좌표 출처 있음" },
  { id: 16, expansion: "신생", region: "동부삼림", name: "아홉덩굴 숲", nameEn: "Nine Ivies", coords: "(22, 24)", mood: "숲속의 고요한 장소(원문 'Little Solace')", tip: "나무 사이로 들어오는 빛을 활용해 약간 멀리서 찍어 보세요.", kind: "자연", source: "SE 포럼(2014) 글", status: "좌표는 2014년 글 기준, 현재 확인 필요" },
  { id: 17, expansion: "신생", region: "동부삼림", name: "금빛잎새 단", nameEn: "Goldleaf Dais", coords: "동부삼림 북동쪽 끝", mood: "빛나는 큰 포자와 낯선 식물이 가득한 숲의 신비로운 분위기", tip: "어두운 시간대에 빛나는 포자를 배경에 넣고 밝은 색 의상을 입으면 분위기가 살아납니다.", kind: "자연", source: "WoW Carry GPose 목록", status: "지역 단위, 세부 위치는 직접 확인" },
  { id: 18, expansion: "신생", region: "동부삼림", name: "실프 영지", nameEn: "Sylphlands", coords: "지역 단위", mood: "빛나는 버섯과 거대한 나무의 몽환적인 숲", tip: "몽환적인 분위기가 필요한 컷에 쓰되, 적 구역이라 이동할 때 주의하세요.", kind: "자연", source: "Game Rant 목록", status: "지역 단위, 세부 위치는 직접 확인" },
  { id: 19, expansion: "신생", region: "그리다니아", name: "그리다니아 신시가지·구시가지", nameEn: "New / Old Gridania", coords: "지역 단위", mood: "자연과 어우러진 평화로운 도시", tip: "도시 안 나무 구조물과 물가를 이용하면 자연스러운 배경이 됩니다.", kind: "도시", source: "Game Rant 목록", status: "지역 단위, 세부 위치는 직접 확인" },
  { id: 20, expansion: "신생", region: "서부 다날란", name: "은 장터", nameEn: "The Silver Bazaar", coords: "(15, 30)", mood: "한적한 풍경 위주의 장소", tip: "붐비지 않는 시간대에 찍으면 화면이 깔끔합니다.", kind: "마을", source: "SE 포럼(2014) 글", status: "좌표는 2014년 글 기준, 현재 확인 필요" },
  { id: 21, expansion: "신생", region: "서부 다날란", name: "초승달 만", nameEn: "Crescent Cove", coords: "(15, 19)", mood: "바다를 내려다보는 부두", tip: "부두 끝에서 수평선을 향한 구도가 어울립니다.", kind: "해안", source: "SE 포럼(2014) 글", status: "좌표는 2014년 글 기준, 현재 확인 필요" },
  { id: 22, expansion: "신생", region: "동부 다날란", name: "불타는 장벽", nameEn: "The Burning Wall", coords: "(25, 25)", mood: "원문에 사진이 없는 후보", tip: "후보 수준이라 가 보고 쓸 만한지 확인해 주세요.", kind: "후보", source: "SE 포럼(2014) 글", status: "좌표는 2014년 글 기준, 현재 확인 필요, 후보 수준" },
  { id: 23, expansion: "신생", region: "동부 다날란", name: "모래 관문", nameEn: "Sandgate", coords: "(24, 29)", mood: "사막 변방의 풍경", tip: "사막의 넓은 하늘과 모래 질감을 살리는 광각 구도를 써 보세요.", kind: "사막", source: "SE 포럼(2014) 글", status: "좌표는 2014년 글 기준, 현재 확인 필요" },
  { id: 24, expansion: "신생", region: "남부 다날란", name: "사골리 사막", nameEn: "Sagolii Desert", coords: "(15, 31)", mood: "끝없는 사막 풍경", tip: "인물을 작게 넣고 모래 능선을 길게 잡으면 스케일이 살아납니다.", kind: "사막", source: "SE 포럼(2014) 글", status: "좌표는 2014년 글 기준, 현재 확인 필요" },
  { id: 25, expansion: "신생", region: "동부 다날란", name: "동부 다날란", nameEn: "Eastern Thanalan", coords: "지역 단위", mood: "빛나는 수정이 있는 쓸쓸하고 으스스한 사막", tip: "어두운 의상과 대비되는 수정 빛을 활용해 보세요.", kind: "사막", source: "Game Rant 목록", status: "지역 단위, 세부 위치는 직접 확인" },
  { id: 26, expansion: "신생", region: "커르다스 중앙고지", name: "하얀테 전초지(최상층)", nameEn: "Whitebrim Front", coords: "(12, 17)", mood: "눈 덮인 고지의 높은 전망", tip: "높은 곳에서 눈 덮인 지형을 넓게 넣는 구도가 좋습니다.", kind: "설원", source: "SE 포럼(2014) 글", status: "좌표는 2014년 글 기준, 현재 확인 필요" },
  { id: 27, expansion: "창천", region: "저지 드라바니아", name: "알렉산더가 보이는 전망", nameEn: "A View of Alexander", coords: "(17.9, 23.0)", mood: "평원을 가로지르는 웅장한 전망", tip: "높은 곳에서 평원을 내려다보며 인물을 한쪽에 두는 구도가 어울립니다.", kind: "전망", source: "GINX 탐방기", status: "좌표 출처 있음 (한글명 미확인, 직접 확인)" },
  { id: 28, expansion: "창천", region: "이딜샤이어", name: "달팽이 광장", nameEn: "The Snail", coords: "(4.7, 7.4)", mood: "꽃과 분수가 있는 밝고 환한 광장", tip: "낮 시간대에 분수를 중심으로 찍으면 화사한 컷이 나옵니다.", kind: "마을", source: "GINX 탐방기", status: "좌표 출처 있음" },
  { id: 29, expansion: "창천", region: "이딜샤이어", name: "이딜샤이어", nameEn: "Idyllshire", coords: "지역 단위", mood: "빅토리아풍 건물의 아기자기한 마을", tip: "건물 외벽을 배경으로 인물 상반신 위주의 컷이 어울립니다.", kind: "마을", source: "Game Rant 목록", status: "지역 단위, 세부 위치는 직접 확인" },
  { id: 30, expansion: "창천", region: "아발라시아 구름바다", name: "모크 우글 섬", nameEn: "Mok Oogl Island", coords: "(15.6, 7.8)", mood: "바람 부는 하늘 위의 아기자기하고 가벼운 섬", tip: "하늘을 넓게 넣고 구름을 배경으로 한 구도가 어울립니다.", kind: "전망", source: "GINX 탐방기", status: "좌표 출처 있음" },
  { id: 31, expansion: "창천", region: "이슈가르드", name: "이슈가르드", nameEn: "Ishgard", coords: "지역 단위", mood: "고딕풍 도시, 밤은 음산하고 낮은 동화 같음", tip: "시간대를 낮과 밤 두 번 나눠서 찍으면 분위기가 크게 달라집니다.", kind: "도시", source: "Game Rant 목록 / WoW Carry GPose 목록", status: "지역 단위, 세부 위치는 직접 확인" },
  { id: 32, expansion: "창천", region: "이슈가르드", name: "이슈가르드 교황청", nameEn: "The Vault", coords: "던전 내부(탐험 모드)", mood: "스테인드글라스와 높은 아치, 엄숙한 기사풍", tip: "빛줄기가 들어오는 방향을 앞에 두고 인물을 중앙에 세우면 성스러운 컷이 나옵니다.", kind: "실내", source: "Game Rant 목록 / WoW Carry GPose 목록", status: "탐험 모드로 입장, 직접 확인" },
  { id: 33, expansion: "창천", region: "커르다스 서부고지", name: "어스름 요새", nameEn: "Dusk Vigil", coords: "던전 지역", mood: "서리 낀 엄격한 기사풍 분위기", tip: "갑옷류 의상과 어울립니다. 정면보다 약간 아래에서 올려다보는 구도를 시도해 보세요.", kind: "실내", source: "WoW Carry GPose 목록", status: "탐험 모드 등 진입 방법 확인" },
  { id: 34, expansion: "창천", region: "드라바니아", name: "소르 카이", nameEn: "Sohr Khai", coords: "던전 지역", mood: "용이 지은 성소의 떠 있는 섬과 높은 기둥", tip: "기둥 사이로 인물을 작게 넣으면 규모가 강조됩니다.", kind: "던전", source: "Game Rant 목록", status: "던전, 진입 방법 확인" },
  { id: 35, expansion: "창천", region: "이슈가르드", name: "구브라 환상도서관", nameEn: "The Great Gubal Library", coords: "던전 내부", mood: "촛불이 켜진 방대한 도서관, 버려진 느낌", tip: "샹들리에와 서가를 넣고 책을 든 포즈가 어울립니다.", kind: "실내", source: "Game Rant 목록", status: "던전, 진입 방법 확인" },
  { id: 36, expansion: "홍련", region: "쿠가네", name: "쿠가네", nameEn: "Kugane", coords: "지역 단위", mood: "일본풍 지붕과 아치 다리가 있는 항구 도시", tip: "다리를 배경으로 하거나 지붕 위 시점에서 찍으면 도시 느낌이 강조됩니다.", kind: "도시", source: "Game Rant 목록", status: "지역 단위, 세부 위치는 직접 확인" },
  { id: 37, expansion: "홍련", region: "도마 도읍지", name: "도마 도읍지", nameEn: "The Doman Enclave", coords: "지역 단위", mood: "저녁 등불과 벚꽃, 따뜻한 동양풍", tip: "저녁 시간대에 등불을 배경에 넣고 한복·기모노풍 의상을 쓰면 잘 어울립니다.", kind: "마을", source: "WoW Carry GPose 목록", status: "지역 단위, 세부 위치는 직접 확인" },
  { id: 38, expansion: "홍련", region: "얀샤", name: "매천향", nameEn: "Plum Spring", coords: "(36.3, 23.4)", mood: "전쟁 중에도 평온한 꽃 핀 휴식처", tip: "꽃나무 아래에서 둘이 걷는 구도가 어울립니다.", kind: "자연", source: "GINX 탐방기", status: "좌표 출처 있음" },
  { id: 39, expansion: "홍련", region: "기라바니아 산악지대", name: "속죄의 가지", nameEn: "The Arms of Meed", coords: "(9.3, 37.1)", mood: "사색적이고 엄숙한 폐허", tip: "낮은 각도에서 폐허 기둥을 앞에 넣으면 역사감이 살아납니다.", kind: "유적", source: "GINX 탐방기", status: "좌표 출처 있음" },
  { id: 40, expansion: "홍련", region: "기라바니아 산악지대", name: "기라바니아 산악지대", nameEn: "The Peaks", coords: "지역 단위", mood: "사막 산꼭대기의 푸른 나무와 오래된 배", tip: "나무와 배를 함께 넣는 구도를 찾아보세요.", kind: "전망", source: "Game Rant 목록", status: "지역 단위, 세부 위치는 직접 확인" },
  { id: 41, expansion: "홍련", region: "홍옥해", name: "홍옥해", nameEn: "The Ruby Sea", coords: "지역 단위", mood: "수중 마을과 산호초, 도마풍 건물", tip: "수면 높이에서 건물과 바다를 함께 넣어 보세요.", kind: "해안", source: "Game Rant 목록", status: "지역 단위, 세부 위치는 직접 확인" },
  { id: 42, expansion: "홍련", region: "아짐 대초원", name: "아짐 대초원", nameEn: "The Azim Steppe", coords: "지역 단위", mood: "돌기둥이 둘러싼 넓은 초원, 고요한 겉모습", tip: "인물을 작게 넣고 지평선을 낮게 잡으면 광활함이 살아납니다.", kind: "초원", source: "Game Rant 목록", status: "지역 단위, 세부 위치는 직접 확인" },
  { id: 43, expansion: "칠흑", region: "일 메그", name: "일 메그", nameEn: "Il Mheg", coords: "지역 단위", mood: "분홍 꽃나무와 반짝이는 바다, 비현실적인 규모의 동화 풍경", tip: "꽃나무가 많은 구간에서 낮은 해를 활용하면 화사한 컷이 나옵니다.", kind: "자연", source: "Game Rant 목록 / WoW Carry GPose 목록", status: "지역 단위, 세부 위치는 직접 확인" },
  { id: 44, expansion: "칠흑", region: "라케티카 대삼림", name: "라케티카 대삼림 / 파노브 마을", nameEn: "The Rak'tika Greatwood / Fanow", coords: "지역 단위", mood: "거대한 나무와 푸른 꽃, 폭포, 나무 위 마을", tip: "나무 위 마을 구조물을 배경으로 하면 높이감이 생깁니다.", kind: "자연", source: "Game Rant 목록", status: "지역 단위, 세부 위치는 직접 확인" },
  { id: 45, expansion: "칠흑", region: "크리스타리움", name: "성견의 방", nameEn: "The Ocular", coords: "지역 단위", mood: "푸른색과 금색의 천문대 같은 둥근 방", tip: "바닥 무늬를 활용해 위에서 내려다보는 구도가 어울립니다.", kind: "실내", source: "Game Rant 목록", status: "지역 단위, 세부 위치는 직접 확인" },
  { id: 46, expansion: "칠흑", region: "템페스트", name: "템페스트(수중 전망)", nameEn: "The Tempest", coords: "지역 단위", mood: "안개 낀 물속 탑이 있는 비극적이고 영웅적인 분위기", tip: "수중이라 시야가 좁으니 인물을 중앙에 두고 단순한 구도로 찍으세요.", kind: "수중", source: "WoW Carry GPose 목록", status: "지역 단위, 세부 위치는 직접 확인" },
  { id: 47, expansion: "칠흑", region: "성 모샨 식물원", name: "성 모샨 식물원", nameEn: "Saint Mocianne's Arboretum", coords: "던전 지역", mood: "발광하는 초록·푸른 빛과 옛 석조물, 신비로운 분위기", tip: "어두운 환경에서 빛나는 식물을 배경에 넣으세요.", kind: "실내", source: "WoW Carry GPose 목록", status: "던전, 진입 방법 확인" },
  { id: 48, expansion: "칠흑", region: "크리스타리움 / 율모어", name: "크리스타리움, 율모어", nameEn: "The Crystarium / Eulmore", coords: "지역 단위", mood: "공식 풍경 기록 지점이 있는 도시들", tip: "분위기는 직접 가서 확인해 보세요.", kind: "도시", source: "Icy Veins·Mithrie 풍경 기록", status: "분위기는 근거 약함, 직접 확인" },
  { id: 49, expansion: "효월", region: "비탄의 바다", name: "비탄의 바다", nameEn: "Mare Lamentorum", coords: "지역 단위", mood: "빛나는 동굴과 떠 있는 수정, 푸른 궁전, 별이 쏟아지는 하늘", tip: "밤하늘을 넓게 넣고 인물을 작게 두면 우주 느낌이 납니다.", kind: "자연", source: "Game Rant 목록", status: "지역 단위, 세부 위치는 직접 확인" },
  { id: 50, expansion: "효월", region: "비탄의 바다", name: "키도니아 언덕", nameEn: "Kydonia Knolls", coords: "(11.5, 22.3)", mood: "조용하고 낯선, 넓고 외로운 평온함", tip: "인물을 한쪽에 두고 여백을 크게 두는 구도가 어울립니다.", kind: "전망", source: "GINX 탐방기", status: "좌표 출처 있음" },
  { id: 51, expansion: "효월", region: "라자한", name: "라자한", nameEn: "Radz-at-Han", coords: "지역 단위", mood: "비단과 등불, 알록달록한 조각상과 분수의 무역 도시", tip: "등불이 많은 곳에서 저녁 시간대로 고정하면 화려합니다.", kind: "도시", source: "Game Rant 목록", status: "지역 단위, 세부 위치는 직접 확인" },
  { id: 52, expansion: "효월", region: "영구 초토지대", name: "영구 초토지대", nameEn: "The Burn", coords: "지역 단위", mood: "재와 옅은 모래만 있는 미니멀한 풍경, 색 없는 배경", tip: "단색 배경이라 화려한 의상을 돋보이게 하는 데 좋습니다.", kind: "사막", source: "WoW Carry GPose 목록", status: "지역 단위, 세부 위치는 직접 확인" },
  { id: 53, expansion: "효월", region: "그랑 코스모스", name: "그랑 코스모스", nameEn: "The Grand Cosmos", coords: "던전 내부(탐험 모드)", mood: "일정한 조명의 웅장한 대리석 건물, 스튜디오 같은 느낌", tip: "조명이 일정해 의상 소개 컷이나 전신 촬영에 적합합니다.", kind: "실내", source: "WoW Carry GPose 목록", status: "탐험 모드로 입장, 직접 확인" },
  { id: 54, expansion: "효월", region: "엘피스", name: "엘피스", nameEn: "Elpis", coords: "지역 단위", mood: "꽃이 가득한 정원 같은 풍경으로 촬영가들이 즐겨 찾는 곳", tip: "꽃밭을 앞쪽에 두고 인물을 뒤에 세우는 구도가 어울립니다.", kind: "자연", source: "Icy Veins·Mithrie 풍경 기록", status: "분위기는 근거 약함, 직접 확인" },
  { id: 55, expansion: "효월", region: "샬레이안·라비린토스·사베네어 섬·갈레말드·울티마 툴레", name: "효월 풍경 기록 지역들", nameEn: "Old Sharlayan / Labyrinthos / Thavnair / Garlemald / Ultima Thule", coords: "지역 단위", mood: "공식 풍경 기록 지점이 지역마다 5~7곳씩 있음", tip: "풍경 기록 전체 목록에서 마음에 드는 지점을 고르면 됩니다.", kind: "목록", source: "Icy Veins·Mithrie 풍경 기록", status: "분위기는 직접 확인" },
  { id: 56, expansion: "황금", region: "툴라이욜라 외 6개 지역", name: "황금의 유산 풍경 기록 지역들", nameEn: "Tuliyollal / Urqopacha / Kozama'uka / Yak T'el / Shaaloani / Heritage Found / Living Memory", coords: "지역 단위", mood: "공식 풍경 기록 지점이 45곳 있는 지역들. 7.0에서 그래픽이 개선됨", tip: "풍경 기록을 따라가다 마음에 드는 지점을 고르는 것이 가장 빠릅니다.", kind: "목록", source: "Icy Veins·Mithrie 풍경 기록", status: "분위기는 직접 확인" },
];
