package ai.elthoria.services;

import ai.elthoria.repositories.MagicSystemRepository;
import ai.elthoria.models.MagicSystem;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class MagicSystemService {
    private final MagicSystemRepository magicSystemRepository;

    @Autowired
    public MagicSystemService(MagicSystemRepository magicSystemRepository) {
        this.magicSystemRepository = magicSystemRepository;
    }

    public List<MagicSystem> getAllMagicSystems() {
        return magicSystemRepository.findAll();
    }

    public Optional<MagicSystem> getMagicSystemById(Long id) {
        return magicSystemRepository.findById(id);
    }

    public MagicSystem saveMagicSystem(MagicSystem magicSystem) {
        return magicSystemRepository.save(magicSystem);
    }

    public void deleteMagicSystem(Long id) {
        magicSystemRepository.deleteById(id);
    }
}
