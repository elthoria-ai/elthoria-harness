package ai.elthoria.controllers;

import ai.elthoria.models.Conversation;
import ai.elthoria.models.dto.ConversationDTO;
import ai.elthoria.services.ConversationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/conversations")
@CrossOrigin(origins = "*")
public class ConversationController {

    @Autowired
    private ConversationService conversationService;

    @PostMapping
    public ResponseEntity<ConversationDTO> createConversation(@RequestBody Conversation conversation) {
        Conversation createdConversation = conversationService.createConversation(conversation);
        return new ResponseEntity<>(createdConversation.mapToDTO(true), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ConversationDTO> getConversationById(@PathVariable Long id) {
        Conversation conversation = conversationService.getConversationById(id)
            .orElseThrow(() -> new RuntimeException("Conversation not found"));
        return new ResponseEntity<>(conversation.mapToDTO(true), HttpStatus.OK);
    }

    @GetMapping("/scene/{sceneId}")
    public ResponseEntity<List<ConversationDTO>> getConversationsByScene(@PathVariable Long sceneId) {
        List<Conversation> conversations = conversationService.getConversationsByScene(sceneId);
        List<ConversationDTO> dtos = conversations.stream()
            .map(c -> c.mapToDTO(true))
            .collect(Collectors.toList());
        return new ResponseEntity<>(dtos, HttpStatus.OK);
    }

    @GetMapping("/act/{actId}")
    public ResponseEntity<List<ConversationDTO>> getConversationsByAct(@PathVariable Long actId) {
        List<Conversation> conversations = conversationService.getConversationsByAct(actId);
        List<ConversationDTO> dtos = conversations.stream()
            .map(c -> c.mapToDTO(true))
            .collect(Collectors.toList());
        return new ResponseEntity<>(dtos, HttpStatus.OK);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ConversationDTO> updateConversation(@PathVariable Long id, @RequestBody Conversation conversation) {
        Conversation updatedConversation = conversationService.updateConversation(id, conversation);
        return new ResponseEntity<>(updatedConversation.mapToDTO(true), HttpStatus.OK);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteConversation(@PathVariable Long id) {
        conversationService.deleteConversation(id);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    @PostMapping("/{id}/bulk-messages")
    public ResponseEntity<ConversationDTO> addBulkMessages(
            @PathVariable Long id,
            @RequestBody String messageText) {
        Conversation updatedConversation = conversationService.addBulkMessages(id, messageText);
        return new ResponseEntity<>(updatedConversation.mapToDTO(true), HttpStatus.OK);
    }
}