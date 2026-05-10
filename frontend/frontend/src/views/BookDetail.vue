<template>
  <div class="book-detail-container" v-if="book">
    <button @click="$router.back()">⬅ 뒤로 가기</button>

    <div class="book-header">
      <img :src="book.thumbnail" :alt="book.title" class="book-cover" />
      <div class="book-main-info">
        <h1>{{ book.title }}</h1>
        <p class="authors">저자: {{ book.authors.join(', ') }}</p>
        <p class="publisher">출판사: {{ book.publisher }}</p>
        <p class="price">가격: {{ book.price.toLocaleString() }}원</p>
        <p class="status">상태: {{ book.status }}</p>
      </div>
    </div>

    <hr />

    <div class="book-content">
      <h3>도서 소개</h3>
      <p class="contents">{{ book.contents }}...</p>
    </div>

    <div class="library-info">
      <h3>📍 소장 도서관 안내</h3>
      <p>현재 도서관 소장 정보 API를 연동 중입니다. (승인 대기 중)</p>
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

const fetchBookDetail = async () => {
  const isbn = route.params.isbn;
  try {
    // 백엔드의 카카오 책 검색 API를 활용 (ISBN으로 검색)
    const res = await axios.get(
      `http://localhost:8080/api/books?query=${isbn}`,
    );
    // 검색 결과 중 첫 번째 항목을 상세 정보로 사용
    if (res.data.documents && res.data.documents.length > 0) {
      book.value = res.data.documents[0];
    }
  } catch (error) {
    console.error('도서 상세 정보를 가져오는데 실패했습니다.', error);
  }
};

onMounted(() => {
  fetchBookDetail();
});
</script>

<style scoped>
.book-detail-container {
  max-width: 800px;
  margin: 0 auto;
  padding: 20px;
}
.book-header {
  display: flex;
  gap: 30px;
  margin-top: 20px;
}
.book-cover {
  width: 200px;
  box-shadow: 0 4px 8px rgba(0, 0, 0, 0.1);
}
.book-main-info h1 {
  margin-top: 0;
  font-size: 1.8rem;
}
.contents {
  line-height: 1.6;
  color: #444;
}
.loading {
  text-align: center;
  padding: 50px;
}
button {
  padding: 8px 16px;
  cursor: pointer;
}
</style>
