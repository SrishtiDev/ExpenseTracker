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
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public Page<TransactionResponse> getAllTransactions(Long userId, Long categoryId,
                                                        LocalDate startDate, LocalDate endDate,
                                                        Pageable pageable) {
        Page<Transaction> transactions;

        boolean hasCategory = categoryId != null;
        boolean hasDateRange = startDate != null && endDate != null;

        if (hasCategory && hasDateRange) {
            transactions = transactionRepository.findByUserIdAndCategoryIdAndDateBetween(
                    userId, categoryId, startDate, endDate, pageable);
        } else if (hasCategory) {
            transactions = transactionRepository.findByUserIdAndCategoryId(userId, categoryId, pageable);
        } else if (hasDateRange) {
            transactions = transactionRepository.findByUserIdAndDateBetween(userId, startDate, endDate, pageable);
        } else {
            transactions = transactionRepository.findByUserId(userId, pageable);
        }

        return transactions.map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public TransactionResponse getTransactionById(Long transactionId, Long userId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction", transactionId));

        if (!transaction.getUser().getId().equals(userId)) {
            throw new UnauthorizedAccessException("You do not have access to this transaction");
        }

        return mapToResponse(transaction);
    }

    @Transactional
    public TransactionResponse createTransaction(TransactionRequest request, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", request.getCategoryId()));

        // Verify category belongs to user
        if (!category.getUser().getId().equals(userId)) {
            throw new UnauthorizedAccessException("You do not have access to this category");
        }

        Transaction transaction = Transaction.builder()
                .amount(request.getAmount())
                .description(request.getDescription())
                .date(request.getDate())
                .category(category)
                .user(user)
                .build();

        Transaction savedTransaction = transactionRepository.save(transaction);
        return mapToResponse(savedTransaction);
    }

    @Transactional
    public TransactionResponse updateTransaction(Long transactionId, TransactionRequest request, Long userId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction", transactionId));

        if (!transaction.getUser().getId().equals(userId)) {
            throw new UnauthorizedAccessException("You do not have access to this transaction");
        }

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", request.getCategoryId()));

        if (!category.getUser().getId().equals(userId)) {
            throw new UnauthorizedAccessException("You do not have access to this category");
        }

        transaction.setAmount(request.getAmount());
        transaction.setDescription(request.getDescription());
        transaction.setDate(request.getDate());
        transaction.setCategory(category);

        Transaction updatedTransaction = transactionRepository.save(transaction);
        return mapToResponse(updatedTransaction);
    }

    @Transactional
    public void deleteTransaction(Long transactionId, Long userId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction", transactionId));

        if (!transaction.getUser().getId().equals(userId)) {
            throw new UnauthorizedAccessException("You do not have access to this transaction");
        }

        transactionRepository.delete(transaction);
    }

    @Transactional(readOnly = true)
    public MonthlySummaryResponse getMonthlySummary(Long userId, int month, int year) {
        if (month < 1 || month > 12) {
            throw new IllegalArgumentException("Month must be between 1 and 12");
        }
        if (year < 2000 || year > 2100) {
            throw new IllegalArgumentException("Year must be between 2000 and 2100");
        }

        List<Transaction> transactions = transactionRepository.findByUserIdAndMonthAndYear(userId, month, year);

        Map<Category, List<Transaction>> groupedByCategory = transactions.stream()
                .collect(Collectors.groupingBy(Transaction::getCategory));

        List<MonthlySummaryResponse.CategorySpending> categoryBreakdown = groupedByCategory.entrySet().stream()
                .map(entry -> {
                    Category category = entry.getKey();
                    List<Transaction> categoryTransactions = entry.getValue();

                    BigDecimal totalForCategory = categoryTransactions.stream()
                            .map(Transaction::getAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    return MonthlySummaryResponse.CategorySpending.builder()
                            .categoryId(category.getId())
                            .categoryName(category.getName())
                            .totalAmount(totalForCategory)
                            .transactionCount(categoryTransactions.size())
                            .build();
                })
                .collect(Collectors.toList());

        BigDecimal totalSpending = categoryBreakdown.stream()
                .map(MonthlySummaryResponse.CategorySpending::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return MonthlySummaryResponse.builder()
                .month(month)
                .year(year)
                .totalSpending(totalSpending)
                .categoryBreakdown(categoryBreakdown)
                .build();
    }

    private TransactionResponse mapToResponse(Transaction transaction) {
        return TransactionResponse.builder()
                .id(transaction.getId())
                .amount(transaction.getAmount())
                .description(transaction.getDescription())
                .date(transaction.getDate())
                .categoryId(transaction.getCategory().getId())
                .categoryName(transaction.getCategory().getName())
                .createdAt(transaction.getCreatedAt())
                .updatedAt(transaction.getUpdatedAt())
                .build();
    }
}
