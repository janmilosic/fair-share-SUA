package si.feri.fairshare.balance.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import si.feri.fairshare.balance.model.Reminder;

import java.util.List;

public interface ReminderRepository extends JpaRepository<Reminder, Long> {

    List<Reminder> findByToUserOrderByCreatedAtDesc(String toUser);
}
