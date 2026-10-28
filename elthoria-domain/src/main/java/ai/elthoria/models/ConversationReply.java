package ai.elthoria.models;

import ai.elthoria.models.dto.ConversationReplyDTO;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
public class ConversationReply {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    
    @ManyToOne()
    private RPGCharacter sender;
    
    private String content;

    public ConversationReplyDTO mapToDTO() {
        return mapToDTO(false);
    }

    public ConversationReplyDTO mapToDTO(boolean includeIds) {
        ConversationReplyDTO.ConversationReplyDTOBuilder builder = ConversationReplyDTO.builder()
                .sender(this.sender != null ?
                        this.sender.mapToDTO(includeIds) :
                        null)
                .content(this.content);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }
}