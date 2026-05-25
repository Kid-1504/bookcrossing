package com.bookcrossing.backend.book;

import com.bookcrossing.backend.auth.AuthenticatedUser;
import com.bookcrossing.backend.book.dto.BookResponse;
import com.bookcrossing.backend.book.dto.CreateBookRequest;
import com.bookcrossing.backend.book.dto.UpdateBookRequest;
import com.bookcrossing.backend.request.BookRequestRepository;
import com.bookcrossing.backend.request.RequestStatus;
import com.bookcrossing.backend.transaction.ExchangeTransactionRepository;
import com.bookcrossing.backend.transaction.TransactionStatus;
import com.bookcrossing.backend.user.User;
import com.bookcrossing.backend.user.UserRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BookService {

    private static final List<TransactionStatus> ACTIVE_TRANSACTION_STATUSES = List.of(
        TransactionStatus.PENDING_CONFIRMATION,
        TransactionStatus.DISPUTED
    );

    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final BookCoverStorageService coverStorageService;
    private final BookRequestRepository bookRequestRepository;
    private final ExchangeTransactionRepository exchangeTransactionRepository;

    public BookService(
        BookRepository bookRepository,
        UserRepository userRepository,
        BookCoverStorageService coverStorageService,
        BookRequestRepository bookRequestRepository,
        ExchangeTransactionRepository exchangeTransactionRepository
    ) {
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
        this.coverStorageService = coverStorageService;
        this.bookRequestRepository = bookRequestRepository;
        this.exchangeTransactionRepository = exchangeTransactionRepository;
    }

    @Transactional
    public BookResponse create(AuthenticatedUser authUser, CreateBookRequest request) {
        User owner = requireActiveUser(authUser.id());
        Book book = new Book();
        book.setOwner(owner);
        book.setTitle(request.title().trim());
        book.setAuthor(request.author().trim());
        book.setDescription(trimOrNull(request.description()));
        book.setCondition(request.condition());
        book.setOfferType(request.offerType());
        book.setStatus(BookStatus.AVAILABLE);
        Book saved = bookRepository.save(book);
        return toResponseById(saved.getId());
    }

    @Transactional(readOnly = true)
    public BookResponse getById(Long bookId) {
        Book book = bookRepository.findDetailById(bookId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));
        return toResponse(book);
    }

    @Transactional(readOnly = true)
    public Page<BookResponse> searchCatalog(
        Pageable pageable,
        Optional<String> title,
        Optional<String> author,
        Optional<OfferType> offerType,
        Optional<BookCondition> condition,
        Optional<String> ownerCity
    ) {
        Specification<Book> spec = BookSpecifications.catalog(title, author, offerType, condition, ownerCity);
        return bookRepository.findAll(spec, pageable).map(book -> toResponseById(book.getId()));
    }

    @Transactional(readOnly = true)
    public Page<BookResponse> listMine(
        AuthenticatedUser authUser,
        Pageable pageable,
        Optional<String> title,
        Optional<String> author,
        Optional<OfferType> offerType,
        Optional<BookCondition> condition,
        Optional<BookStatus> status
    ) {
        requireActiveUser(authUser.id());
        Specification<Book> spec = BookSpecifications.ownedBy(authUser.id(), title, author, offerType, condition, status);
        return bookRepository.findAll(spec, pageable).map(book -> toResponseById(book.getId()));
    }

    @Transactional
    public BookResponse update(AuthenticatedUser authUser, Long bookId, UpdateBookRequest request) {
        Book book = bookRepository.findDetailById(bookId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));
        requireOwnerAndActive(authUser.id(), book);

        if (request.title() != null) {
            if (request.title().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Title cannot be blank");
            }
            book.setTitle(request.title().trim());
        }
        if (request.author() != null) {
            if (request.author().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Author cannot be blank");
            }
            book.setAuthor(request.author().trim());
        }
        if (request.description() != null) {
            book.setDescription(trimOrNull(request.description()));
        }
        if (request.condition() != null) {
            book.setCondition(request.condition());
        }
        if (request.offerType() != null) {
            book.setOfferType(request.offerType());
        }
        if (request.status() != null) {
            book.setStatus(request.status());
        }
        bookRepository.save(book);
        return toResponseById(book.getId());
    }

    @Transactional
    public void delete(AuthenticatedUser authUser, Long bookId) {
        Book book = bookRepository.findDetailById(bookId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));
        requireOwnerAndActive(authUser.id(), book);
        ensureBookCanBeDeleted(bookId);
        coverStorageService.deleteIfExists(book.getCoverImagePath());
        bookRepository.delete(book);
    }

    private void ensureBookCanBeDeleted(Long bookId) {
        if (bookRequestRepository.existsByRequestedBook_IdAndStatus(bookId, RequestStatus.PENDING)
            || bookRequestRepository.existsByRequestedBook_IdAndStatus(bookId, RequestStatus.ACCEPTED)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Нельзя удалить книгу: есть активные запросы. Отклоните или дождитесь завершения."
            );
        }
        if (exchangeTransactionRepository.existsByRequestedBook_IdAndStatusIn(bookId, ACTIVE_TRANSACTION_STATUSES)
            || exchangeTransactionRepository.existsByOfferedBook_IdAndStatusIn(bookId, ACTIVE_TRANSACTION_STATUSES)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Нельзя удалить книгу: идёт сделка. Завершите или отмените её."
            );
        }
    }

    @Transactional
    public BookResponse uploadCover(AuthenticatedUser authUser, Long bookId, MultipartFile file) {
        Book book = bookRepository.findDetailById(bookId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));
        requireOwnerAndActive(authUser.id(), book);
        coverStorageService.deleteIfExists(book.getCoverImagePath());
        book.setCoverImagePath(coverStorageService.storeCover(bookId, file));
        bookRepository.save(book);
        return toResponseById(book.getId());
    }

    @Transactional(readOnly = true)
    public String getCoverImagePath(Long bookId) {
        Book book = bookRepository.findById(bookId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));
        String path = book.getCoverImagePath();
        if (path == null || path.isBlank()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cover image not found");
        }
        return path;
    }

    private User requireActiveUser(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        if (user.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User is blocked");
        }
        return user;
    }

    private void requireOwnerAndActive(Long userId, Book book) {
        requireActiveUser(userId);
        if (!book.getOwner().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not the book owner");
        }
    }

    private static String trimOrNull(String value) {
        if (value == null) {
            return null;
        }
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }

    private BookResponse toResponseById(Long bookId) {
        Book book = bookRepository.findDetailById(bookId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));
        return mapToResponse(book);
    }

    private BookResponse toResponse(Book book) {
        return mapToResponse(book);
    }

    private BookResponse mapToResponse(Book book) {
        User owner = book.getOwner();
        return new BookResponse(
            book.getId(),
            book.getTitle(),
            book.getAuthor(),
            book.getDescription(),
            book.getCondition(),
            book.getOfferType(),
            book.getStatus(),
            owner.getId(),
            owner.getCity(),
            owner.getFirstName(),
            owner.getFamilyName(),
            book.getCoverImagePath() != null && !book.getCoverImagePath().isBlank(),
            book.getCreatedAt(),
            book.getUpdatedAt()
        );
    }
}
