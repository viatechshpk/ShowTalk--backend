package com.viatech.showTalk.entites;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "program")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Program {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Category category;

    @Column(name = "image_url")
    private String imageUrl;

    private String description;
    private Instant startTime;
    private Instant endTime;

    @ManyToOne
    @JoinColumn(name = "created_by")
    private User moderator;

    @OneToMany(mappedBy = "program")
    List<Comment> comments;

    // this is not saved in the db but calculated here
    @Transient
    public Status getStatus() {
        Instant now = Instant.now();

        if (now.isBefore(startTime)) {
            return Status.UPCOMING;
        }

        if (now.isBefore(endTime)) {
            return Status.LIVE;
        }

        return Status.ARCHIVED;
    }
}
