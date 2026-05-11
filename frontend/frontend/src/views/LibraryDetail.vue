<template>
  <div class="detail-container" v-if="library">
    <div class="info-card" v-if="library">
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
            <span class="status-value">{{
              naruLibInfo?.closed || library.휴관일 || '정보 없음'
            }}</span>
          </div>
        </div>

        <div class="status-item">
          <div class="icon-circle">📞</div>
          <div class="status-text">
            <span class="status-label">전화번호</span>
            <span class="status-value">{{
              kakaoInfo?.phone ||
              naruLibInfo?.tel ||
              library.전화번호 ||
              '정보 없음'
            }}</span>
          </div>
        </div>
      </div>

      <div class="link-section">
        <h3 class="section-title">🔗 관련 링크</h3>
        <div class="link-buttons">
          <a
            v-if="library.홈페이지주소"
            :href="formatUrl(library.홈페이지주소)"
            target="_blank"
            class="action-link-btn official"
          >
            공식 홈페이지 방문
          </a>
          <a
            v-if="kakaoInfo?.place_url"
            :href="kakaoInfo.place_url"
            target="_blank"
            class="action-link-btn kakao"
          >
            카카오맵 상세 정보 🗺️
          </a>
        </div>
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
const naruLibInfo = ref(null); // 정보나루 도서관 상세정보
const inLibraryQuery = ref('');
const internalBooks = ref([]);
const visibleCount = ref(5); // 더보기 개수 제어
const hasSearched = ref(false); // 검색 여부 확인
const targetLibCode = ref(''); // 정보나루용 도서관 코드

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
      `http://localhost:8080/api/library/kakao?name=${libName}`,
    );
    if (res.data.documents?.length > 0) kakaoInfo.value = res.data.documents[0];
  } catch (e) {
    console.error('카카오 로드 실패', e);
  }
};

// 2. 정보나루 도서관 코드 및 상세정보 가져오기
const fetchNaruInfo = async () => {
  try {
    // [수정] library.value가 없거나 주소가 없을 경우를 대비한 방어 로직
    if (!library.value || !library.value.주소) {
      console.warn('도서관 주소 정보가 없습니다. 세션 데이터를 재확인합니다.');
      const data = sessionStorage.getItem('selectedLibrary');
      if (data) {
        library.value = JSON.parse(data);
      } else {
        return; // 데이터가 아예 없으면 중단
      }
    }

    // [수정] 주소에서 첫 번째 단어(충남, 서울 등)를 안전하게 추출
    const fullAddress = library.value.주소 || '';
    const province = fullAddress.split(' ')[0] || '충남';

    const areaCode = areaCodeMap[province] || '34'; // 매핑 실패 시 기본값 충남(34)
    const libName = library.value.도서관명;

    console.log(`정보나루 검색 시도: ${province}(${areaCode}), ${libName}`);

    const res = await axios.get(`http://localhost:8080/api/library/find-code`, {
      params: { areaCode, name: libName },
    });

    if (res.data.response && res.data.response.libs?.length > 0) {
      const libData = res.data.response.libs[0].lib;
      naruLibInfo.value = libData;
      targetLibCode.value = libData.libCode;
      console.log('정보나루 코드 매칭 성공:', targetLibCode.value);
    } else {
      console.warn('정보나루에서 해당 도서관 코드를 찾을 수 없습니다.');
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
  visibleCount.value = 5; // 검색할 때마다 개수 초기화
  try {
    const res = await axios.get(`http://localhost:8080/api/library/books`, {
      params: { libCode: targetLibCode.value, keyword: inLibraryQuery.value },
    });

    // [중요] 정보나루 응답 데이터 확인
    const docs = res.data.response.docs || [];

    // 데이터 가공: loanable 값이 "Yes", "Y", "대출가능" 등 어떻게 오는지 콘솔로 먼저 확인하세요.
    console.log('검색된 첫번째 도서 데이터:', docs[0]?.doc);
    internalBooks.value = res.data.response.docs || [];
    hasSearched.value = true;
  } catch (e) {
    console.error('소장 도서 검색 실패', e);
  }
};

onMounted(async () => {
  const data = sessionStorage.getItem('selectedLibrary');
  if (data) {
    library.value = JSON.parse(data);
    // 1. 카카오 상세 정보 가져오기
    if (library.value.도서관명) {
      fetchKakaoDetail(library.value.도서관명);
      // 2. 주소 정보가 확실히 세팅된 후 정보나루 정보 가져오기
      await fetchNaruInfo();
    }
  }
});

const formatUrl = (url) => (url?.startsWith('http') ? url : `http://${url}`);
</script>

<style scoped>
/* 기존 스타일 유지하며 아래 내용 추가 */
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
  transition: transform 0.2s;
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

/* 링크 섹션 디자인 */
.link-section {
  border-top: 1px solid #f1f3f5;
  padding-top: 20px;
}

.section-title {
  font-size: 1.1rem;
  color: #495057;
  margin-bottom: 15px;
}
.link-buttons {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.action-link-btn {
  flex: 1;
  text-align: center;
  text-decoration: none;
  padding: 12px;
  border-radius: 12px;
  font-size: 0.9rem;
  font-weight: 600;
  transition: opacity 0.2s;
}

.action-link-btn.official {
  background: #4a90e2;
  color: white;
}
.action-link-btn.kakao {
  background: #fee500;
  color: #191919;
}
.action-link-btn:hover {
  opacity: 0.85;
}

/* 도서 검색 섹션 간략화 */
.book-search-section {
  background: white;
  border-radius: 20px;
  padding: 25px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.05);
}
</style>
