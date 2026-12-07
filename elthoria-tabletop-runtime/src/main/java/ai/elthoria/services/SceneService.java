package ai.elthoria.services;

import ai.elthoria.repositories.SceneRepository;
import ai.elthoria.models.Scene;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpSession;
import javax.transaction.Transactional;
import java.util.List;
import java.util.Optional;

@Service
public class SceneService {
    
    @Autowired
    private SceneRepository sceneRepository;
    
    @Autowired
    private ActService actService;
    
    private static final String CURRENT_SCENE_KEY = "currentScene";
    
    public List<Scene> getAllScenes() {
        return sceneRepository.findAll();
    }
    
    public List<Scene> getScenesByAct(Long actId) {
        return sceneRepository.findByActIdOrderByOrderInAct(actId);
    }
    
    public Optional<Scene> getSceneById(Long id) {
        Scene scene = sceneRepository.findById(id).orElse(null);
        if(scene != null) {
            setCurrentScene(scene.getId());
        }
        return Optional.ofNullable(scene);
    }
    
    @Transactional
    public Scene createScene(Scene scene) {
        Scene created = sceneRepository.save(scene);
        setCurrentScene(created.getId());
        return created;
    }
    
    @Transactional
    public Scene updateScene(Long id, Scene scene) {
        return sceneRepository.findById(id)
            .map(existingScene -> {
                existingScene.setName(scene.getName());
                existingScene.setDescription(scene.getDescription());
                existingScene.setOrderInAct(scene.getOrderInAct());
                existingScene.setAct(scene.getAct());
                existingScene.setLocations(scene.getLocations());
                existingScene.setNpcEncounters(scene.getNpcEncounters());
                existingScene.setConversations(scene.getConversations());
                Scene updated = sceneRepository.save(existingScene);
                setCurrentScene(updated.getId());
                return updated;
            })
            .orElseThrow(() -> new RuntimeException("Scene not found"));
    }
    
    @Transactional
    public void deleteScene(Long id) {
        Scene current = getCurrentScene();
        if (current != null && current.getId().equals(id)) {
            HttpSession session = getSession();
            session.removeAttribute(CURRENT_SCENE_KEY);
        }
        sceneRepository.deleteById(id);
    }
    
    @GetMapping("/current")
    public Scene getCurrentScene() {
        HttpSession session = getSession();
        Scene scene = null;

        if(session.getAttribute(CURRENT_SCENE_KEY) != null) {
            long sceneId = (long) session.getAttribute(CURRENT_SCENE_KEY);
            scene = sceneRepository.findById(sceneId).orElse(null);
        }

        if(scene == null) {
            List<Scene> existingScenes = sceneRepository.findByActIdOrderByOrderInAct(actService.getCurrentAct().getId());
            if (!existingScenes.isEmpty()) {
                scene = existingScenes.get(0);
            } else {
                Scene defaultScene = Scene.builder()
                    .name("Default Scene")
                    .act(actService.getCurrentAct())
                    .orderInAct(1)
                    .build();
                scene = createScene(defaultScene);
            }
            setCurrentScene(scene.getId());
        }

        return scene;
    }
    
    @Transactional
    public Scene setCurrentScene(Long id) {
        Scene scene = sceneRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Scene not found"));
        HttpSession session = getSession();
        session.setAttribute(CURRENT_SCENE_KEY, scene.getId());
        return scene;
    }

    private HttpSession getSession() {
        ServletRequestAttributes attr = (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
        return attr.getRequest().getSession(true);
    }
}