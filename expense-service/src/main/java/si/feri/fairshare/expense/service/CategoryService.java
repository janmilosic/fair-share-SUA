package si.feri.fairshare.expense.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import si.feri.fairshare.expense.dto.CategoryRequest;
import si.feri.fairshare.expense.dto.CategoryUpdateRequest;
import si.feri.fairshare.expense.exception.ApiException;
import si.feri.fairshare.expense.model.Category;
import si.feri.fairshare.expense.repository.CategoryRepository;
import si.feri.fairshare.expense.repository.ExpenseRepository;

import java.util.List;

/** Poslovna logika za kategorije. */
@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ExpenseRepository expenseRepository;

    public CategoryService(CategoryRepository categoryRepository, ExpenseRepository expenseRepository) {
        this.categoryRepository = categoryRepository;
        this.expenseRepository = expenseRepository;
    }

    @Transactional(readOnly = true)
    public List<Category> findByGroup(String groupId) {
        return categoryRepository.findByGroupIdOrderByNameAsc(groupId);
    }

    @Transactional
    public Category create(CategoryRequest request) {
        String name = request.name().trim();
        if (categoryRepository.existsByGroupIdAndNameIgnoreCase(request.groupId(), name)) {
            throw new ApiException(HttpStatus.CONFLICT, "Kategorija '" + name + "' v tej skupini že obstaja");
        }
        return categoryRepository.save(new Category(request.groupId(), name));
    }

    @Transactional
    public Category rename(Long id, CategoryUpdateRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Kategorija " + id + " ne obstaja"));
        String name = request.name().trim();
        if (!category.getName().equalsIgnoreCase(name)
                && categoryRepository.existsByGroupIdAndNameIgnoreCase(category.getGroupId(), name)) {
            throw new ApiException(HttpStatus.CONFLICT, "Kategorija '" + name + "' v tej skupini že obstaja");
        }
        category.setName(name);
        return category;
    }

    @Transactional
    public void delete(Long id) {
        if (!categoryRepository.existsById(id)) {
            throw ApiException.notFound("Kategorija " + id + " ne obstaja");
        }
        expenseRepository.clearCategory(id); // stroški ostanejo, samo brez kategorije
        categoryRepository.deleteById(id);
    }
}
