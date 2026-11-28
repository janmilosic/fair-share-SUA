package si.feri.fairshare.balance.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import si.feri.fairshare.balance.dto.BalanceDtos.Transfer;
import si.feri.fairshare.balance.dto.SettlementRequest;
import si.feri.fairshare.balance.exception.ApiException;
import si.feri.fairshare.balance.model.Settlement;
import si.feri.fairshare.balance.repository.SettlementRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Poslovna logika za poravnave (vračila dolgov). */
@Service
public class SettlementService {

    private final SettlementRepository settlementRepository;
    private final BalanceService balanceService;

    public SettlementService(SettlementRepository settlementRepository, BalanceService balanceService) {
        this.settlementRepository = settlementRepository;
        this.balanceService = balanceService;
    }

    @Transactional(readOnly = true)
    public List<Settlement> findByGroup(String groupId) {
        return settlementRepository.findByGroupIdOrderByCreatedAtDesc(groupId);
    }

    @Transactional
    public Settlement create(SettlementRequest request) {
        validate(request);
        return settlementRepository.save(new Settlement(
                request.groupId(), request.fromUser(), request.toUser(), scale(request.amount())));
    }

    /** Ustvari poravnave za vsa predlagana nakazila iz poenostavljenih dolgov. */
    @Transactional
    public List<Settlement> settleAll(String groupId) {
        List<Transfer> transfers = balanceService.simplify(balanceService.calculate(groupId));
        List<Settlement> settlements = transfers.stream()
                .map(t -> new Settlement(groupId, t.fromUser(), t.toUser(), scale(t.amount())))
                .toList();
        return settlementRepository.saveAll(settlements);
    }

    @Transactional
    public Settlement update(Long id, SettlementRequest request) {
        validate(request);
        Settlement settlement = get(id);
        if (!settlement.getGroupId().equals(request.groupId())) {
            throw ApiException.badRequest("Skupine poravnave ni mogoče spremeniti");
        }
        settlement.setFromUser(request.fromUser());
        settlement.setToUser(request.toUser());
        settlement.setAmount(scale(request.amount()));
        return settlement;
    }

    @Transactional
    public Settlement confirm(Long id) {
        Settlement settlement = get(id);
        settlement.setConfirmed(true);
        return settlement;
    }

    @Transactional
    public void delete(Long id) {
        if (!settlementRepository.existsById(id)) {
            throw ApiException.notFound("Poravnava " + id + " ne obstaja");
        }
        settlementRepository.deleteById(id);
    }

    @Transactional
    public int deleteByGroup(String groupId) {
        return settlementRepository.deleteAllByGroup(groupId);
    }

    private Settlement get(Long id) {
        return settlementRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Poravnava " + id + " ne obstaja"));
    }

    private void validate(SettlementRequest request) {
        if (request.fromUser().equals(request.toUser())) {
            throw ApiException.badRequest("Plačnik in prejemnik ne smeta biti ista oseba");
        }
    }

    private BigDecimal scale(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
