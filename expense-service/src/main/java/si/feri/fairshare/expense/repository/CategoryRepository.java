package si.feri.fairshare.expense.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import si.feri.fairshare.expense.model.Category;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByGroupIdOrderByNameAsc(String groupId);

    boolean existsByGroupIdAndNameIgnoreCase(String groupId, String name);
}
