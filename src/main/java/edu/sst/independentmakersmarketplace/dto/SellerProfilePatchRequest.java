package edu.sst.independentmakersmarketplace.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public class SellerProfilePatchRequest {

    @Size(min = 2, max = 100)
    private String shopName;

    @Email
    @Size(min = 1, max = 254)
    private String email;

    @Size(min = 5, max = 1000)
    private String description;

    @Size(max = 10)
    private List<@NotBlank @Size(max = 40) String> categories;

    public String shopName() {
        return shopName;
    }

    // Setters run only when a JSON key is present, so explicit null fails while omitted keys stay null.
    @JsonSetter(nulls = Nulls.FAIL)
    public void setShopName(String value) {
        this.shopName = InputText.clean(value);
    }

    public String email() {
        return email;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setEmail(String value) {
        this.email = InputText.clean(value);
    }

    public String description() {
        return description;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setDescription(String value) {
        this.description = InputText.clean(value);
    }

    public List<String> categories() {
        return categories;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setCategories(List<String> value) {
        this.categories = InputText.tags(value);
    }
}
