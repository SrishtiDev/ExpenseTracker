package com.expensetracker.service;

import com.expensetracker.dto.request.CategoryRequest;
import com.expensetracker.dto.response.CategoryResponse;
import com.expensetracker.entity.Category;
import com.expensetracker.entity.User;
import com.expensetracker.exception.ResourceNotFoundException;
import com.expensetracker.exception.UnauthorizedAccessException;
import com.expensetracker.repository.CategoryRepository;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CategoryService categoryService;

    private User user;
    private User otherUser;
    private Category category;
    private CategoryRequest categoryRequest;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).email("user@example.com").build();
        otherUser = User.builder().id(2L).email("other@example.com").build();

        category = Category.builder()
                .id(1L)
                .name("Food")
                .description("Food expenses")
                .user(user)
                .createdAt(LocalDateTime.now())
                .build();

        categoryRequest = CategoryRequest.builder()
                .name("Food")
                .description("Food expenses")
                .build();
    }

    @Test
    @DisplayName("Get all categories - Happy path: should return paginated categories")
    void getAllCategories_Success() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Category> categoryPage = new PageImpl<>(List.of(category), pageable, 1);
        when(categoryRepository.findByUserId(1L, pageable)).thenReturn(categoryPage);

        Page<CategoryResponse> result = categoryService.getAllCategories(1L, pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getName()).isEqualTo("Food");
    }

    @Test
    @DisplayName("Get category by ID - Happy path: should return category")
    void getCategoryById_Success() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));

        CategoryResponse result = categoryService.getCategoryById(1L, 1L);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Food");
    }

    @Test
    @DisplayName("Get category by ID - Not found: should throw ResourceNotFoundException")
    void getCategoryById_NotFound() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.getCategoryById(99L, 1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Category");
    }

    @Test
    @DisplayName("Get category by ID - Unauthorized: should throw UnauthorizedAccessException")
    void getCategoryById_Unauthorized() {
        category.setUser(otherUser);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));

        assertThatThrownBy(() -> categoryService.getCategoryById(1L, 1L))
                .isInstanceOf(UnauthorizedAccessException.class);
    }

    @Test
    @DisplayName("Create category - Happy path: should create and return category")
    void createCategory_Success() {
        when(categoryRepository.existsByNameAndUserId(anyString(), anyLong())).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(categoryRepository.save(any(Category.class))).thenReturn(category);

        CategoryResponse result = categoryService.createCategory(categoryRequest, 1L);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Food");
        verify(categoryRepository).save(any(Category.class));
    }

    @Test
    @DisplayName("Delete category - Unauthorized: should throw UnauthorizedAccessException")
    void deleteCategory_Unauthorized() {
        category.setUser(otherUser);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));

        assertThatThrownBy(() -> categoryService.deleteCategory(1L, 1L))
                .isInstanceOf(UnauthorizedAccessException.class);

        verify(categoryRepository, never()).delete(any(Category.class));
    }
}
