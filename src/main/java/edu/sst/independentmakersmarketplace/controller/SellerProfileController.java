package edu.sst.independentmakersmarketplace.controller;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.service.SellerProfileService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profiles")
public class SellerProfileController {

    private final SellerProfileService sellerProfileService;

    public SellerProfileController(SellerProfileService sellerProfileService) {
        this.sellerProfileService = sellerProfileService;
    }

    @PostMapping
    public ResponseEntity<SellerProfileResponse> create(
        @Valid @RequestBody SellerProfileCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(sellerProfileService.create(request));
    }

    @GetMapping
    public List<SellerProfileResponse> findAll() {
        return sellerProfileService.findAll();
    }

    @GetMapping("/{id}")
    public SellerProfileResponse findById(@PathVariable Long id) {
        return sellerProfileService.findById(id);
    }

    @PutMapping("/{id}")
    public SellerProfileResponse replace(
        @PathVariable Long id,
        @Valid @RequestBody SellerProfileReplaceRequest request
    ) {
        return sellerProfileService.replace(id, request);
    }

    @PatchMapping("/{id}")
    public SellerProfileResponse patch(
        @PathVariable Long id,
        @Valid @RequestBody SellerProfilePatchRequest request
    ) {
        return sellerProfileService.patch(id, request);
    }

    @GetMapping("/search")
    public List<SellerProfileResponse> searchByTag(@RequestParam String tag) {
        return sellerProfileService.searchByTag(tag);
    }
}
