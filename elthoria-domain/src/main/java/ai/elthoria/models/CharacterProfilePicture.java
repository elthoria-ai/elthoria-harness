package ai.elthoria.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "character_profile_pictures")
public class CharacterProfilePicture {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "character_id", unique = true)
    @JsonIgnore
    private RPGCharacter character;

    @Column(length = 1000)
    private String imageUrl;

    @Column
    @Builder.Default
    private LocalDateTime uploadedAt = LocalDateTime.now();

    @Column
    private String fileName;

    @Column
    private Long fileSize;
}
