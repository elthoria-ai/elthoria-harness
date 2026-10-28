package ai.elthoria.models;

import ai.elthoria.models.dto.ConversationDTO;
import ai.elthoria.models.npc.NPC;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.*;
import java.util.stream.Collectors;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
public class Conversation {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    private String name;
    private String description;
    
    @OneToMany()
    @Builder.Default
    private Set<RPGCharacter> participants = new HashSet<>();

    @OneToMany
    @Builder.Default
    private Set<NPC> npcParticipants = new HashSet<>();
    
    @OneToMany()
    @Builder.Default
    private Set<ConversationMessage> messages = new LinkedHashSet<>();

    @ManyToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    private Scene scene;

    public ConversationDTO mapToDTO() {
        return mapToDTO(false);
    }

    public ConversationDTO mapToDTO(boolean includeIds) {
        ConversationDTO.ConversationDTOBuilder builder = ConversationDTO.builder()
                .name(this.name)
                .description(this.description)
                .npcParticipants(this.npcParticipants != null ?
                        this.npcParticipants.stream()
                                .map(npc -> npc.mapToDTO(includeIds))
                                .collect(Collectors.toList()) :
                        new ArrayList<>())
                .participants(this.participants != null ?
                        this.participants.stream()
                                .map(participant -> participant.mapToDTO(includeIds))
                                .collect(Collectors.toList()) :
                        new ArrayList<>())
                .messages(this.messages != null ?
                        this.messages.stream()
                                .map(message -> message.mapToDTO(includeIds))
                                .collect(Collectors.toList()) :
                        new ArrayList<>());

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }
}
