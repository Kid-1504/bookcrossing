package com.bookcrossing.backend.book;

import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/books")
public class BookCoverController {

    private final BookService bookService;
    private final BookCoverStorageService coverStorageService;

    public BookCoverController(BookService bookService, BookCoverStorageService coverStorageService) {
        this.bookService = bookService;
        this.coverStorageService = coverStorageService;
    }

    @GetMapping("/{id:\\d+}/cover")
    public ResponseEntity<Resource> getCover(@PathVariable Long id) throws Exception {
        String relativePath = bookService.getCoverImagePath(id);
        Path file = coverStorageService.resolvePath(relativePath);
        String contentType = Files.probeContentType(file);
        MediaType mediaType = contentType != null ? MediaType.parseMediaType(contentType) : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok()
            .header(HttpHeaders.CACHE_CONTROL, "public, max-age=86400")
            .contentType(mediaType)
            .body(new FileSystemResource(file));
    }
}
