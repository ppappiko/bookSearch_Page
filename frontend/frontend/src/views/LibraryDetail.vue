<template>
  <div class="detail-container" v-if="library">
    <div class="info-card">
      <button @click="$router.back()">⬅ 뒤로 가기</button>
      <div class="link-section">
        <h3>🔗 관련 링크</h3>
        <div class="link-grid">
          <div class="link-item" v-if="library.홈페이지주소">
            <span class="label">공식 홈페이지</span>
            <a
              :href="formatUrl(library.홈페이지주소)"
              target="_blank"
              class="visit-btn"
            >
              홈페이지 방문하기 🌐
            </a>
          </div>

          <div class="link-item" v-if="kakaoInfo?.place_url">
            <span class="label">카카오맵 상세 정보</span>
            <a
              :href="kakaoInfo.place_url"
              target="_blank"
              class="visit-btn kakao-btn"
            >
              카카오맵에서 보기 🗺️
            </a>
          </div>

          <p
            v-if="!library.홈페이지주소 && !kakaoInfo?.place_url"
            class="no-data"
          >
            제공된 홈페이지 정보가 없습니다.
          </p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { useRoute } from 'vue-router';
import axios from 'axios';

const route = useRoute();
const library = ref(null);
const kakaoInfo = ref(null);

const fetchKakaoDetail = async (libName) => {
  try {
    // 백엔드 컨트롤러에 생성한 /api/library/kakao 엔드포인트 호출
    const res = await axios.get(
      `http://localhost:8080/api/library/kakao?name=${libName}`,
    );

    if (res.data.documents && res.data.documents.length > 0) {
      // 검색 결과 중 가장 유사도가 높은 첫 번째 데이터 저장
      kakaoInfo.value = res.data.documents[0];
      console.log('카카오 상세 정보 로드 성공:', kakaoInfo.value);
    }
  } catch (e) {
    console.error('카카오 상세 정보 로드 실패:', e);
  }
};

onMounted(() => {
  // 메인 페이지에서 넘겨준 도서관 데이터를 로컬스토리지나 상태 관리에서 가져옵니다.
  // 여기서는 간단하게 메인에서 세션스토리지에 저장했다고 가정합니다.
  const data = sessionStorage.getItem('selectedLibrary');
  if (data) {
    library.value = JSON.parse(data); // 공공데이터의 도서관명으로 카카오 추가 정보 조회 시작
    if (library.value.도서관명) {
      fetchKakaoDetail(library.value.도서관명);
    }
  }
});

const formatUrl = (url) => {
  if (!url) return '#';
  return url.startsWith('http') ? url : `http://${url}`;
};
</script>

<style scoped>
.detail-container {
  max-width: 600px;
  margin: 0 auto;
  padding: 20px;
}
.header {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 30px;
}
.back-btn {
  background: none;
  border: 1px solid #ddd;
  padding: 8px 15px;
  border-radius: 20px;
  cursor: pointer;
}
.info-card {
  background: white;
  border-radius: 15px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  padding: 30px;
}
.badge {
  display: inline-block;
  background: #e3f2fd;
  color: #1976d2;
  padding: 4px 12px;
  border-radius: 5px;
  font-size: 0.8rem;
  font-weight: bold;
  margin-bottom: 10px;
}
.lib-name {
  font-size: 1.8rem;
  margin-bottom: 25px;
  color: #333;
}
.info-grid {
  display: flex;
  flex-direction: column;
  gap: 20px;
}
.info-item {
  display: flex;
  flex-direction: column;
  gap: 5px;
}
.label {
  font-size: 0.9rem;
  color: #888;
}
.value {
  font-size: 1.1rem;
  color: #333;
  line-height: 1.5;
}
.map-placeholder {
  width: 100%;
  height: 200px;
  background: #f5f5f5;
  margin-top: 30px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #aaa;
}
.link-section {
  margin-top: 30px;
  padding-top: 20px;
  border-top: 1px dashed #eee;
}

.link-section h3 {
  font-size: 1.1rem;
  margin-bottom: 15px;
  color: #444;
}

.link-grid {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.link-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 15px;
  background-color: #f8f9fa;
  border-radius: 10px;
}

.visit-btn {
  text-decoration: none;
  background-color: #4a90e2;
  color: white;
  padding: 8px 16px;
  border-radius: 8px;
  font-size: 0.9rem;
  transition: background 0.2s;
}

.visit-btn:hover {
  background-color: #357abd;
}

.kakao-btn {
  background-color: #fee500;
  color: #191919;
}

.kakao-btn:hover {
  background-color: #e6ce00;
}

.no-data {
  color: #999;
  font-size: 0.9rem;
}
.button {
  padding: 8px 16px;
  cursor: pointer;
}
</style>
