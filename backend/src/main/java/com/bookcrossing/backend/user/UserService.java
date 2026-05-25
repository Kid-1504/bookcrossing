package com.bookcrossing.backend.user;

import com.bookcrossing.backend.auth.AuthenticatedUser;
import com.bookcrossing.backend.auth.AuthTokenRepository;
import com.bookcrossing.backend.book.Book;
import com.bookcrossing.backend.book.BookCoverStorageService;
import com.bookcrossing.backend.book.BookRepository;
import com.bookcrossing.backend.city.CityService;
import com.bookcrossing.backend.request.BookRequest;
import com.bookcrossing.backend.request.BookRequestRepository;
import com.bookcrossing.backend.request.RequestStatus;
import com.bookcrossing.backend.transaction.ExchangeTransaction;
import com.bookcrossing.backend.transaction.ExchangeTransactionRepository;
import com.bookcrossing.backend.transaction.ExchangeTransactionService;
import com.bookcrossing.backend.transaction.TransactionStatus;
import com.bookcrossing.backend.user.dto.DeleteAccountRequest;
import com.bookcrossing.backend.user.dto.UpdateCityRequest;
import com.bookcrossing.backend.user.dto.UserProfileResponse;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {

    private static final String DELETION_CANCEL_REASON = "Отменено из-за удаления аккаунта";

    private static final List<TransactionStatus> ACTIVE_TRANSACTION_STATUSES = List.of(
        TransactionStatus.PENDING_CONFIRMATION,
        TransactionStatus.DISPUTED
    );

    private final UserRepository userRepository;
    private final CityService cityService;
    private final BookRepository bookRepository;
    private final BookCoverStorageService coverStorageService;
    private final AuthTokenRepository authTokenRepository;
    private final BookRequestRepository bookRequestRepository;
    private final ExchangeTransactionRepository exchangeTransactionRepository;
    private final ExchangeTransactionService exchangeTransactionService;
    private final PasswordEncoder passwordEncoder;

    public UserService(
        UserRepository userRepository,
        CityService cityService,
        BookRepository bookRepository,
        BookCoverStorageService coverStorageService,
        AuthTokenRepository authTokenRepository,
        BookRequestRepository bookRequestRepository,
        ExchangeTransactionRepository exchangeTransactionRepository,
        ExchangeTransactionService exchangeTransactionService,
        PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.cityService = cityService;
        this.bookRepository = bookRepository;
        this.coverStorageService = coverStorageService;
        this.authTokenRepository = authTokenRepository;
        this.bookRequestRepository = bookRequestRepository;
        this.exchangeTransactionRepository = exchangeTransactionRepository;
        this.exchangeTransactionService = exchangeTransactionService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getCurrentProfile(AuthenticatedUser authUser) {
        User user = getActiveUser(authUser.id());
        return toResponse(user);
    }

    @Transactional
    public UserProfileResponse updateCity(AuthenticatedUser authUser, UpdateCityRequest request) {
        User user = getActiveUser(authUser.id());
        if (!cityService.isValidCity(request.city())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "City is not supported");
        }
        user.setCity(request.city().trim());
        return toResponse(userRepository.save(user));
    }

    @Transactional
    public void deleteAccount(AuthenticatedUser authUser, DeleteAccountRequest request) {
        User user = getUserForAccountDeletion(authUser.id());
        if (user.getRole() == UserRole.ADMIN) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Аккаунт администратора нельзя удалить самостоятельно"
            );
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Неверный пароль");
        }
        purgeUser(user);
    }

    private void purgeUser(User user) {
        prepareAccountForDeletion(user.getId());
        for (Book book : bookRepository.findAllByOwner_Id(user.getId())) {
            coverStorageService.deleteIfExists(book.getCoverImagePath());
        }
        authTokenRepository.deleteByUser_Id(user.getId());
        userRepository.delete(user);
    }

    private void prepareAccountForDeletion(Long userId) {
        for (BookRequest request : bookRequestRepository.findByRequester_IdAndStatus(userId, RequestStatus.PENDING)) {
            request.setStatus(RequestStatus.CANCELLED);
            request.setCancellationReason(DELETION_CANCEL_REASON);
            bookRequestRepository.save(request);
        }

        for (BookRequest request : bookRequestRepository.findByOwnerBooksAndStatus(userId, RequestStatus.PENDING)) {
            request.setStatus(RequestStatus.REJECTED);
            request.setRejectionReason(DELETION_CANCEL_REASON);
            bookRequestRepository.save(request);
        }

        List<ExchangeTransaction> activeTransactions = exchangeTransactionRepository
            .findAllByParticipantAndStatusIn(userId, ACTIVE_TRANSACTION_STATUSES);
        for (ExchangeTransaction transaction : activeTransactions) {
            exchangeTransactionService.forceCancelForAccountDeletion(transaction.getId());
        }
    }

    private User getActiveUser(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        if (user.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User is blocked");
        }
        return user;
    }

    private User getUserForAccountDeletion(Long userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    private UserProfileResponse toResponse(User user) {
        return new UserProfileResponse(
            user.getId(),
            user.getFamilyName(),
            user.getFirstName(),
            user.getEmail(),
            user.getCity(),
            user.getRating(),
            user.getTotalExchanges(),
            user.getReliabilityFinalizedCount(),
            user.getReliabilityProblemCount(),
            user.isUnreliable(),
            user.isBlocked(),
            user.getRole(),
            user.getRegDate()
        );
    }
}
