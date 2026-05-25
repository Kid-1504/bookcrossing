package com.bookcrossing.backend.book;

import com.bookcrossing.backend.auth.AuthenticatedUser;
import com.bookcrossing.backend.book.dto.BookResponse;
import com.bookcrossing.backend.book.dto.CreateBookRequest;
import com.bookcrossing.backend.book.dto.UpdateBookRequest;
import jakarta.validation.Valid;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/books")
public class BookController {

    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    @PostMapping
    public BookResponse create(
        @AuthenticationPrincipal AuthenticatedUser user,
        @RequestBody @Valid CreateBookRequest request
    ) {
        return bookService.create(user, request);
    }

    @GetMapping("/mine")
    public Page<BookResponse> listMine(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
        @RequestParam(required = false) String title,
        @RequestParam(required = false) String author,
        @RequestParam(required = false) OfferType offerType,
        @RequestParam(required = false) BookCondition condition,
        @RequestParam(required = false) BookStatus status
    ) {
        return bookService.listMine(
            user,
            pageable,
            Optional.ofNullable(title),
            Optional.ofNullable(author),
            Optional.ofNullable(offerType),
            Optional.ofNullable(condition),
            Optional.ofNullable(status)
        );
    }

    @GetMapping
    public Page<BookResponse> catalog(
        @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
        @RequestParam(required = false) String title,
        @RequestParam(required = false) String author,
        @RequestParam(required = false) OfferType offerType,
        @RequestParam(required = false) BookCondition condition,
        @RequestParam(required = false) String ownerCity
    ) {
        return bookService.searchCatalog(
            pageable,
            Optional.ofNullable(title),
            Optional.ofNullable(author),
            Optional.ofNullable(offerType),
            Optional.ofNullable(condition),
            Optional.ofNullable(ownerCity)
        );
    }

    @GetMapping("/{id:\\d+}")
    public BookResponse getById(@PathVariable Long id) {
        return bookService.getById(id);
    }

    @PatchMapping("/{id:\\d+}")
    public BookResponse update(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @RequestBody @Valid UpdateBookRequest request
    ) {
        return bookService.update(user, id, request);
    }

    @DeleteMapping("/{id:\\d+}")
    public void delete(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        bookService.delete(user, id);
    }

    @PostMapping(value = "/{id:\\d+}/cover", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BookResponse uploadCover(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @RequestParam("file") MultipartFile file
    ) {
        return bookService.uploadCover(user, id, file);
    }
}
