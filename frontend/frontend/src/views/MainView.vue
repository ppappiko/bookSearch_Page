<template>
  <div class="main-app">
    <h1>📚 도서관 & 도서 통합 검색</h1>

    <section class="section">
      <h2>📍 내 주변 도서관 ({{ currentRegion }} {{ currentCity }})</h2>
      <button @click="getMyLocation" class="loc-btn">현재 위치로 찾기</button>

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

const libraries = ref([]);
const books = ref([]);
const bookQuery = ref('');
const currentRegion = ref('위치 파악 중...');
const currentCity = ref(''); // '천안시', '강서구' 등 저장
const router = useRouter();

// 화면에 노출할 도서관 개수 상태
const visibleCount = ref(5);

// [기능] 내 위치 가져오기 및 주소 변환
const getMyLocation = () => {
  visibleCount.value = 5;
  navigator.geolocation.getCurrentPosition(async (pos) => {
    const { longitude, latitude } = pos.coords;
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
    const allData = res.data.data || [];

    // [중요] 데이터가 실제로 어떻게 생겼는지 콘솔에서 확인합니다.
    if (allData.length > 0) {
      console.log('데이터 1개 샘플:', allData[0]);
      console.log('데이터 전체 개수:', allData.length);
    } else {
      console.error('백엔드에서 가져온 데이터가 아예 비어있습니다.');
    }

    // [개선된 필터링] 필드명에 상관없이 모든 텍스트에서 지역명을 찾습니다.
    const provinceSearch = r1 === '충남' ? '충청남도' : r1;
    const citySearch = r2 ? r2.split(' ')[0] : '';

    let filtered = allData.filter((lib) => {
      // lib 객체의 모든 값을 문자열로 합쳐서 검색 (필드명 몰라도 검색 가능)
      const allValues = JSON.stringify(lib);
      return allValues.includes(provinceSearch) || allValues.includes('충남');
    });

    // 시/군 단위로 한 번 더 필터링
    if (citySearch && filtered.length > 0) {
      const cityFiltered = filtered.filter((lib) =>
        JSON.stringify(lib).includes(citySearch),
      );
      if (cityFiltered.length > 0) filtered = cityFiltered;
    }

    libraries.value = filtered;
    console.log(`최종 필터링 결과: ${libraries.value.length}건`);
  } catch (e) {
    console.error('데이터 로딩 중 오류:', e);
  }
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
// 도서관 상세 페이지
const goToDetail = (lib) => {
  // 데이터를 세션스토리지에 잠시 저장 (상세 페이지에서 꺼내 쓰기 위함)
  sessionStorage.setItem('selectedLibrary', JSON.stringify(lib));
  // 상세 페이지로 이동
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
</style>
