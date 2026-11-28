package si.feri.fairshare.expense.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import si.feri.fairshare.expense.model.Expense;

import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    List<Expense> findByGroupIdOrderByCreatedAtDesc(String groupId);

    /** Skupine, v katerih je uporabnik plačal ali sodeloval pri kakšnem strošku. */
    @Query("select distinct e.groupId from Expense e left join e.shares s "
            + "where e.paidBy = :userId or s.userId = :userId")
    List<String> findGroupIdsByUser(@Param("userId") String userId);

    /** Ko se kategorija izbriše, stroški ostanejo, le brez kategorije (ena UPDATE poizvedba). */
    @Modifying
    @Query("update Expense e set e.categoryId = null where e.categoryId = :categoryId")
    int clearCategory(@Param("categoryId") Long categoryId);
}
