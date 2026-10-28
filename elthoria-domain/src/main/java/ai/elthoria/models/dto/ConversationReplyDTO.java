package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.ConversationReply;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ConversationReplyDTO {
    private long id;
    private RPGCharacterDTO sender;
    private String content;

    public ConversationReply mapToEntity() {
        return mapToEntity(true);
    }

    public ConversationReply mapToEntity(boolean includeIds) {
        ConversationReply reply = ConversationReply.builder()
                .id(includeIds ? this.id : 0)
                .sender(this.sender != null ? this.sender.mapToEntity(includeIds) : null)
                .content(this.content)
                .build();

        return reply;
    }


}