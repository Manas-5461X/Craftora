package edu.sst.independentmakersmarketplace.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public class ProductPatchRequest {

    @Size(min = 2, max = 100)
    private String name;

    @Size(min = 5, max = 1000)
    private String description;

    @Size(max = 10)
    private List<@NotBlank @Size(max = 40) String> tags;

    @Positive
    private Long ownerId;

    public String name() {
        return name;
    }

    // Setters run only when a JSON key is present, so explicit null fails while omitted keys stay null.
    @JsonSetter(nulls = Nulls.FAIL)
    public void setName(String value) {
        this.name = InputText.clean(value);
    }

    public String description() {
        return description;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setDescription(String value) {
        this.description = InputText.clean(value);
    }

    public List<String> tags() {
        return tags;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setTags(List<String> value) {
        this.tags = InputText.tags(value);
    }

    public Long ownerId() {
        return ownerId;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setOwnerId(Long value) {
        this.ownerId = value;
    }
}
