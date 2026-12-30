package edu.sst.independentmakersmarketplace.entity;

import jakarta.persistence.*;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "seller_profiles")
public class SellerProfile {    

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String shopName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(length = 1000)
    private String description;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "seller_profile_categories", joinColumns = @JoinColumn(name = "seller_profile_id"))
    @Column(name = "category", nullable = false)
    private Set<String> categories = new LinkedHashSet<>();

    public Long getId(){
        return  id;
    }

    public String getShopName(){
        return shopName ;
    }

    public void setShopName(String shopName) { 
        this.shopName = shopName; 
    }

    public String getEmail() { 
        return email; 
    }
    
    public void setEmail(String email) { 
        this.email = email; 
    }

    public String getDescription() { 
        return description; 
    }

    public void setDescription(String description) { 
        this.description = description; 
    }

    public Set<String> getCategories() { 
        return categories; 
    }

    public void setCategories(Set<String> categories) {
        // Mutate the Hibernate-managed set in place instead of swapping the reference.
        this.categories.clear();

        if(categories != null) this.categories.addAll(categories);
    }

}
