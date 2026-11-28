package si.feri.fairshare.balance.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import si.feri.fairshare.balance.dto.BalanceDtos.BalanceResponse;
import si.feri.fairshare.balance.dto.BalanceDtos.Transfer;
import si.feri.fairshare.balance.dto.BalanceDtos.UserBalanceResponse;
import si.feri.fairshare.balance.service.BalanceService;

import java.util.List;

@RestController
@RequestMapping("/balances")
@Tag(name = "Stanja", description = "Kdo komu koliko dolguje")
public class BalanceController {

    private final BalanceService balanceService;

    public BalanceController(BalanceService balanceService) {
        this.balanceService = balanceService;
    }

    @GetMapping("/{groupId}")
    @Operation(summary = "Kdo komu koliko dolguje: neto stanje članov (+ mu dolgujejo, - dolguje) in nakazila")
    public BalanceResponse getBalances(@PathVariable String groupId) {
        return balanceService.getBalances(groupId);
    }

    @GetMapping("/users/{userId}")
    @Operation(summary = "Skupno stanje uporabnika v vseh skupinah (kliče ga User Service pred izbrisom računa)")
    public UserBalanceResponse getUserBalance(@PathVariable String userId) {
        return balanceService.getUserBalance(userId);
    }

    @GetMapping("/{groupId}/simplified")
    @Operation(summary = "Poenostavljeni dolgovi: kdo komu plača, z najmanj nakazili")
    public List<Transfer> getSimplified(@PathVariable String groupId) {
        return balanceService.getSimplified(groupId);
    }
}
