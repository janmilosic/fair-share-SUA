package si.feri.fairshare.expense.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import si.feri.fairshare.expense.dto.CategoryRequest;
import si.feri.fairshare.expense.dto.CategoryUpdateRequest;
import si.feri.fairshare.expense.model.Category;
import si.feri.fairshare.expense.service.CategoryService;

import java.util.List;

@RestController
@RequestMapping("/categories")
@Tag(name = "Kategorije", description = "Kategorije stroškov v skupini")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    @Operation(summary = "Kategorije skupine")
    public List<Category> getByGroup(@RequestParam String groupId) {
        return categoryService.findByGroup(groupId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Nova kategorija")
    public Category create(@Valid @RequestBody CategoryRequest request) {
        return categoryService.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Preimenovanje kategorije")
    public Category rename(@PathVariable Long id, @Valid @RequestBody CategoryUpdateRequest request) {
        return categoryService.rename(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Izbris kategorije (stroški ostanejo, brez kategorije)")
    public void delete(@PathVariable Long id) {
        categoryService.delete(id);
    }
}
