package ai.elthoria.models;

import ai.elthoria.models.dto.ConversationMessageDTO;
import ai.elthoria.models.npc.NPC;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
public class ConversationMessage {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    

    @ManyToOne()
    private RPGCharacter characterSender;
    
    @ManyToOne()
    private NPC npcSender;
    
    private String content;
    
    @Temporal(TemporalType.TIMESTAMP)
    private Date timestamp;
    
    @OneToMany(cascade = CascadeType.ALL)
    @Builder.Default
    private List<ConversationReply> replies = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    private Conversation conversation;

    public ConversationMessageDTO mapToDTO() {
        return mapToDTO(false);
    }

    public ConversationMessageDTO mapToDTO(boolean includeIds) {
        ConversationMessageDTO.ConversationMessageDTOBuilder builder = ConversationMessageDTO.builder()
                .sender(characterSender.mapToDTO(includeIds))
                .npcSender(this.npcSender != null ? 
                        this.npcSender.mapToDTO(includeIds) : null)
                .content(this.content)
                .replies(this.replies != null ?
                        this.replies.stream()
                                .map(reply -> reply.mapToDTO(includeIds))
                                .collect(Collectors.toList()) :
                        new ArrayList<>());

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }
}