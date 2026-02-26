package lu.ckbot.repo;


import lu.ckbot.SeenSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SeenSlotRepository extends JpaRepository<SeenSlot, Long> {
    Optional<SeenSlot> findByChatIdAndSlotKey(Long chatId, String slotKey);
    List<SeenSlot> findByChatId(Long chatId);

    @Modifying
    @Query("DELETE FROM SeenSlot s WHERE s.chatId = :chatId")
    void deleteByChatId(@Param("chatId") Long chatId);


}
