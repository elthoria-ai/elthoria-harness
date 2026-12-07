package ai.elthoria.services;

import ai.elthoria.repositories.ConversationReplyRepository;
import ai.elthoria.models.ConversationReply;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ConversationReplyService {
    @Autowired
    private ConversationReplyRepository conversationReplyRepository;

    public ConversationReply createConversationReply(ConversationReply conversationReply) {
        return conversationReplyRepository.save(conversationReply);
    }

    public ConversationReply getConversationReplyById(Long id) {
        return conversationReplyRepository.findById(id).orElse(null);
    }

    public List<ConversationReply> getAllConversationReplies() {
        return conversationReplyRepository.findAll();
    }

    public ConversationReply updateConversationReply(Long id, ConversationReply conversationReply) {
        ConversationReply existingConversationReply = conversationReplyRepository.findById(id).orElse(null);
        if (existingConversationReply != null) {
            conversationReply.setId(id);
            return conversationReplyRepository.save(conversationReply);
        }
        return null;
    }

    public void deleteConversationReply(Long id) {
        conversationReplyRepository.deleteById(id);
    }
}
