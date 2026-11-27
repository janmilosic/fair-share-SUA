package si.feri.fairshare.balance.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import si.feri.fairshare.balance.model.Settlement;

import java.util.List;

public interface SettlementRepository extends JpaRepository<Settlement, Long> {

    List<Settlement> findByGroupIdOrderByCreatedAtDesc(String groupId);

    /** Skupine, v katerih je uporabnik plačal ali prejel kakšno poravnavo. */
    @Query("select distinct s.groupId from Settlement s where s.fromUser = :userId or s.toUser = :userId")
    List<String> findGroupIdsByUser(@Param("userId") String userId);

    /** Izbriše vse poravnave skupine z eno DELETE poizvedbo. */
    @Modifying
    @Query("delete from Settlement s where s.groupId = :groupId")
    int deleteAllByGroup(@Param("groupId") String groupId);
}
