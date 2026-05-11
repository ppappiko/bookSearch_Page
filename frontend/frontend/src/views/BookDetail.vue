<template>
  <div class="book-detail-container" v-if="book">
    <button @click="$router.back()" class="back-btn">⬅ 뒤로 가기</button>

    <div class="book-header">
      <img
        :src="book.thumbnail || '기본이미지주소'"
        :alt="book.title"
        class="book-cover"
      />
      <div class="book-main-info">
        <span class="category-badge">{{ book.publisher }}</span>
        <h1>{{ book.title }}</h1>
        <p class="authors">✍️ 저자: {{ book.authors.join(', ') }}</p>
        <p class="price">💰 가격: {{ book.price.toLocaleString() }}원</p>
        <p class="status">📄 상태: {{ book.status || '정보 없음' }}</p>
      </div>
    </div>

    <div class="book-content card">
      <h3>📖 도서 소개</h3>
      <p class="contents">{{ book.contents || '소개 정보가 없습니다.' }}</p>
    </div>

    <div class="library-section">
      <h3>📍 내 주변 소장 정보 (충남 지역)</h3>

      <div v-if="holdingLibraries.length > 0" class="lib-grid">
        <div
          v-for="(item, index) in holdingLibraries"
          :key="index"
          class="lib-card"
        >
          <template v-if="item.lib">
            <div class="lib-info">
              <strong>{{ item.lib.libName }}</strong>
              <p>{{ item.lib.address }}</p>
            </div>
            <div class="status-zone">
              <span
                :class="[
                  'badge',
                  item.lib.loanAvailable === 'Y' ? 'available' : 'busy',
                ]"
              >
                {{ item.lib.loanAvailable === 'Y' ? '대출가능' : '대출중' }}
              </span>
              <button @click="openMap(item.lib.libName)" class="map-btn">
                지도
              </button>
            </div>
          </template>

          <template v-else-if="item.region">
            <div class="lib-info">
              <strong>{{ item.region.name }}</strong>
              <p>이 지역 인기 대출 순위: {{ item.region.ranking }}위</p>
            </div>
            <div class="status-zone">
              <span class="badge available">소장중</span>
            </div>
          </template>
        </div>
      </div>

      <div v-else class="no-data">
        현재 선택하신 지역 도서관에는 소장 정보가 없습니다.
      </div>
    </div>
  </div>
  <div v-else class="loading">도서 정보를 불러오는 중입니다...</div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { useRoute } from 'vue-router';
import axios from 'axios';

const route = useRoute();
const book = ref(null);
const holdingLibraries = ref([]);

// 1. 정보나루 API 호출 함수 (srchDtlList 기반)
const fetchHoldings = async (isbn13) => {
  try {
    const res = await axios.get(`http://localhost:8080/api/book/holdings`, {
      params: {
        isbn: isbn13,
        areaCode: '34', // 충남 코드
      },
    });

    console.log('새 API로 받아온 데이터:', res.data);

    // libSrchByBook API는 응답 구조가 response.libs로 들어옵니다.
    if (res.data.response && res.data.response.libs) {
      holdingLibraries.value = res.data.response.libs;
    } else {
      holdingLibraries.value = [];
    }
  } catch (e) {
    console.error('소장 정보 로드 실패:', e);
  }
};

// 2. 도서 상세 정보 가져오기 (API 검색)
const fetchBookDetail = async (isbn) => {
  try {
    const res = await axios.get(
      `http://localhost:8080/api/books?query=${isbn}`,
    );
    if (res.data.documents?.length > 0) {
      book.value = res.data.documents[0];
    }
  } catch (error) {
    console.error('상세 정보 로드 실패:', error);
  }
};

// 3. 지도 보기 버튼 클릭 시
const openMap = (libName) => {
  window.open(
    `https://map.kakao.com/?q=${encodeURIComponent(libName)}`,
    '_blank',
  );
};

// BookDetail.vue의 onMounted 내부 로직 수정
onMounted(async () => {
  const data = sessionStorage.getItem('selectedBook');
  if (data) {
    const sessionBook = JSON.parse(data);
    book.value = sessionBook;

    const isbnList = sessionBook.isbn.split(' ');
    let cleanIsbn = isbnList.find((num) => num.length === 13) || isbnList[0];
    cleanIsbn = cleanIsbn.replace(/[^0-9]/g, '');

    if (cleanIsbn) {
      fetchHoldings(cleanIsbn);
    }
  }
});
</script>

<style scoped>
.book-detail-container {
  max-width: 700px;
  margin: 0 auto;
  padding: 20px;
}
.card {
  background: white;
  border-radius: 15px;
  padding: 20px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  margin-top: 20px;
}

.book-header {
  display: flex;
  gap: 20px;
  margin-bottom: 20px;
}
.book-cover {
  width: 160px;
  border-radius: 8px;
  object-fit: cover;
}
.category-badge {
  background: #e3f2fd;
  color: #1976d2;
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 0.8rem;
  font-weight: bold;
}

.lib-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 15px;
}
.lib-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px;
  background: #f8f9fa;
  border-radius: 10px;
}
.lib-name {
  display: block;
  font-weight: bold;
  color: #333;
}
.lib-address {
  font-size: 0.85rem;
  color: #666;
}
.map-btn {
  background: #fee500;
  border: none;
  padding: 6px 12px;
  border-radius: 6px;
  font-size: 0.8rem;
  cursor: pointer;
}
.no-holdings {
  text-align: center;
  color: #999;
  padding: 20px;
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
.lib-card {
  display: flex;
  justify-content: space-between;
  padding: 15px;
  border-bottom: 1px solid #eee;
}
.badge {
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: bold;
}
.available {
  background-color: #e6fffa;
  color: #38b2ac;
}
.busy {
  background-color: #fff5f5;
  color: #e53e3e;
}
.map-btn {
  margin-left: 10px;
  cursor: pointer;
}
</style>
