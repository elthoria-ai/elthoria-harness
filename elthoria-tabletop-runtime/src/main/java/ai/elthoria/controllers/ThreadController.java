package ai.elthoria.controllers;

import ai.elthoria.services.ThreadService;
import ai.elthoria.models.Thread;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/threads")
@CrossOrigin(origins = "*")
public class ThreadController {
    @Autowired
    private ThreadService threadService;

    @PostMapping
    public Thread createThread(@RequestBody Thread thread) {
        return threadService.createThread(thread);
    }

    @GetMapping("/{id}")
    public Thread getThreadById(@PathVariable Long id) {
        return threadService.getThreadById(id);
    }

    @GetMapping
    public List<Thread> getAllThreads() {
        return threadService.getAllThreads();
    }

    @GetMapping("/status/{status}")
    public List<Thread> getThreadsByStatus(@PathVariable String status) {
        return threadService.getThreadsByStatus(status);
    }

    @PutMapping("/{id}")
    public Thread updateThread(@PathVariable Long id, @RequestBody Thread thread) {
        return threadService.updateThread(id, thread);
    }

    @DeleteMapping("/{id}")
    public void deleteThread(@PathVariable Long id) {
        threadService.deleteThread(id);
    }
}
