package org.lecture.server.Library;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class LibraryService {

    @Value("${api.public.key}") private String publicKey; // 공공데이터포털 Decoding 인증키
    @Value("${api.kakao.key}") private String kakaoApiKey; // 카카오 REST API 키
    @Value("${api.naru.key}") private String naruApiKey; // 정보나루 API 키 추가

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

    // [2] 새 메서드: 사용자가 "수원"처럼 특정 키워드로 검색할 때만 사용
    public List<Map<String, Object>> getFilteredLibraryList(String keyword) {
        String url = "https://api.odcloud.kr/api/15072611/v1/uddi:4e0d4d95-76e2-4a03-9886-ba11052ac3fb" +
                "?page=1" +
                "&perPage=1000" +
                "&serviceKey=" + publicKey;

        try {
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            List<Map<String, Object>> allData = (List<Map<String, Object>>) response.get("data");

            // 👇 여기에 넣으세요!
            System.out.println("========= 데이터 확인 로그 =========");
            System.out.println("전체 데이터 개수: " + (allData != null ? allData.size() : 0));
            if (allData != null && !allData.isEmpty()) {
                System.out.println("첫 번째 데이터 샘플: " + allData.get(0));
            }
            System.out.println("==================================");

            if (allData == null) return List.of();

            String searchKey = keyword.trim();

            List<Map<String, Object>> filteredList = allData.stream()
                    .filter(lib -> {
                        String region = String.valueOf(lib.getOrDefault("행정구역", ""));
                        String district = String.valueOf(lib.getOrDefault("시군구", ""));
                        String name = String.valueOf(lib.getOrDefault("도서관명", ""));
                        return region.contains(keyword) || district.contains(keyword) || name.contains(keyword);
                    })
                    .collect(Collectors.toList());

// 👇 이 로그를 추가해서 실제 결과가 몇 개인지 보세요!
            System.out.println("검색어 [" + keyword + "] 필터링 결과 개수: " + filteredList.size());

            return filteredList;

        } catch (Exception e) {
            System.err.println("검색 필터링 중 오류 발생: " + e.getMessage());
            return List.of();
        }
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

    // [기능 5] 정보나루 API: 특정 도서관 내 도서 검색
    public String searchBooksInLibrary(String libCode, String bookKeyword) {
        // 정보나루의 '도서관 소장 도서 검색' API 활용
        String url = "http://data4library.kr/api/srchBooks" +
                "?authKey=" + naruApiKey +
                "&libCode=" + libCode +
                "&title=" + bookKeyword +
                "&format=json";

        System.out.println("정보나루 API 호출 URL: " + url);
        return restTemplate.getForObject(url, String.class);
    }
    public String getLibraryInfoFromNaru(String libCode) {
        String url = "http://data4library.kr/api/libSrch" +
                "?authKey=" + naruApiKey +
                "&libCode=" + libCode +
                "&format=json";
        return restTemplate.getForObject(url, String.class);
    }

    // [기능 추가] 도서관 명칭과 지역코드로 정보나루 전용 libCode 찾기
    public String findLibCode(String areaCode, String libName) {
        // 정보나루 도서관 전체 목록 조회 API (libSrch) 활용
        String url = "http://data4library.kr/api/libSrch" +
                "?authKey=" + naruApiKey +   // 정보나루 인증키
                "&areaCode=" + areaCode +    // 지역 코드 (예: 34)
                "&libName=" + libName +      // 도서관 이름 (예: 천안쌍용도서관)
                "&format=json";              // 응답 형식

        try {
            System.out.println("정보나루 코드 찾기 요청 URL: " + url);
            return restTemplate.getForObject(url, String.class);
        } catch (Exception e) {
            System.err.println("정보나루 코드 조회 중 오류 발생: " + e.getMessage());
            return "{\"response\": {\"libs\": []}}"; // 에러 발생 시 빈 결과 반환
        }
    }

    // 특정 도서관의 특정 도서 실시간 대출 가능 여부 확인
    public String checkLoanStatus(String libCode, String isbn) {
        String url = "http://data4library.kr/api/bookExist" +
                "?authKey=" + naruApiKey +
                "&libCode=" + libCode +
                "&isbn13=" + isbn +
                "&format=json";
        return restTemplate.getForObject(url, String.class);
    }

    public String getLibraryHoldings(String isbn13, String areaCode) {
        // [변경] srchDtlList 대신 libSrchByBook API 사용
        String url = "http://data4library.kr/api/libSrchByBook" +
                "?authKey=" + naruApiKey +
                "&isbn=" + isbn13 +
                "&region=" + areaCode +
                "&format=json";

        // 이 API는 응답에 'libs' 필드를 포함하여 개별 도서관 목록을 줍니다.
        return restTemplate.getForObject(url, String.class);
    }

    public String getBookDetailWithLoanInfo(String isbn13, String regionCode) {
        // 도서 상세 조회 API (srchDtlList) 사용
        // isbn13: 13자리 숫자, region: 지역코드, loaninfoYN: 대출정보 포함 여부
        String url = "http://data4library.kr/api/srchDtlList" +
                "?authKey=" + naruApiKey +
                "&isbn13=" + isbn13 +
                "&region=" + regionCode +
                "&loaninfoYN=Y" +  // 대출 가능 여부 정보를 가져오기 위한 필수 옵션
                "&format=json";

        return restTemplate.getForObject(url, String.class);
    }



}