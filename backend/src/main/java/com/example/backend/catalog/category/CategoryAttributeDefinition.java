package com.example.backend.catalog.category;
import jakarta.persistence.*; import lombok.*;
@Entity @Table(name="category_attribute_definitions", uniqueConstraints=@UniqueConstraint(name="uk_category_attr_key",columnNames={"category_id","attribute_key"})) @Getter @Setter @NoArgsConstructor
public class CategoryAttributeDefinition {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="category_id",nullable=false) private Category category;
 @Column(name="attribute_key",nullable=false,length=80) private String key;
 @Column(nullable=false,length=120) private String label;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private AttributeType type;
 @Column(nullable=false) private boolean required;
 @Column(name="filterable",nullable=false) private boolean filterable;
 @Column(nullable=false) private boolean active=true;
 @Column(name="options_json",columnDefinition="TEXT") private String optionsJson;
 @Column(name="display_order",nullable=false) private int displayOrder;
}
