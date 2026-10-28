package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.Conversation;
import ai.elthoria.models.ConversationMessage;
import ai.elthoria.models.RPGCharacter;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ConversationDTO {
    private long id;
    private String name;
    private String description;
    
    @Builder.Default
    private List<RPGCharacterDTO> participants = new ArrayList<>();

    @Builder.Default
    private List<NPCDTO> npcParticipants = new ArrayList<>();

    @Builder.Default
    private List<ConversationMessageDTO> messages = new ArrayList<>();

    private SceneDTO scene;


    public Conversation mapToEntity() {
        return mapToEntity(true);
    }

    public  Conversation mapToEntity(boolean includeIds) {
        return Conversation.builder()
                .name(getName())
                .scene(scene != null ? getScene().mapToEntity() : null)
                .description(getDescription())
                .participants(getParticipants().stream()
                        .map(input -> input.mapToEntity(includeIds))
                        .collect(Collectors.toSet()))
                .messages(getMessages().stream()
                        .map(input -> input.mapToEntity(includeIds))
                        .collect(Collectors.toSet()))
                .build();
    }

    public static ConversationDTO mapToDTO(Conversation entity) {
        return ConversationDTO.builder()
                .name(entity.getName())
                .description(entity.getDescription())
                .participants(entity.getParticipants().stream()
                        .map(input -> input.mapToDTO())
                        .collect(Collectors.toList()))
                .messages(entity.getMessages().stream()
                        .map(input -> input.mapToDTO())
                        .collect(Collectors.toList()))
                .build();
    }
}