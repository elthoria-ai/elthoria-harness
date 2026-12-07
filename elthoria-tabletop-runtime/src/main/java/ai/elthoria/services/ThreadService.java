package ai.elthoria.services;

import ai.elthoria.models.Thread;
import ai.elthoria.repositories.ThreadRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ThreadService {
    @Autowired
    private ThreadRepository threadRepository;

    public Thread createThread(Thread thread) {
        return threadRepository.save(thread);
    }

    public Thread getThreadById(Long id) {
        return threadRepository.findById(id).orElse(null);
    }

    public List<Thread> getAllThreads() {
        return threadRepository.findAll();
    }

    public Thread updateThread(Long id, Thread thread) {
        Thread existing = threadRepository.findById(id).orElse(null);
        if (existing != null) {
            thread.setId(id);
            return threadRepository.save(thread);
        }
        return null;
    }

    public void deleteThread(Long id) {
        threadRepository.deleteById(id);
    }

    public List<Thread> getThreadsByStatus(String status) {
        return threadRepository.findByStatus(status);
    }
}
