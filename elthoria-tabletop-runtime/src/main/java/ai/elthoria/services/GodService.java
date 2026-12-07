package ai.elthoria.services;

import ai.elthoria.repositories.GodRepository;
import ai.elthoria.models.God;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class GodService {
    private final GodRepository godRepository;

    @Autowired
    public GodService(GodRepository godRepository) {
        this.godRepository = godRepository;
    }

    public List<God> getAllGods() {
        return godRepository.findAll();
    }

    public Optional<God> getGodById(Long id) {
        return godRepository.findById(id);
    }

    public God saveGod(God god) {
        return godRepository.save(god);
    }

    public void deleteGod(Long id) {
        godRepository.deleteById(id);
    }
}
