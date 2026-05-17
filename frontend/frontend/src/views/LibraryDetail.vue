<template>
  <div class="detail-container" v-if="library">
    <div class="info-card">
      <button @click="$router.back()" class="back-btn">⬅ 뒤로 가기</button>

      <h2 class="lib-name">{{ library.도서관명 }}</h2>

      <div class="info-status-grid">
        <div class="status-item">
          <div class="icon-circle">⏰</div>
          <div class="status-text">
            <span class="status-label">운영시간</span>
            <span class="status-value">
              {{
                naruLibInfo?.operatingTime ||
                (library.평일운영시작시각
                  ? library.평일운영시작시각 + ' ~ ' + library.평일운영종료시각
                  : '정보 없음')
              }}
            </span>
          </div>
        </div>

        <div class="status-item">
          <div class="icon-circle">🗓️</div>
          <div class="status-text">
            <span class="status-label">휴관일</span>
            <span class="status-value">
              {{ naruLibInfo?.closed || library.휴관일 || '정보 없음' }}
            </span>
          </div>
        </div>

        <div class="status-item">
          <div class="icon-circle">📞</div>
          <div class="status-text">
            <span class="status-label">전화번호</span>
            <span class="status-value">
              {{
                kakaoInfo?.phone ||
                naruLibInfo?.tel ||
                library.전화번호 ||
                '정보 없음'
              }}
            </span>
          </div>
        </div>
      </div>

      <div class="route-section">
        <h3>📍 현재 위치에서 오는 길</h3>
        <p class="route-tip">
          현재 위치로부터 {{ library.도서관명 }}까지 실시간 교통정보가 반영된
          추천 경로를 확인하세요.
        </p>

        <button @click="openKakaoMapRoute" class="kakaomap-btn">
          <span class="btn-icon">📍</span> 카카오맵에서 대중교통 경로 확인
        </button>
      </div>
    </div>

    <section class="book-search-section">
      <h3>🔍 이 도서관 소장 도서 검색</h3>
      <div class="search-box">
        <input
          v-model="inLibraryQuery"
          @keyup.enter="searchInLibrary"
          placeholder="도서관 내 소장 도서 검색"
          class="search-input"
        />
        <button @click="searchInLibrary" class="search-confirm-btn">
          검색
        </button>
      </div>

      <div class="internal-book-results">
        <div
          v-for="item in internalBooks.slice(0, visibleCount)"
          :key="item.doc.isbn13"
          class="internal-book-card"
        >
          <div class="book-info">
            <strong>{{ item.doc.bookname }}</strong>
            <p>{{ item.doc.authors }} | {{ item.doc.publisher }}</p>
          </div>
          <span
            class="loan-status"
            :class="{ available: item.doc.loanable === 'Yes' }"
          >
            {{ item.doc.loanable === 'Yes' ? '대출가능' : '대출중' }}
          </span>
        </div>

        <div
          v-if="internalBooks.length > visibleCount"
          class="more-btn-container"
        >
          <button @click="visibleCount += 5" class="more-btn">
            검색 결과 더보기 +
          </button>
        </div>

        <p v-if="hasSearched && internalBooks.length === 0" class="no-result">
          검색 결과가 없습니다.
        </p>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import axios from 'axios';

const library = ref(null);
const kakaoInfo = ref(null);
const naruLibInfo = ref(null);
const inLibraryQuery = ref('');
const internalBooks = ref([]);
const visibleCount = ref(5);
const hasSearched = ref(false);
const targetLibCode = ref('');
const userCoords = ref(null);
const mapUrl = ref('');

// 지역 매핑 테이블
const areaCodeMap = {
  서울: '11',
  서울특별시: '11',
  부산: '21',
  대구: '22',
  인천: '23',
  광주: '24',
  대전: '25',
  울산: '26',
  세종: '29',
  경기: '31',
  강원: '32',
  충북: '33',
  충남: '34',
  전북: '35',
  전남: '36',
  경북: '37',
  경남: '38',
  제주: '39',
};

// 1. 카카오 상세 정보
const fetchKakaoDetail = async (libName) => {
  try {
    const res = await axios.get(
      `http://localhost:8080/api/library/kakao?name=${encodeURIComponent(libName)}`,
    );
    if (res.data.documents?.length > 0) {
      kakaoInfo.value = res.data.documents[0];
    }
  } catch (e) {
    console.error('카카오 로드 실패', e);
  }
};

// 2. 정보나루 도서관 코드 및 상세정보 가져오기
const fetchNaruInfo = async () => {
  try {
    if (!library.value || !library.value.주소) return;

    const fullAddress = library.value.주소 || '';
    const province = fullAddress.split(' ')[0] || '충남';
    const areaCode = areaCodeMap[province] || '34';
    const libName = library.value.도서관명;

    const res = await axios.get(`http://localhost:8080/api/library/find-code`, {
      params: { areaCode, name: libName },
    });

    if (res.data.response && res.data.response.libs?.length > 0) {
      const libData = res.data.response.libs[0].lib;
      naruLibInfo.value = libData;
      targetLibCode.value = libData.libCode;
    }
  } catch (e) {
    console.error('정보나루 코드 찾기 실패:', e);
  }
};

// 3. 도서관 내 도서 검색
const searchInLibrary = async () => {
  if (!inLibraryQuery.value || !targetLibCode.value) {
    alert('도서관 코드를 로딩 중이거나 검색어가 없습니다.');
    return;
  }
  visibleCount.value = 5;
  try {
    const res = await axios.get(`http://localhost:8080/api/library/books`, {
      params: { libCode: targetLibCode.value, keyword: inLibraryQuery.value },
    });
    internalBooks.value = res.data.response.docs || [];
    hasSearched.value = true;
  } catch (e) {
    console.error('소장 도서 검색 실패', e);
  }
};

// 라이프사이클 마운트 (중복 로직 단일화 통합)
onMounted(async () => {
  const savedLib = sessionStorage.getItem('selectedLibrary');
  const savedCoords = sessionStorage.getItem('userCoords');

  if (savedLib) {
    library.value = JSON.parse(savedLib);
    if (library.value.도서관명) {
      fetchKakaoDetail(library.value.도서관명);
      await fetchNaruInfo();
    }
  }
  if (savedCoords) {
    userCoords.value = JSON.parse(savedCoords);
  }
});

// 네이버 지도 통합 아웃링크 길찾기 함수
const openKakaoMapRoute = async () => {
  if (!library.value) return;

  const destName = library.value.도서관명;
  const encodeDest = encodeURIComponent(destName);

  try {
    // 1. [목적지] 카카오 API를 통해 도서관의 "진짜" 좌표 획득
    const destRes = await axios.get(
      `http://localhost:8080/api/library/kakao?name=${encodeDest}`,
    );

    let destLat = null;
    let destLng = null;

    if (
      destRes.data &&
      destRes.data.documents &&
      destRes.data.documents.length > 0
    ) {
      destLat = destRes.data.documents[0].y; // 도서관 위도
      destLng = destRes.data.documents[0].x; // 도서관 경도
    }

    // 2. 내 현재 위치 좌표(출발지) 정보 확인
    const hasUserCoords =
      userCoords.value && userCoords.value.lat && userCoords.value.lng;

    if (hasUserCoords && destLat && destLng) {
      // 3. [출발지] 내 좌표를 카카오 API에 던져 실제 장소명(또는 주소명) 확보
      const userParam = `${userCoords.value.lat},${userCoords.value.lng}`;
      const startRes = await axios.get(
        `http://localhost:8080/api/library/kakao?name=${encodeURIComponent(userParam)}`,
      );

      let startLat = userCoords.value.lat; // 36.787631
      let startLng = userCoords.value.lng; // 127.115346
      let startName = '내 위치';

      if (
        startRes.data &&
        startRes.data.documents &&
        startRes.data.documents.length > 0
      ) {
        const startPlace = startRes.data.documents[0];
        // 카카오가 인증한 실제 건물명이나 행정구역 주소를 가져옵니다.
        startName =
          startPlace.place_name || startPlace.address_name || '내 위치';
        startLat = startPlace.y;
        startLng = startPlace.x;
      }

      const encodeStart = encodeURIComponent(startName);

      // 🔥 [조장님이 가져다주신 공식 사이트 표준 패턴 100% 적용]
      // 패턴: /link/from/출발명,위도,경도/to/도착명,위도,경도
      // 이렇게 정석 규격으로 콤마(,)와 슬래시(/)를 배치하면 카카오맵 웹서버 방화벽 프리패스입니다.
      // 출발지 칸 채우기 + 목적지 칸 채우기 + 지도 핀 꽂기 + 중간 시선 정렬까지 한 번에 끝납니다.
      const url = `https://map.kakao.com/link/from/${encodeStart},${startLat},${startLng}/to/${encodeDest},${destLat},${destLng}`;

      console.log('🎯 공식 패턴 적용 완료 URL:', url);
      window.open(url, '_blank');
    } else {
      // 좌표 수집 실패 시 안전한 방어막 링크
      window.open(`https://map.kakao.com/link/search/${encodeDest}`, '_blank');
    }
  } catch (error) {
    console.error('카카오 공식 길찾기 연동 실패:', error);
    window.open(`https://map.kakao.com/link/search/${encodeDest}`, '_blank');
  }
};

const formatUrl = (url) => (url?.startsWith('http') ? url : `http://${url}`);
</script>

<style scoped>
.detail-container {
  max-width: 600px;
  margin: 0 auto;
  padding: 20px;
  font-family: 'Pretendard', sans-serif;
}

/* 메인 카드 디자인 */
.info-card {
  background: #ffffff;
  border-radius: 20px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.05);
  padding: 25px;
  margin-bottom: 25px;
}

.back-btn {
  background: #f1f3f5;
  border: none;
  padding: 8px 16px;
  border-radius: 12px;
  cursor: pointer;
  font-size: 0.9rem;
  margin-bottom: 20px;
  color: #495057;
  transition: all 0.2s;
}
.back-btn:hover {
  background: #e9ecef;
}

.lib-name {
  font-size: 1.6rem;
  font-weight: 800;
  color: #212529;
  margin-bottom: 25px;
  letter-spacing: -0.5px;
}

/* 정보 그리드 레이아웃 */
.info-status-grid {
  display: grid;
  grid-template-columns: 1fr;
  gap: 15px;
  margin-bottom: 30px;
}

.status-item {
  display: flex;
  align-items: center;
  padding: 15px;
  background: #f8f9fa;
  border-radius: 15px;
}

.icon-circle {
  width: 45px;
  height: 45px;
  background: white;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 1.2rem;
  margin-right: 15px;
  box-shadow: 0 4px 10px rgba(0, 0, 0, 0.03);
}

.status-text {
  display: flex;
  flex-direction: column;
}
.status-label {
  font-size: 0.8rem;
  color: #868e96;
  margin-bottom: 2px;
}
.status-value {
  font-size: 1rem;
  color: #343a40;
  font-weight: 600;
}

/* 길찾기 섹션 디자인 추가 */
.route-section {
  background: #f8f9fa;
  padding: 20px;
  border-radius: 12px;
  margin-bottom: 20px;
  border: 1px solid #edf2f7;
}
.route-tip {
  font-size: 0.9rem;
  color: #666;
  margin-bottom: 15px;
}

.route-btn.transit-naver {
  background-color: #03c75a;
  width: 100%;
  padding: 12px;
  border: none;
  border-radius: 8px;
  font-weight: bold;
  cursor: pointer;
  transition: background 0.2s;
  color: white;
}
.route-btn.transit-naver:hover {
  background-color: #17b752;
}

/* 도서 검색 섹션 */
.book-search-section {
  background: white;
  border-radius: 20px;
  padding: 25px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.05);
}
.search-box {
  display: flex;
  gap: 10px;
  margin-top: 15px;
}
.search-input {
  flex: 1;
  padding: 10px;
  border: 1px solid #ddd;
  border-radius: 8px;
}
.search-confirm-btn {
  padding: 10px 20px;
  background: #333;
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
}
.internal-book-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15px 0;
  border-bottom: 1px solid #eee;
}
.loan-status {
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 0.8rem;
  background: #eee;
}
.loan-status.available {
  background: #e8f5e9;
  color: #2e7d32;
  font-weight: bold;
}
.more-btn-container {
  text-align: center;
  margin-top: 20px;
}
.more-btn {
  background: white;
  border: 1px solid #ccc;
  padding: 10px 20px;
  border-radius: 20px;
  cursor: pointer;
}
.no-result {
  text-align: center;
  color: #999;
  margin-top: 20px;
}
.kakaomap-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px; /* 아이콘과 글자 사이 간격 */

  /* 카카오 시그니처 컬러셋 */
  background-color: #fee500;
  color: #191919;

  /* 형태 정의 */
  padding: 12px 24px;
  font-size: 15px;
  font-weight: 600; /* 글자 두껍게 */
  border: none;
  border-radius: 30px; /* 요즘 유행하는 알약 모양 라운딩 */

  /* 마우스 반응형 애니메이션을 위한 설정 */
  cursor: pointer;
  box-shadow: 0 4px 12px rgba(254, 229, 0, 0.2);
  transition: all 0.2s ease-in-out;
}

/* 마우스를 올렸을 때 (Hover 효과) */
.kakaomap-btn:hover {
  background-color: #fad400; /* 살짝 어두워짐 */
  transform: translateY(-2px); /* 위로 부드럽게 슥 올라가는 효과 */
  box-shadow: 0 6px 20px rgba(254, 229, 0, 0.35); /* 그림자 진해짐 */
}

/* 클릭하는 순간 (Active 효과) */
.kakaomap-btn:active {
  transform: translateY(0); /* 다시 원래 위치로 내려옴 */
  box-shadow: 0 2px 8px rgba(254, 229, 0, 0.2);
}

/* 아이콘 둥실둥실 애니메이션 효과 (시연할 때 시선 강탈용) */
.btn-icon {
  font-size: 16px;
  display: inline-block;
  animation: bounce 2s infinite;
}

@keyframes bounce {
  0%,
  100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-3px);
  }
}
</style>
