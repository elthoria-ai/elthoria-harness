package ai.elthoria.controllers;

import ai.elthoria.models.ConversationReply;
import ai.elthoria.services.ConversationReplyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/conversation-replies")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class ConversationReplyController {
    @Autowired
    private ConversationReplyService conversationReplyService;

    @PostMapping
    public ConversationReply createConversationReply(@RequestBody ConversationReply conversationReply) {
        return conversationReplyService.createConversationReply(conversationReply);
    }

    @GetMapping("/{id}")
    public ConversationReply getConversationReplyById(@PathVariable Long id) {
        return conversationReplyService.getConversationReplyById(id);
    }

    @GetMapping
    public List<ConversationReply> getAllConversationReplies() {
        return conversationReplyService.getAllConversationReplies();
    }

    @PutMapping("/{id}")
    public ConversationReply updateConversationReply(@PathVariable Long id, @RequestBody ConversationReply conversationReply) {
        return conversationReplyService.updateConversationReply(id, conversationReply);
    }

    @DeleteMapping("/{id}")
    public void deleteConversationReply(@PathVariable Long id) {
        conversationReplyService.deleteConversationReply(id);
    }
}

