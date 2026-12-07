package ai.elthoria.util;

import org.springframework.stereotype.Component;

import javax.persistence.*;
import javax.transaction.Transactional;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class EntityRefreshUtil {
    @PersistenceContext
    private EntityManager em;

    @Transactional
    public <T> T refreshEntity(T entity) {
        if (entity == null) return null;

        if (hasId(entity) && isJpaEntity(entity.getClass())) {
            em.refresh(entity);
            refreshEntityFields(entity);
        }
        return entity;
    }

    @Transactional
    public <T> T refreshEntityFields(T entity) {
        Arrays.stream(entity.getClass().getDeclaredFields())
                .filter(field -> isJpaEntity(field.getType()) || isJpaCollection(field))
                .forEach(field -> {
                    field.setAccessible(true);
                    try {
                        Object fieldValue = field.get(entity);
                        if (fieldValue != null) {
                            if (fieldValue instanceof Collection<?>) {
                                refreshEntities((Collection<?>) fieldValue);
                            } else if (hasId(fieldValue)) {
                                refreshEntity(fieldValue);
                            }
                        }
                    } catch (IllegalAccessException e) {
                        throw new RuntimeException("Failed to refresh field: " + field.getName(), e);
                    }
                });

        return entity;
    }

    private boolean isJpaCollection(Field field) {
        return Collection.class.isAssignableFrom(field.getType()) &&
                field.isAnnotationPresent(OneToMany.class) ||
                field.isAnnotationPresent(ManyToMany.class);
    }

    @Transactional
    public <T> List<T> refreshEntities(Collection<T> entities) {
        if (entities == null) return new ArrayList<>();
        return entities.stream()
                .map(this::refreshEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public <T> T reattachEntity(T entity, Class<T> entityClass) {
        if (hasId(entity)) {
            Object id = getId(entity);
            return em.getReference(entityClass, id);
        }
        return entity;
    }




    @Transactional
    public <T> T reattachEntityWithRelations(T entity, Class<T> entityClass) {
        if (entity == null) return null;

        T reattached = reattachEntity(entity, entityClass);
        if (reattached != null) {
            reattachEntityFields(reattached);
        }
        return reattached;
    }

    @Transactional
    public <T> List<T> reattachEntities(Collection<T> entities, Class<T> entityClass) {
        if (entities == null) return new ArrayList<>();
        return entities.stream()
                .map(e -> reattachEntity(e, entityClass))
                .collect(Collectors.toList());
    }

    @Transactional
    public <T> List<T> reattachEntitiesWithRelations(Collection<T> entities, Class<T> entityClass) {
        if (entities == null) return new ArrayList<>();
        return entities.stream()
                .map(e -> reattachEntityWithRelations(e, entityClass))
                .collect(Collectors.toList());
    }

    private <T> void reattachEntityFields(T entity) {
        Arrays.stream(entity.getClass().getDeclaredFields())
                .filter(field -> isJpaEntity(field.getType()) || isJpaCollection(field))
                .forEach(field -> {
                    field.setAccessible(true);
                    try {
                        Object fieldValue = field.get(entity);
                        if (fieldValue != null) {
                            if (fieldValue instanceof Collection<?>) {
                                Collection<?> collection = (Collection<?>) fieldValue;
                                if (!collection.isEmpty()) {
                                    Class<?> genericType = getCollectionGenericType(field);
                                    reattachEntities((Collection<Object>)collection, (Class<Object>)genericType);
                                }
                            } else {
                                field.set(entity, reattachEntity((T)fieldValue, (Class<T>) fieldValue.getClass()));
                            }
                        }
                    } catch (IllegalAccessException e) {
                        throw new RuntimeException("Failed to reattach field: " + field.getName(), e);
                    }
                });
    }

    private Class<?> getCollectionGenericType(Field field) {
        ParameterizedType type = (ParameterizedType) field.getGenericType();
        return (Class<?>) type.getActualTypeArguments()[0];
    }



    private boolean isJpaEntity(Class<?> clazz) {
        return clazz.isAnnotationPresent(Entity.class);
    }



    private Object getId(Object entity) {
        return Arrays.stream(entity.getClass().getDeclaredFields())
                .filter(field -> field.isAnnotationPresent(Id.class))
                .findFirst()
                .map(field -> {
                    field.setAccessible(true);
                    try {
                        return field.get(entity);
                    } catch (IllegalAccessException e) {
                        throw new RuntimeException(e);
                    }
                })
                .orElse(null);
    }

    private boolean hasId(Object entity) {
        return Arrays.stream(entity.getClass().getDeclaredFields())
                .filter(field -> field.isAnnotationPresent(Id.class))
                .findFirst()
                .map(field -> {
                    try {
                        field.setAccessible(true);
                        Object id = field.get(entity);
                        if (id instanceof Number) {
                            return ((Number)id).longValue() > 0;
                        }
                        return id != null;
                    } catch (IllegalAccessException e) {
                        return false;
                    }
                }).orElse(false);
    }

}