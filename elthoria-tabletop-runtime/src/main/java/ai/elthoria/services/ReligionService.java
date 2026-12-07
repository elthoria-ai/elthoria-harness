package ai.elthoria.services;

import ai.elthoria.repositories.ReligionRepository;
import ai.elthoria.models.Religion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ReligionService {
    @Autowired
    private ReligionRepository religionRepository;

    public Religion createReligion(Religion religion) {
        return religionRepository.save(religion);
    }

    public Religion  getReligionById(Long id) {
        return religionRepository.findById(id).orElse(null);
    }

    public List<Religion> getAllReligions() {
        return religionRepository.findAll();
    }

    public Religion updateReligion(Long id, Religion religion) {
        Religion existingReligion = religionRepository.findById(id).orElse(null);
        if (existingReligion != null) {
            religion.setId(id);
            return religion;
        }
        return null;
    }

    public void deleteReligion(Long id) {
        religionRepository.deleteById(id);
    }
}