package com.example.backend.catalog.category;
import jakarta.persistence.*; import lombok.*; import java.time.Instant;
@Entity @Table(name="categories") @Getter @Setter @NoArgsConstructor
public class Category {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="parent_id") private Category parent;
 @Column(nullable=false,length=120) private String name;
 @Column(nullable=false,unique=true,length=140) private String slug;
 @Column(length=500) private String description;
 @Column(name="display_order",nullable=false) private int displayOrder=0;
 @Column(nullable=false) private boolean active=true;
 @Column(name="created_at",nullable=false,insertable=false,updatable=false) private Instant createdAt;
 @Column(name="updated_at",nullable=false,insertable=false,updatable=false) private Instant updatedAt;
}
