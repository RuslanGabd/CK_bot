package lu.ckbot.repo;



import lu.ckbot.subscriptions.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {
    List<Subscription> findByActiveTrue();

    List<Subscription> findByChatIdAndActiveTrue(Long chatId);
    List<Subscription> findByDateBeforeAndActiveTrue(LocalDate date);
    boolean existsByIdAndActiveTrue(Long id);
}
