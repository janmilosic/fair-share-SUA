package si.feri.fairshare.balance.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import si.feri.fairshare.balance.dto.ReminderRequest;
import si.feri.fairshare.balance.model.Reminder;
import si.feri.fairshare.balance.service.ReminderService;

import java.util.List;

@RestController
@RequestMapping("/reminders")
@Tag(name = "Opomniki", description = "Opomniki dolžnikom")
public class ReminderController {

    private final ReminderService reminderService;

    public ReminderController(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @GetMapping
    @Operation(summary = "Opomniki, ki jih je prejel uporabnik")
    public List<Reminder> getForUser(@RequestParam String userId) {
        return reminderService.findForUser(userId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Opomnik dolžniku (samo če res dolguje)")
    public Reminder create(@Valid @RequestBody ReminderRequest request) {
        return reminderService.create(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Izbris opomnika")
    public void delete(@PathVariable Long id) {
        reminderService.delete(id);
    }
}
