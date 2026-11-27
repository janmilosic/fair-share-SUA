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
import si.feri.fairshare.expense.dto.ExpenseRequest;
import si.feri.fairshare.expense.model.Expense;
import si.feri.fairshare.expense.service.ExpenseService;

import java.util.List;

@RestController
@RequestMapping("/expenses")
@Tag(name = "Stroški", description = "Vnos in pregled skupnih stroškov")
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @GetMapping
    @Operation(summary = "Stroški skupine (kliče ga Balance Service)")
    public List<Expense> getByGroup(@RequestParam String groupId) {
        return expenseService.findByGroup(groupId);
    }

    @GetMapping("/groups")
    @Operation(summary = "ID-ji skupin, v katerih ima uporabnik stroške (kliče ga Balance Service)")
    public List<String> getGroupsOfUser(@RequestParam String userId) {
        return expenseService.findGroupIdsByUser(userId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "En strošek")
    public Expense getById(@PathVariable Long id) {
        return expenseService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Nov strošek (kliče ga tudi List Service, ko je izdelek kupljen)")
    public Expense create(@Valid @RequestBody ExpenseRequest request) {
        return expenseService.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Urejanje stroška")
    public Expense update(@PathVariable Long id, @Valid @RequestBody ExpenseRequest request) {
        return expenseService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Izbris stroška")
    public void delete(@PathVariable Long id) {
        expenseService.delete(id);
    }
}
