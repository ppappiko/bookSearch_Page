<template>
  <div id="map" style="width: 100%; height: 400px; border-radius: 10px"></div>
</template>

<script setup>
import { onMounted, watch } from 'vue';

const props = defineProps({
  // 도서관 리스트를 받아서 마커를 찍습니다.
  libraries: {
    type: Array,
    default: () => [],
  },
});

let map = null;

const initMap = () => {
  const container = document.getElementById('map');
  const options = {
    center: new kakao.maps.LatLng(37.5665, 126.978), // 기본 중심 (서울시청)
    level: 7, // 확대 레벨
  };
  map = new kakao.maps.Map(container, options);
};

// 데이터가 변경될 때마다 마커를 새로 찍습니다.
watch(
  () => props.libraries,
  (newLibs) => {
    if (!map || newLibs.length === 0) return;

    // 기존 마커 삭제 로직 등을 추가할 수 있습니다.
    newLibs.forEach((lib) => {
      const markerPosition = new kakao.maps.LatLng(lib.latitude, lib.longitude);
      const marker = new kakao.maps.Marker({
        position: markerPosition,
      });
      marker.setMap(map);

      // 지도의 중심을 첫 번째 도서관으로 이동
      if (newLibs.length > 0) {
        map.setCenter(
          new kakao.maps.LatLng(newLibs[0].latitude, newLibs[0].longitude),
        );
      }
    });
  },
  { deep: true },
);

onMounted(() => {
  // 카카오 객체가 로드될 때까지 기다린 후 실행
  if (window.kakao && window.kakao.maps) {
    initMap();
  } else {
    console.error('카카오맵 SDK가 로드되지 않았습니다.');
  }
});
</script>
