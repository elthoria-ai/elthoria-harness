package ai.elthoria.services;

import ai.elthoria.models.ConversationMessage;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.repositories.ConversationRepository;
import ai.elthoria.models.Conversation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.transaction.Transactional;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@Service
public class ConversationService {

    @Autowired
    private ConversationRepository conversationRepository;

    @Transactional
    public Conversation createConversation(Conversation conversation) {
        return conversationRepository.saveAndFlush(conversation);
    }

    public List<Conversation> getAllConversations() {
        return conversationRepository.findAll();
    }

    public List<Conversation> getConversationsByScene(Long sceneId) {
        return conversationRepository.findBySceneId(sceneId);
    }

    public List<Conversation> getConversationsByAct(Long actId) {
        return conversationRepository.findByActId(actId);
    }

    public Optional<Conversation> getConversationById(Long id) {
        return conversationRepository.findById(id);
    }

    @Transactional
    public Conversation updateConversation(Long id, Conversation updatedConversation) {
        return conversationRepository.findById(id).map(conversation -> {
            conversation.setName(updatedConversation.getName());
            conversation.setDescription(updatedConversation.getDescription());
            conversation.setParticipants(updatedConversation.getParticipants());
            conversation.setMessages(updatedConversation.getMessages());
            return conversationRepository.saveAndFlush(conversation);
        }).orElseThrow(() -> new RuntimeException("Conversation not found"));
    }

    @Transactional
    public Conversation addBulkMessages(Long conversationId, String messageText) {
        Conversation conversation = getConversationById(conversationId)
                .orElseThrow(() -> new RuntimeException("Conversation not found"));

        String[] lines = messageText.split("\n");
        List<ConversationMessage> messages = new ArrayList<>();
        ConversationMessage currentMessage = null;

        for (String line : lines) {
            if (line.trim().isEmpty()) continue;
            
            int colonIndex = line.indexOf(':');
            if (colonIndex > 0) {
                // This is a new speaker
                String name = line.substring(0, colonIndex).trim();
                String content = line.substring(colonIndex + 1).trim();

                // Check if speaker is a character
                RPGCharacter character = conversation.getParticipants().stream()
                        .filter(p -> p.getName().equalsIgnoreCase(name))
                        .findFirst()
                        .orElse(null);

                ConversationMessage.ConversationMessageBuilder messageBuilder = ConversationMessage.builder()
                        .content(content)
                        .timestamp(new Date())
                        .conversation(conversation);

                // Set either character or NPC as sender
                if (character != null) {
                    messageBuilder.characterSender(character);
                } else {
                    // Check if NPC exists, if not create one
                    NPC npc = conversation.getNpcParticipants().stream()
                            .filter(n -> n.getName().equalsIgnoreCase(name))
                            .findFirst()
                            .orElseGet(() -> {
                                NPC newNpc = NPC.builder()
                                        .name(name)
                                        .description("Auto-generated NPC from conversation")
                                        .build();
                                conversation.getNpcParticipants().add(newNpc);
                                return newNpc;
                            });
                    messageBuilder.npcSender(npc);
                }

                currentMessage = messageBuilder.build();
                messages.add(currentMessage);
            } else if (currentMessage != null) {
                // Continuation of previous message
                currentMessage.setContent(currentMessage.getContent() + "\n" + line.trim());
            }
        }

        conversation.getMessages().addAll(messages);
        return conversationRepository.saveAndFlush(conversation);
    }

    public void deleteConversation(Long id) {
        conversationRepository.deleteById(id);
    }
}