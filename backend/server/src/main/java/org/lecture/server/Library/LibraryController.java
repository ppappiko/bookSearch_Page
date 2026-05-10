package org.lecture.server.Library;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@CrossOrigin(origins = "http://localhost:5173")
@RestController
@RequestMapping("/api")
public class LibraryController {

    private final LibraryService libraryService;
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
}


