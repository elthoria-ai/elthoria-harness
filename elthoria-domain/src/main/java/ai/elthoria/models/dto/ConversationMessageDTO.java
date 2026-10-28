package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.ConversationMessage;
import ai.elthoria.models.RPGCharacter;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ConversationMessageDTO {
    private long id;
    private RPGCharacterDTO sender;
    private RPGCharacterDTO recipient;
    private NPCDTO npcSender;
    private NPCDTO npcRecipient;
    private String content;
    
    @Builder.Default
    private List<ConversationReplyDTO> replies = new ArrayList<>();

    public ConversationMessage mapToEntity(boolean includeIds) {
        return ConversationMessage.builder()
                .characterSender(getSender().mapToEntity(includeIds))
                .content(getContent())
                .replies(getReplies().stream()
                        .map(input -> input.mapToEntity(includeIds))
                        .collect(Collectors.toList()))
                .build();
    }


}