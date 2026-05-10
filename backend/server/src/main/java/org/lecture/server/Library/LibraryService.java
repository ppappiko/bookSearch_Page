package org.lecture.server.Library;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import java.util.HashMap;
import java.util.Map;

@Service
public class LibraryService {

    @Value("${api.public.key}") private String publicKey; // 공공데이터포털 Decoding 인증키
    @Value("${api.kakao.key}") private String kakaoApiKey; // 카카오 REST API 키

    private final RestTemplate restTemplate = new RestTemplate();

    // 지역명 매핑 테이블
    private static final Map<String, String> REGION_NAME_MAP = new HashMap<>();
    static {
        REGION_NAME_MAP.put("서울", "서울특별시"); REGION_NAME_MAP.put("부산", "부산광역시");
        REGION_NAME_MAP.put("대구", "대구광역시"); REGION_NAME_MAP.put("인천", "인천광역시");
        REGION_NAME_MAP.put("광주", "광주광역시"); REGION_NAME_MAP.put("대전", "대전광역시");
        REGION_NAME_MAP.put("울산", "울산광역시"); REGION_NAME_MAP.put("세종", "세종특별자치시");
        REGION_NAME_MAP.put("경기", "경기도"); REGION_NAME_MAP.put("강원", "강원도");
        REGION_NAME_MAP.put("충북", "충청북도"); REGION_NAME_MAP.put("충남", "충청남도");
        REGION_NAME_MAP.put("전북", "전라북도"); REGION_NAME_MAP.put("전남", "전라남도");
        REGION_NAME_MAP.put("경북", "경상북도"); REGION_NAME_MAP.put("경남", "경상남도");
        REGION_NAME_MAP.put("제주", "제주특별자치도");
    }

    // [1] 도서관 목록 검색 (공공데이터포털 Odcloud API)
    public String getLibraryList(String region) {
        String fullRegionName = REGION_NAME_MAP.getOrDefault(region, region);

        // perPage를 넉넉히 주어 해당 지역 데이터가 포함되게 함
        String url = "https://api.odcloud.kr/api/15072611/v1/uddi:4e0d4d95-76e2-4a03-9886-ba11052ac3fb" +
                "?page=1" +
                "&perPage=1000" +
                "&serviceKey=" + publicKey;

        return restTemplate.getForObject(url, String.class);
    }

    // [2] 통합 도서 검색 (카카오 책 검색)
    public String searchBooks(String query) {
        String url = "https://dapi.kakao.com/v3/search/book?query=" + query;
        return callKakaoApi(url);
    }

    // [3] 좌표 -> 주소 변환 (카카오 로컬)
    public String getAddress(String lng, String lat) {
        String url = "https://dapi.kakao.com/v2/local/geo/coord2address.json?x=" + lng + "&y=" + lat;
        return callKakaoApi(url);
    }

    // [4] 추가된 부분: 도서관 이름으로 카카오 장소 검색 (전화번호, 링크 보완용)
    public String getLibraryDetailFromKakao(String libraryName) {
        // 도서관 이름으로 장소를 검색합니다.
        String url = "https://dapi.kakao.com/v2/local/search/keyword.json?query=" + libraryName;
        return callKakaoApi(url);
    }

    // 카카오 API 호출 공통 메서드
    private String callKakaoApi(String url) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "KakaoAK " + kakaoApiKey);
        HttpEntity<String> entity = new HttpEntity<>(headers);
        return restTemplate.exchange(url, HttpMethod.GET, entity, String.class).getBody();
    }
}