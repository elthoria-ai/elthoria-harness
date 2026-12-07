package ai.elthoria.repositories;

import ai.elthoria.models.PromptTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PromptTemplateRepository extends JpaRepository<PromptTemplate, Long> {

    Optional<PromptTemplate> findByKey(String key);

    List<PromptTemplate> findByCategory(PromptTemplate.TemplateCategory category);

    List<PromptTemplate> findByCategoryAndActiveTrue(PromptTemplate.TemplateCategory category);

    List<PromptTemplate> findByActiveTrue();

    List<PromptTemplate> findByIncludeByDefaultTrue();

    List<PromptTemplate> findByBuiltInTrue();

    List<PromptTemplate> findByKeyIn(List<String> keys);

    boolean existsByKey(String key);
}
