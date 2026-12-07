package ai.elthoria.services;

import ai.elthoria.repositories.PantheonRepository;
import ai.elthoria.models.Pantheon;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class PantheonService {
    private final PantheonRepository pantheonRepository;

    @Autowired
    public PantheonService(PantheonRepository pantheonRepository) {
        this.pantheonRepository = pantheonRepository;
    }

    public List<Pantheon> getAllPantheons() {
        return pantheonRepository.findAll();
    }

    public Optional<Pantheon> getPantheonById(Long id) {
        return pantheonRepository.findById(id);
    }

    public Pantheon savePantheon(Pantheon pantheon) {
        return pantheonRepository.save(pantheon);
    }

    public void deletePantheon(Long id) {
        pantheonRepository.deleteById(id);
    }
}
