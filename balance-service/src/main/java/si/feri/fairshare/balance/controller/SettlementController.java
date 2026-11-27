package si.feri.fairshare.balance.controller;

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
import si.feri.fairshare.balance.dto.SettlementRequest;
import si.feri.fairshare.balance.model.Settlement;
import si.feri.fairshare.balance.service.SettlementService;

import java.util.List;

@RestController
@RequestMapping("/settlements")
@Tag(name = "Poravnave", description = "Vračila dolgov")
public class SettlementController {

    private final SettlementService settlementService;

    public SettlementController(SettlementService settlementService) {
        this.settlementService = settlementService;
    }

    @GetMapping
    @Operation(summary = "Poravnave skupine")
    public List<Settlement> getByGroup(@RequestParam String groupId) {
        return settlementService.findByGroup(groupId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Zabeleži poravnavo (nekdo je vrnil denar)")
    public Settlement create(@Valid @RequestBody SettlementRequest request) {
        return settlementService.create(request);
    }

    @PostMapping("/settle-all/{groupId}")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Poravna vse dolgove skupine po poenostavljenem načrtu")
    public List<Settlement> settleAll(@PathVariable String groupId) {
        return settlementService.settleAll(groupId);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Urejanje poravnave")
    public Settlement update(@PathVariable Long id, @Valid @RequestBody SettlementRequest request) {
        return settlementService.update(id, request);
    }

    @PutMapping("/{id}/confirm")
    @Operation(summary = "Prejemnik potrdi, da je denar prejel")
    public Settlement confirm(@PathVariable Long id) {
        return settlementService.confirm(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Izbris poravnave")
    public void delete(@PathVariable Long id) {
        settlementService.delete(id);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Izbris vseh poravnav skupine (npr. ob izbrisu skupine)")
    public void deleteByGroup(@RequestParam String groupId) {
        settlementService.deleteByGroup(groupId);
    }
}
