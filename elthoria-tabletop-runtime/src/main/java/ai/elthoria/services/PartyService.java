package ai.elthoria.services;

import ai.elthoria.repositories.PartyRepository;
import ai.elthoria.models.Party;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PartyService {
    @Autowired
    private PartyRepository partyRepository;

    public Party createParty(Party party) {
        return partyRepository.save(party);
    }

    public Party getPartyById(Long id) {
        return partyRepository.findById(id).orElse(null);
    }

    public List<Party> getAllParties() {
        return partyRepository.findAll();
    }

    public Party updateParty(Long id, Party party) {
        Party existingParty = partyRepository.findById(id).orElse(null);
        if (existingParty != null) {
            party.setId(id);
            return partyRepository.save(party);
        }
        return null;
    }

    public void deleteParty(Long id) {
        partyRepository.deleteById(id);
    }
}
