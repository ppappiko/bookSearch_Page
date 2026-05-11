package org.lecture.server.Library;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@CrossOrigin(origins = "http://localhost:5173")
@RestController
@RequestMapping("/api")
public class LibraryController {

    @Autowired
    private LibraryService libraryService;

    public LibraryController(LibraryService libraryService) { this.libraryService = libraryService; }

    @GetMapping("/libraries")
    public ResponseEntity<String> getLibraries(@RequestParam String region) {
        return ResponseEntity.ok(libraryService.getLibraryList(region));
    }

    @GetMapping("/books")
    public ResponseEntity<String> searchBooks(@RequestParam String query) {
        // LibraryService의 searchBooks(카카오 API)를 호출합니다.
        return ResponseEntity.ok(libraryService.searchBooks(query));
    }

    @GetMapping("/location")
    public ResponseEntity<String> getAddress(@RequestParam String lng, @RequestParam String lat) {
        return ResponseEntity.ok(libraryService.getAddress(lng, lat));
    }
    @GetMapping("/library/kakao")
    public ResponseEntity<String> getKakaoLibraryDetail(@RequestParam String name) {
        return ResponseEntity.ok(libraryService.getLibraryDetailFromKakao(name));
    }

    @GetMapping("/library/books")
    public ResponseEntity<String> getBooksInLibrary(
            @RequestParam String libCode,
            @RequestParam String keyword) {
        return ResponseEntity.ok(libraryService.searchBooksInLibrary(libCode, keyword));
    }

    @GetMapping("/library/naru-info")
    public ResponseEntity<String> getNaruInfo(@RequestParam String libCode) {
        return ResponseEntity.ok(libraryService.getLibraryInfoFromNaru(libCode));
    }
    // [기능 추가] 키워드로 전국 도서관 검색
    // [신규] 검색창에 키워드를 쳤을 때 사용 (필터링된 데이터 반환)
    @GetMapping("/libraries/search")
    public ResponseEntity<List<Map<String, Object>>> searchLibraries(@RequestParam String keyword) {
        // 이제 위치기반 로직은 건드리지 않고, '검색 결과'만 필터링해서 보냅니다.
        return ResponseEntity.ok(libraryService.getFilteredLibraryList(keyword));
    }

    // [추가] 정보나루 도서관 코드(libCode)를 찾기 위한 엔드포인트
    @GetMapping("/library/find-code")
    public ResponseEntity<String> findLibraryCode(
            @RequestParam String areaCode,
            @RequestParam String name) {

        // LibraryService에서 미리 만들어둔 findLibCode 메서드를 호출합니다.
        String result = libraryService.findLibCode(areaCode, name);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/library/book-status")
    public ResponseEntity<String> getBookStatus(@RequestParam String libCode, @RequestParam String isbn) {
        return ResponseEntity.ok(libraryService.checkLoanStatus(libCode, isbn));
    }

    @GetMapping("/book/holdings")
    public ResponseEntity<String> getBookHoldings(
            @RequestParam String isbn,
            @RequestParam String areaCode) {

        // [수정] 서비스의 상세 조회 메서드를 호출하여 대출 정보가 포함된 결과를 가져옵니다.
        // isbn은 프론트에서 정제해서 보낸 13자리 숫자여야 합니다.
        String result = libraryService.getBookDetailWithLoanInfo(isbn, areaCode);

        // 백엔드 터미널에서도 데이터가 잘 나가는지 로그로 확인해봅시다.
        System.out.println("컨트롤러 응답 데이터: " + result);

        return ResponseEntity.ok(result);
    }

}


