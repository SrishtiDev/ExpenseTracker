package com.expensetracker.service;

import com.expensetracker.dto.request.TransactionRequest;
import com.expensetracker.dto.response.MonthlySummaryResponse;
import com.expensetracker.dto.response.TransactionResponse;
import com.expensetracker.entity.Category;
import com.expensetracker.entity.Transaction;
import com.expensetracker.entity.User;
import com.expensetracker.exception.ResourceNotFoundException;
import com.expensetracker.exception.UnauthorizedAccessException;
import com.expensetracker.repository.CategoryRepository;
import com.expensetracker.repository.TransactionRepository;
import com.expensetracker.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TransactionService transactionService;

    private User user;
    private User otherUser;
    private Category category;
    private Transaction transaction;
    private TransactionRequest transactionRequest;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).email("user@example.com").build();
        otherUser = User.builder().id(2L).email("other@example.com").build();

        category = Category.builder()
                .id(1L)
                .name("Food")
                .user(user)
                .createdAt(LocalDateTime.now())
                .build();

        transaction = Transaction.builder()
                .id(1L)
                .amount(new BigDecimal("25.50"))
                .description("Lunch")
                .date(LocalDate.of(2026, 6, 10))
                .category(category)
                .user(user)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        transactionRequest = TransactionRequest.builder()
                .amount(new BigDecimal("25.50"))
                .description("Lunch")
                .date(LocalDate.of(2026, 6, 10))
                .categoryId(1L)
                .build();
    }

    @Test
    @DisplayName("Get all transactions - Happy path: should return paginated transactions")
    void getAllTransactions_Success() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Transaction> transactionPage = new PageImpl<>(List.of(transaction), pageable, 1);
        when(transactionRepository.findByUserId(1L, pageable)).thenReturn(transactionPage);

        Page<TransactionResponse> result = transactionService.getAllTransactions(
                1L, null, null, null, pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getDescription()).isEqualTo("Lunch");
        assertThat(result.getContent().get(0).getAmount()).isEqualByComparingTo(new BigDecimal("25.50"));
    }

    @Test
    @DisplayName("Get transaction by ID - Happy path: should return transaction")
    void getTransactionById_Success() {
        when(transactionRepository.findById(1L)).thenReturn(Optional.of(transaction));

        TransactionResponse result = transactionService.getTransactionById(1L, 1L);

        assertThat(result).isNotNull();
        assertThat(result.getDescription()).isEqualTo("Lunch");
        assertThat(result.getCategoryName()).isEqualTo("Food");
    }

    @Test
    @DisplayName("Get transaction by ID - Not found: should throw ResourceNotFoundException")
    void getTransactionById_NotFound() {
        when(transactionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionService.getTransactionById(99L, 1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Transaction");
    }

    @Test
    @DisplayName("Get transaction by ID - Unauthorized: should throw UnauthorizedAccessException")
    void getTransactionById_Unauthorized() {
        transaction.setUser(otherUser);
        when(transactionRepository.findById(1L)).thenReturn(Optional.of(transaction));

        assertThatThrownBy(() -> transactionService.getTransactionById(1L, 1L))
                .isInstanceOf(UnauthorizedAccessException.class);
    }

    @Test
    @DisplayName("Create transaction - Happy path: should create and return transaction")
    void createTransaction_Success() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(transactionRepository.save(any(Transaction.class))).thenReturn(transaction);

        TransactionResponse result = transactionService.createTransaction(transactionRequest, 1L);

        assertThat(result).isNotNull();
        assertThat(result.getAmount()).isEqualByComparingTo(new BigDecimal("25.50"));
        assertThat(result.getCategoryName()).isEqualTo("Food");
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    @DisplayName("Create transaction - Category belongs to another user: should throw UnauthorizedAccessException")
    void createTransaction_CategoryUnauthorized() {
        Category otherCategory = Category.builder()
                .id(2L)
                .name("Travel")
                .user(otherUser)
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(otherCategory));

        TransactionRequest request = TransactionRequest.builder()
                .amount(new BigDecimal("100.00"))
                .description("Flight")
                .date(LocalDate.now())
                .categoryId(2L)
                .build();

        assertThatThrownBy(() -> transactionService.createTransaction(request, 1L))
                .isInstanceOf(UnauthorizedAccessException.class);

        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    @DisplayName("Monthly summary - Happy path: should return correct totals")
    void getMonthlySummary_Success() {
        Transaction tx1 = Transaction.builder()
                .id(1L).amount(new BigDecimal("25.00")).category(category).build();
        Transaction tx2 = Transaction.builder()
                .id(2L).amount(new BigDecimal("75.00")).category(category).build();

        when(transactionRepository.findByUserIdAndMonthAndYear(1L, 6, 2026))
                .thenReturn(List.of(tx1, tx2));

        MonthlySummaryResponse result = transactionService.getMonthlySummary(1L, 6, 2026);

        assertThat(result.getMonth()).isEqualTo(6);
        assertThat(result.getYear()).isEqualTo(2026);
        assertThat(result.getTotalSpending()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(result.getCategoryBreakdown()).hasSize(1);
        assertThat(result.getCategoryBreakdown().get(0).getTransactionCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("Delete transaction - Unauthorized: should throw UnauthorizedAccessException")
    void deleteTransaction_Unauthorized() {
        transaction.setUser(otherUser);
        when(transactionRepository.findById(1L)).thenReturn(Optional.of(transaction));

        assertThatThrownBy(() -> transactionService.deleteTransaction(1L, 1L))
                .isInstanceOf(UnauthorizedAccessException.class);

        verify(transactionRepository, never()).delete(any(Transaction.class));
    }
}
