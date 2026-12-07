package ai.elthoria.controllers;

import ai.elthoria.models.ConversationMessage;
import ai.elthoria.services.ConversationMessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/conversation-messages")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class ConversationMessageController {
    @Autowired
    private ConversationMessageService conversationMessageService;

    @PostMapping
    public ConversationMessage createConversationMessage(@RequestBody ConversationMessage conversationMessage) {
        return conversationMessageService.createConversationMessage(conversationMessage);
    }

    @GetMapping("/{id}")
    public ConversationMessage getConversationMessageById(@PathVariable Long id) {
        return conversationMessageService.getConversationMessageById(id);
    }

    @GetMapping
    public List<ConversationMessage> getAllConversationMessages() {
        return conversationMessageService.getAllConversationMessages();
    }

    @PutMapping("/{id}")
    public ConversationMessage updateConversationMessage(@PathVariable Long id, @RequestBody ConversationMessage conversationMessage) {
        return conversationMessageService.updateConversationMessage(id, conversationMessage);
    }

    @DeleteMapping("/{id}")
    public void deleteConversationMessage(@PathVariable Long id) {
        conversationMessageService.deleteConversationMessage(id);
    }
}