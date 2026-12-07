package ai.elthoria.services;

import ai.elthoria.repositories.ConversationMessageRepository;
import ai.elthoria.models.ConversationMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ConversationMessageService {
    @Autowired
    private ConversationMessageRepository conversationMessageRepository;

    public ConversationMessage createConversationMessage(ConversationMessage conversationMessage) {
        return conversationMessageRepository.save(conversationMessage);
    }

    public ConversationMessage getConversationMessageById(Long id) {
        return conversationMessageRepository.findById(id).orElse(null);
    }

    public List<ConversationMessage> getAllConversationMessages() {
        return conversationMessageRepository.findAll();
    }

    public ConversationMessage updateConversationMessage(Long id, ConversationMessage conversationMessage) {
        ConversationMessage existingConversationMessage = conversationMessageRepository.findById(id).orElse(null);
        if (existingConversationMessage != null) {
            conversationMessage.setId(id);
            return conversationMessageRepository.save(conversationMessage);
        }
        return null;
    }

    public void deleteConversationMessage(Long id) {
        conversationMessageRepository.deleteById(id);
    }
}
