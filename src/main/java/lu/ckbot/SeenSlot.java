package lu.ckbot;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(
        name = "seen_slots",
        uniqueConstraints = @UniqueConstraint(name = "uk_seen_chat_slot", columnNames = {"chat_id", "slot_key"})
)
public class SeenSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "chat_id", nullable = false)
    private Long chatId;

    @Column(name="slot_key", nullable=false)
    private String slotKey;

    @Column(nullable = false)
    private String lastStatus;
}

