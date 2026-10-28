package ai.elthoria.models;

import lombok.*;

import javax.persistence.*;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Represents a folder for organizing chat sessions and reference files.
 * Folders can contain chat sessions and uploaded files that agents can reference.
 * Supports nested folder hierarchy through parentFolder reference.
 */
@Entity
@Table(name = "chat_folders")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
public class ChatFolder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Lob
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_folder_id")
    private ChatFolder parentFolder;

    @OneToMany(mappedBy = "parentFolder", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("name ASC")
    @Builder.Default
    private Set<ChatFolder> subFolders = new LinkedHashSet<>();

    @OneToMany(mappedBy = "folder", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("name ASC")
    @Builder.Default
    private Set<ChatFolderFile> files = new LinkedHashSet<>();

    @OneToMany(mappedBy = "folder", fetch = FetchType.LAZY)
    @OrderBy("updatedAt DESC")
    @Builder.Default
    private Set<ChatSession> sessions = new LinkedHashSet<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    private Game game;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt;

    @Builder.Default
    private int sortOrder = 0;

    @Builder.Default
    private boolean expanded = true;

    /**
     * Icon name for the folder (Material icon name)
     */
    @Builder.Default
    private String icon = "folder";

    /**
     * Color for the folder in hex format (e.g., "#FF5722")
     */
    private String color;

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    public void addSubFolder(ChatFolder subFolder) {
        subFolders.add(subFolder);
        subFolder.setParentFolder(this);
    }

    public void addFile(ChatFolderFile file) {
        files.add(file);
        file.setFolder(this);
    }

    public void addSession(ChatSession session) {
        sessions.add(session);
        session.setFolder(this);
    }

    /**
     * Get the full path of this folder from root.
     * Example: "Campaign Notes/Session 1/Combat Logs"
     */
    public String getFullPath() {
        if (parentFolder == null) {
            return name;
        }
        return parentFolder.getFullPath() + "/" + name;
    }

    /**
     * Get the depth of this folder in the hierarchy.
     * Root folders have depth 0.
     */
    public int getDepth() {
        if (parentFolder == null) {
            return 0;
        }
        return parentFolder.getDepth() + 1;
    }
}
