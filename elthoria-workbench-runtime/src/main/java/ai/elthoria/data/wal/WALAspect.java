package ai.elthoria.data.wal;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Aspect that automatically logs all repository operations to the Write-Ahead Log.
 *
 * This aspect intercepts all save() and delete() calls on JPA repositories
 * and logs them to the WAL AFTER the database operation completes.
 *
 * The WAL captures both the current and previous state of entities,
 * enabling undo functionality.
 */
@Slf4j
@Aspect
@Component
public class WALAspect {

    @Autowired
    private WriteAheadLogService walService;

    // Thread-local storage for previous entity state (for undo support)
    private static final ThreadLocal<Object> previousEntityState = new ThreadLocal<>();

    // Cache for mapToDTO methods to avoid repeated reflection lookups
    // Uses Object type to allow storing null marker for classes without mapToDTO
    private static final Map<Class<?>, Object> mapToDtoMethodCache = new ConcurrentHashMap<>();
    private static final Object NO_METHOD_MARKER = new Object(); // Marker for classes without mapToDTO

    /**
     * Capture entity state before save (for UPDATE operations)
     */
    @Before("execution(* org.springframework.data.repository.CrudRepository+.save(..)) && args(entity)")
    public void captureBeforeSave(JoinPoint joinPoint, Object entity) {
        try {
            if (!walService.isEnabled()) {
                return;
            }

            Long entityId = extractEntityId(entity);
            if (entityId != null && entityId > 0) {
                // This is an update - capture previous state as DTO
                // Convert to DTO immediately to capture the state safely
                previousEntityState.set(convertToDTO(entity));
            } else {
                previousEntityState.remove();
            }
        } catch (Exception e) {
            log.debug("Could not capture entity state before save: {}", e.getMessage());
            previousEntityState.remove();
        }
    }

    /**
     * Log all save operations (both INSERT and UPDATE)
     */
    @AfterReturning(
        pointcut = "execution(* org.springframework.data.repository.CrudRepository+.save(..)) && args(entity)",
        returning = "result"
    )
    public void logSaveOperation(JoinPoint joinPoint, Object entity, Object result) {
        try {
            if (!walService.isEnabled()) {
                return;
            }

            // Determine if this is an INSERT or UPDATE
            WALOperationType operationType = determineOperationType(result);

            // Get entity type and ID
            String entityType = result.getClass().getSimpleName();
            Long entityId = extractEntityId(result);

            // Get previous state for undo support (already converted to DTO in captureBeforeSave)
            Object previousStateDTO = previousEntityState.get();
            previousEntityState.remove();

            // Convert result entity to DTO to avoid infinite recursion from bidirectional JPA relationships
            Object resultDTO = convertToDTO(result);

            // Log to WAL using DTOs
            walService.logOperation(entityType, operationType, entityId, resultDTO, previousStateDTO);

            log.trace("Logged {} operation to WAL: {} id={}", operationType, entityType, entityId);

        } catch (Exception e) {
            log.error("Failed to log save operation to WAL", e);
        }
    }

    /**
     * Capture entity state before delete (for undo support)
     */
    @Before("execution(* org.springframework.data.repository.CrudRepository+.delete(..)) && args(entity)")
    public void captureBeforeDelete(JoinPoint joinPoint, Object entity) {
        try {
            if (!walService.isEnabled()) {
                return;
            }
            // Convert to DTO before storing for safe serialization later
            previousEntityState.set(convertToDTO(entity));
        } catch (Exception e) {
            log.debug("Could not capture entity state before delete: {}", e.getMessage());
        }
    }

    /**
     * Log all delete operations
     */
    @Before("execution(* org.springframework.data.repository.CrudRepository+.delete(..)) && args(entity)")
    public void logDeleteOperation(JoinPoint joinPoint, Object entity) {
        try {
            if (!walService.isEnabled()) {
                return;
            }

            String entityType = entity.getClass().getSimpleName();
            Long entityId = extractEntityId(entity);

            // Convert entity to DTO for safe serialization
            Object entityDTO = convertToDTO(entity);

            walService.logOperation(entityType, WALOperationType.DELETE, entityId, null, entityDTO);

            log.trace("Logged DELETE operation to WAL: {} id={}", entityType, entityId);

        } catch (Exception e) {
            log.error("Failed to log delete operation to WAL", e);
        }
    }

    /**
     * Log all deleteById operations
     */
    @Before("execution(* org.springframework.data.repository.CrudRepository+.deleteById(..)) && args(id)")
    public void logDeleteByIdOperation(JoinPoint joinPoint, Object id) {
        try {
            if (!walService.isEnabled()) {
                return;
            }

            String repositoryClass = joinPoint.getTarget().getClass().getSimpleName();
            String entityType = extractEntityTypeFromRepository(repositoryClass);

            walService.logOperation(entityType, WALOperationType.DELETE, (Long) id, null, null,
                    "Delete by ID - entity data not available for undo");

            log.trace("Logged DELETE operation to WAL: {} id={}", entityType, id);

        } catch (Exception e) {
            log.error("Failed to log deleteById operation to WAL", e);
        }
    }

    // ========== Helper Methods ==========

    private WALOperationType determineOperationType(Object entity) {
        Long id = extractEntityId(entity);
        // If entity has an ID and it was already in previous state, it's an UPDATE
        if (id != null && id > 0 && previousEntityState.get() != null) {
            return WALOperationType.UPDATE;
        }
        // New entities get IDs assigned after save, so if we have an ID now, it might be INSERT
        return (id != null && id > 0) ? WALOperationType.UPDATE : WALOperationType.INSERT;
    }

    private Long extractEntityId(Object entity) {
        try {
            // Try getId() method via reflection
            Method getIdMethod = entity.getClass().getMethod("getId");
            Object id = getIdMethod.invoke(entity);
            if (id instanceof Long) {
                return (Long) id;
            } else if (id instanceof Integer) {
                return ((Integer) id).longValue();
            } else if (id != null) {
                return Long.parseLong(id.toString());
            }
        } catch (Exception e) {
            log.trace("Could not extract ID from entity: {}", entity.getClass().getSimpleName());
        }
        return null;
    }

    private String extractEntityTypeFromRepository(String repositoryClass) {
        // CharacterRepository -> Character
        // Remove proxy suffix if present
        if (repositoryClass.contains("$")) {
            repositoryClass = repositoryClass.substring(0, repositoryClass.indexOf("$"));
        }
        if (repositoryClass.endsWith("Repository")) {
            return repositoryClass.substring(0, repositoryClass.length() - "Repository".length());
        }
        return repositoryClass;
    }

    /**
     * Convert a JPA entity to its DTO representation for safe JSON serialization.
     * Uses reflection to call mapToDTO() method if available on the entity.
     * This avoids infinite recursion from bidirectional JPA relationships.
     *
     * @param entity The JPA entity to convert
     * @return The DTO representation, or the original entity if no mapToDTO method exists
     */
    private Object convertToDTO(Object entity) {
        if (entity == null) {
            return null;
        }

        Class<?> entityClass = entity.getClass();

        // Check cache first
        Object cached = mapToDtoMethodCache.get(entityClass);
        if (cached == NO_METHOD_MARKER) {
            // No mapToDTO method for this class - return original entity
            // The WAL service will handle serialization errors gracefully
            return entity;
        }

        Method mapToDtoMethod = (cached instanceof Method) ? (Method) cached : null;

        // If not cached, look up the method
        if (mapToDtoMethod == null && cached == null) {
            try {
                // Try mapToDTO() with no args first
                mapToDtoMethod = entityClass.getMethod("mapToDTO");
                mapToDtoMethodCache.put(entityClass, mapToDtoMethod);
            } catch (NoSuchMethodException e1) {
                try {
                    // Try mapToDTO(boolean) with includeIds parameter
                    mapToDtoMethod = entityClass.getMethod("mapToDTO", boolean.class);
                    mapToDtoMethodCache.put(entityClass, mapToDtoMethod);
                } catch (NoSuchMethodException e2) {
                    // No mapToDTO method - mark in cache to avoid future lookups
                    mapToDtoMethodCache.put(entityClass, NO_METHOD_MARKER);
                    log.trace("No mapToDTO method for entity: {}", entityClass.getSimpleName());
                    return entity;
                }
            }
        }

        // Invoke mapToDTO method
        try {
            if (mapToDtoMethod.getParameterCount() == 0) {
                return mapToDtoMethod.invoke(entity);
            } else {
                // Include IDs for WAL (for undo/recovery purposes)
                return mapToDtoMethod.invoke(entity, true);
            }
        } catch (Exception e) {
            log.warn("Failed to convert entity to DTO: {} - {}", entityClass.getSimpleName(), e.getMessage());
            return entity;
        }
    }
}
