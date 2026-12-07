package ai.elthoria.services;

import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.repositories.StatBlockRepository;
import ai.elthoria.models.Ability;
import ai.elthoria.models.CalculatedBonus;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.StatBlock;
import ai.elthoria.util.BonusCalculator;
import ai.elthoria.util.BonusQuery;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StatBlockService {
    @Autowired
    private StatBlockRepository statBlockRepository;
    
    @Autowired
    private CharacterRepository characterRepository;

    public StatBlock createStatBlock(StatBlock statBlock) {
        return statBlockRepository.save(statBlock);
    }

    @Transactional(readOnly = true)
    public StatBlock getStatBlockById(Long id) {
        return statBlockRepository.findByIdWithAbilities(id).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<StatBlock> getAllStatBlocks() {
        return statBlockRepository.findAll();
    }

    public StatBlock updateStatBlock(Long id, StatBlock statBlock) {
        StatBlock existingStatBlock = statBlockRepository.findByIdWithAbilities(id).orElse(null);
        if (existingStatBlock != null) {
            statBlock.setId(id);
            return statBlockRepository.save(statBlock);
        }
        return null;
    }

    public void deleteStatBlock(Long id) {
        statBlockRepository.deleteById(id);
    }
    
    @Transactional(readOnly = true)
    public StatBlock getStatBlockByCharacter(Long characterId) {
        RPGCharacter character = characterRepository.findById(characterId).orElse(null);

        BonusCalculator calculator = new BonusCalculator(character);
        for(Ability statBlock : character.getStatBlock().getAbilities()) {
            BonusQuery query = BonusQuery.builder()
                    .abilityType(statBlock.getType())
                    .build();
            CalculatedBonus bonus = calculator.calculateBonus(query);
            statBlock.setTotalScore((int) bonus.getTotalBonus());
        }

        return character.getStatBlock();
    }
}