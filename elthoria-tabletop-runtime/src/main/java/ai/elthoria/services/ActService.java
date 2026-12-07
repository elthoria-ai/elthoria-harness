package ai.elthoria.services;

import ai.elthoria.repositories.ActRepository;
import ai.elthoria.models.Act;
import ai.elthoria.models.HexMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpSession;
import javax.transaction.Transactional;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ActService {
    
    @Autowired
    private ActRepository actRepository;
    
    private static final String CURRENT_ACT_KEY = "currentAct";
    
    public List<Act> getActsByCampaign(Long campaignId) {
        // Campaigns removed; return all acts ordered globally
        return actRepository.findAllByOrderByOrderInCampaign();
    }
    
    public Optional<Act> getActById(Long id) {
        Act act = actRepository.findById(id).orElse(null);
        if(act != null) {
            setCurrentAct(act.getId());
        }
        return Optional.ofNullable(act);
    }
    
    @Transactional
    public Act createAct(Act act) {
        if (act.getMap() == null) {
            HexMap defaultMap = HexMap.builder()
                .name("Default Map")
                .description("Default map for " + act.getName())
                .hexLocations(new ArrayList<>())
                .build();
            act.setMap(defaultMap);
        }
        Act created = actRepository.save(act);
        setCurrentAct(created.getId());
        return created;
    }
    
    @Transactional
    public Act updateAct(Long id, Act act) {
        return actRepository.findById(id)
            .map(existingAct -> {
                existingAct.setName(act.getName());
                existingAct.setDescription(act.getDescription());
                existingAct.setOrderInCampaign(act.getOrderInCampaign());
                if (act.getMap() != null) {
                    existingAct.setMap(act.getMap());
                }
                Act updated = actRepository.save(existingAct);
                setCurrentAct(updated.getId());
                return updated;
            })
            .orElseThrow(() -> new RuntimeException("Act not found"));
    }
    
    @Transactional
    public void deleteAct(Long id) {
        Act current = getCurrentAct();
        if (current != null && current.getId().equals(id)) {
            HttpSession session = getSession();
            session.removeAttribute(CURRENT_ACT_KEY);
        }
        actRepository.deleteById(id);
    }
    
    public synchronized Act getCurrentAct() {
        HttpSession session = getSession();
        Act act = null;

        if(session.getAttribute(CURRENT_ACT_KEY) != null) {
            long actId = (long) session.getAttribute(CURRENT_ACT_KEY);
            act = actRepository.findById(actId).orElse(null);
        }

        if(act == null) {
            List<Act> existingActs = actRepository.findAllByOrderByOrderInCampaign();
            if (!existingActs.isEmpty()) {
                act = existingActs.get(0);
            } else {
                Act defaultAct = Act.builder()
                    .name("Default Act")
                    .orderInCampaign(1)
                    .map(HexMap.builder()
                        .name("Default Map")
                        .description("Default map for Default Act")
                        .hexLocations(new ArrayList<>())
                        .build())
                    .build();
                act = createAct(defaultAct);
            }
            setCurrentAct(act.getId());

        }

        return act;
    }
    
    @Transactional
    public Act setCurrentAct(Long id) {
        Act act = actRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Act not found"));
        HttpSession session = getSession();
        session.setAttribute(CURRENT_ACT_KEY, act.getId());
        return act;
    }

    private HttpSession getSession() {
        ServletRequestAttributes attr = (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
        return attr.getRequest().getSession(true);
    }
}
