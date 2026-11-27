package si.feri.fairshare.balance.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import si.feri.fairshare.balance.dto.ReminderRequest;
import si.feri.fairshare.balance.exception.ApiException;
import si.feri.fairshare.balance.model.Reminder;
import si.feri.fairshare.balance.repository.ReminderRepository;

import java.math.BigDecimal;
import java.util.List;

/** Poslovna logika za opomnike dolžnikom. */
@Service
public class ReminderService {

    private final ReminderRepository reminderRepository;
    private final BalanceService balanceService;

    public ReminderService(ReminderRepository reminderRepository, BalanceService balanceService) {
        this.reminderRepository = reminderRepository;
        this.balanceService = balanceService;
    }

    @Transactional(readOnly = true)
    public List<Reminder> findForUser(String userId) {
        return reminderRepository.findByToUserOrderByCreatedAtDesc(userId);
    }

    /** Opomnik se lahko pošlje le, če dolžnik v tej skupini res dolguje. */
    @Transactional
    public Reminder create(ReminderRequest request) {
        if (request.fromUser().equals(request.toUser())) {
            throw ApiException.badRequest("Opomnika ni mogoče poslati samemu sebi");
        }
        BigDecimal balance = balanceService.calculate(request.groupId())
                .getOrDefault(request.toUser(), BigDecimal.ZERO);
        if (balance.signum() >= 0) {
            throw ApiException.badRequest("Uporabnik " + request.toUser() + " v tej skupini nima dolga");
        }
        BigDecimal debt = balance.negate();
        String message = (request.message() == null || request.message().isBlank())
                ? "Prosim, poravnaj dolg v višini " + debt + " €."
                : request.message();

        return reminderRepository.save(new Reminder(
                request.groupId(), request.fromUser(), request.toUser(), debt, message));
    }

    @Transactional
    public void delete(Long id) {
        if (!reminderRepository.existsById(id)) {
            throw ApiException.notFound("Opomnik " + id + " ne obstaja");
        }
        reminderRepository.deleteById(id);
    }
}
