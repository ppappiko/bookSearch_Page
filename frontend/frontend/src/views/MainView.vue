<template>
  <div class="main-app">
    <h1>📚 도서관 & 도서 통합 검색</h1>

    <div class="global-search-container">
      <div class="search-bar">
        <span class="search-icon">🔍</span>
        <input
          v-model="globalSearchQuery"
          @keyup.enter="onGlobalSearch"
          placeholder="지역명이나 도서관 이름을 입력하세요 (예: 강남구, 두정도서관)"
        />
        <button @click="onGlobalSearch">검색</button>
      </div>
    </div>
    <section class="section">
      <div class="location-header">
        <h2>
          📍 {{ isSearching ? '검색 결과' : '내 주변 도서관' }} ({{
            displayRegion
          }})
        </h2>
        <button v-if="isSearching" @click="resetLocation" class="reset-btn">
          내 주변 다시 찾기
        </button>
      </div>

      <button v-if="!isSearching" @click="getMyLocation" class="loc-btn">
        현재 위치로 찾기
      </button>

      <div class="list-container">
        <div
          v-for="lib in libraries.slice(0, visibleCount)"
          :key="lib.도서관명"
          class="card"
          @click="goToDetail(lib)"
          style="cursor: pointer"
        >
          <h3>{{ lib.도서관명 }}</h3>
          <p>{{ lib.주소 || lib.도로명주소 }}</p>
          <small v-if="lib.전화번호">📞 {{ lib.전화번호 }}</small>
        </div>

        <p v-if="libraries.length === 0">도서관 정보가 없습니다.</p>

        <div v-if="libraries.length > visibleCount" class="more-btn-container">
          <button @click="loadMore" class="more-btn">
            더보기 ({{ visibleCount }}/{{ libraries.length }})
          </button>
        </div>
      </div>
      <h2>📖 도서 통합 검색</h2>
      <div class="search-box">
        <input
          v-model="bookQuery"
          @keyup.enter="onSearchBooks"
          placeholder="검색할 책 제목이나 저자를 입력하세요"
          class="search-input"
        />
        <button @click="onSearchBooks" class="search-btn">검색</button>
      </div>
      <div class="book-list-container">
        <div
          v-for="book in books"
          :key="book.isbn"
          class="book-card"
          @click="goToBookDetail(book)"
        >
          <img :src="book.thumbnail || '/no-image.png'" class="book-thumb" />
          <div class="book-info">
            <h4 class="book-title">{{ book.title }}</h4>
            <p class="book-authors">
              {{ book.authors.join(', ') }} | {{ book.publisher }}
            </p>
            <p class="book-price" v-if="book.price">
              {{ book.price.toLocaleString() }}원
            </p>
          </div>
        </div>
        <p v-if="books.length === 0 && bookQuery !== ''" class="no-result">
          검색 결과가 없습니다.
        </p>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import axios from 'axios';
import { useRouter } from 'vue-router';

const userCoords = ref({ lat: null, lng: null });

const globalSearchQuery = ref('');
const libraries = ref([]);
const isSearching = ref(false); // 검색 상태인지 확인
const books = ref([]);
const bookQuery = ref('');
const currentRegion = ref('위치 파악 중...');
const currentCity = ref(''); // '천안시', '강서구' 등 저장
const router = useRouter();
const displayRegion = ref(''); // 현재 보여지는 지역 텍스트

// 화면에 노출할 도서관 개수 상태
const visibleCount = ref(5);

const areaCodeMap = {
  서울: '11',
  서울특별시: '11',
  부산: '21',
  부산광역시: '21',
  대구: '22',
  대구광역시: '22',
  인천: '23',
  인천광역시: '23',
  광주: '24',
  광주광역시: '24',
  대전: '25',
  대전광역시: '25',
  울산: '26',
  울산광역시: '26',
  세종: '29',
  세종특별자치시: '29',
  경기: '31',
  경기도: '31',
  강원: '32',
  강원도: '32',
  충북: '33',
  충청북도: '33',
  충남: '34',
  충청남도: '34',
  전북: '35',
  전라북도: '35',
  전남: '36',
  전라남도: '36',
  경북: '37',
  경상북도: '37',
  경남: '38',
  경상남도: '38',
  제주: '39',
  제주특별자치도: '39',
};

// [기능] 내 위치 가져오기 및 주소 변환
const getMyLocation = () => {
  visibleCount.value = 5;
  // 1. 현재 위치 찾기를 누르면 검색 상태를 해제합니다.
  isSearching.value = false;
  navigator.geolocation.getCurrentPosition(async (pos) => {
    const { longitude, latitude } = pos.coords;

    // ⭐ 현재 좌표 저장
    userCoords.value = { lat: latitude, lng: longitude };

    try {
      // 1. 백엔드 호출 (카카오 주소 변환)
      const res = await axios.get(
        `http://localhost:8080/api/location?lng=${longitude}&lat=${latitude}`,
      );
      const addrInfo = res.data.documents[0].address;

      const region1 = addrInfo.region_1depth_name; // 예: 충남
      const region2 = addrInfo.region_2depth_name; // 예: 천안시 서북구 또는 천안시

      currentRegion.value = region1;
      currentCity.value = region2; // 상세 구역 저장

      // ✨ 추가: 현재 위치를 상단 헤더에 표시
      displayRegion.value = `${region1} ${region2}`;

      // 2. 도서관 목록 가져오기 및 필터링 실행
      fetchLibraries(region1, region2);
    } catch (e) {
      console.error('위치 정보 획득 실패', e);
      fetchLibraries('서울특별시', '');
    }
  });
};

// [기능] 도서관 목록 가져오기
const fetchLibraries = async (r1, r2) => {
  try {
    const res = await axios.get(
      `http://localhost:8080/api/libraries?region=${r1}`,
    );
    // 백엔드 응답 구조에 따라 유연하게 대처
    const allData = res.data.data || res.data || [];

    // [개선된 필터링]
    const provinceSearch = r1.substring(0, 2); // '충청남도' -> '충남'
    const citySearch = r2 ? r2.split(' ')[0] : '';

    libraries.value = allData.filter((lib) => {
      // 로그에서 확인한 필드명인 '행정구역', '시군구'를 활용
      const region = String(lib.행정구역 || '');
      const city = String(lib.시군구 || '');
      const name = String(lib.도서관명 || '');

      const matchProvince =
        region.includes(provinceSearch) ||
        provinceSearch.includes(region.substring(0, 2));
      const matchCity = city.includes(citySearch) || citySearch.includes(city);

      return matchProvince && matchCity;
    });

    console.log(`내 주변 필터링 결과: ${libraries.value.length}건`);
  } catch (e) {
    console.error('데이터 로딩 중 오류:', e);
  }
};

// [기능] 전국 도서관 검색 실행
const onGlobalSearch = async () => {
  if (!globalSearchQuery.value.trim()) return;

  visibleCount.value = 5;
  isSearching.value = true;
  displayRegion.value = globalSearchQuery.value;

  try {
    const res = await axios.get(
      `http://localhost:8080/api/libraries/search?keyword=${globalSearchQuery.value}`,
    );

    // [수정] 백엔드에서 ResponseEntity<List>로 보내면 res.data가 바로 배열입니다.
    // 만약 기존처럼 .data.data 구조가 아니라면 아래처럼 수정해야 합니다.
    const resultData = res.data.data || res.data;
    libraries.value = Array.isArray(resultData) ? resultData : [];

    console.log(`검색된 도서관 수: ${libraries.value.length}건`);
  } catch (e) {
    console.error('도서관 검색 실패', e);
    libraries.value = [];
  }
};

// [기능] 검색 초기화 및 내 위치로 복귀
const resetLocation = () => {
  isSearching.value = false;
  globalSearchQuery.value = '';
  getMyLocation(); // 다시 현재 위치 기반으로 로드
};

// [기능] 더보기 버튼 클릭 시 5개씩 추가
const loadMore = () => {
  visibleCount.value += 5;
};

// [기능] 책 검색
// [기능] 카카오 도서 검색 호출
const onSearchBooks = async () => {
  if (!bookQuery.value.trim()) {
    alert('검색어를 입력해주세요.');
    return;
  }

  try {
    const res = await axios.get(
      `http://localhost:8080/api/books?query=${bookQuery.value}`,
    );
    // 카카오 책 검색 결과는 documents 배열에 들어있습니다.
    books.value = res.data.documents || [];
  } catch (e) {
    console.error('도서 검색 실패:', e);
    alert('도서 검색 중 오류가 발생했습니다.');
  }
};
// [기능] 도서관 상세 페이지 이동
const goToDetail = (lib) => {
  // 1. 도서관 정보 저장
  sessionStorage.setItem('selectedLibrary', JSON.stringify(lib));

  // 2. ⭐ 출발지(내 현재 위치) 정보도 세션에 함께 저장합니다.
  if (userCoords.value.lat && userCoords.value.lng) {
    sessionStorage.setItem('userCoords', JSON.stringify(userCoords.value));
  }

  router.push({ name: 'LibraryDetail', params: { name: lib.도서관명 } });
};

// [기능] 책 상세 페이지로 이동
const goToBookDetail = (book) => {
  // 책 정보도 도서관과 마찬가지로 세션에 저장해두면 상세페이지 로딩이 빠릅니다.
  sessionStorage.setItem('selectedBook', JSON.stringify(book));
  // ISBN을 파라미터로 넘겨 상세 페이지 이동
  router.push({
    name: 'BookDetail',
    params: { isbn: book.isbn.split(' ')[0] },
  });
};

onMounted(() => {
  getMyLocation();
});
</script>

<style scoped>
.main-app {
  padding: 20px;
  max-width: 800px;
  margin: 0 auto;
}
.section {
  margin-bottom: 40px;
}
.loc-btn {
  margin-bottom: 15px;
  background-color: #4a90e2;
  color: white;
  border: none;
  padding: 10px 15px;
  border-radius: 5px;
}
.card {
  border: 1px solid #ddd;
  padding: 15px;
  margin: 10px 0;
  border-radius: 8px;
}
.more-btn-container {
  text-align: center;
  margin-top: 20px;
}
.more-btn {
  background: none;
  border: 1px solid #ddd;
  padding: 10px 30px;
  border-radius: 20px;
  cursor: pointer;
  color: #666;
}
.more-btn:hover {
  background-color: #f9f9f9;
}
.book-card {
  display: flex;
  gap: 15px;
}
.book-card img {
  width: 80px;
}
.input {
  padding: 8px;
  width: 250px;
}
.button {
  padding: 8px 15px;
  cursor: pointer;
}
.divider {
  margin: 40px 0;
  border: 0;
  border-top: 1px solid #eee;
}
.search-box {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
}
.search-input {
  flex: 1;
  padding: 12px;
  border: 1px solid #ddd;
  border-radius: 8px;
  font-size: 1rem;
}
.search-btn {
  padding: 0 20px;
  background-color: #333;
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
}

.book-list-container {
  display: flex;
  flex-direction: column;
  gap: 15px;
}
.book-card {
  display: flex;
  gap: 15px;
  padding: 15px;
  border: 1px solid #f0f0f0;
  border-radius: 10px;
  cursor: pointer;
  transition: transform 0.2s;
}
.book-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 4px 10px rgba(0, 0, 0, 0.05);
}
.book-thumb {
  width: 80px;
  height: 110px;
  object-fit: cover;
  border-radius: 4px;
  box-shadow: 2px 2px 5px rgba(0, 0, 0, 0.1);
}
.book-info {
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.book-title {
  margin: 0 0 5px 0;
  font-size: 1.1rem;
  color: #222;
}
.book-authors {
  margin: 0 0 5px 0;
  font-size: 0.9rem;
  color: #666;
}
.book-price {
  font-weight: bold;
  color: #e67e22;
}
.no-result {
  text-align: center;
  color: #999;
  margin-top: 20px;
}
.global-search-container {
  margin: 20px 0 30px 0;
}

.search-bar {
  display: flex;
  align-items: center;
  background: #f8f9fa;
  padding: 5px 15px;
  border-radius: 15px;
  border: 2px solid #e9ecef;
  transition: all 0.2s;
}

.search-bar:focus-within {
  border-color: #4a90e2;
  background: white;
  box-shadow: 0 4px 12px rgba(74, 144, 226, 0.1);
}

.search-bar input {
  flex: 1;
  border: none;
  background: transparent;
  padding: 12px;
  font-size: 1rem;
  outline: none;
}

.search-bar button {
  background: #333;
  color: white;
  border: none;
  padding: 8px 20px;
  border-radius: 10px;
  cursor: pointer;
  font-weight: 600;
}

.location-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.reset-btn {
  background: none;
  border: 1px solid #dee2e6;
  padding: 5px 12px;
  border-radius: 8px;
  font-size: 0.8rem;
  cursor: pointer;
}
</style>
