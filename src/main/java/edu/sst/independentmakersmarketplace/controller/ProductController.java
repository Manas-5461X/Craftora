package edu.sst.independentmakersmarketplace.controller;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.service.ProductService;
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
@RequestMapping("/api/listings")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping
    public ResponseEntity<ProductResponse> create(
        @Valid @RequestBody ProductCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.create(request));
    }

    @GetMapping
    public List<ProductResponse> findAll() {
        return productService.findAll();
    }

    @GetMapping("/{id}")
    public ProductResponse findById(@PathVariable Long id) {
        return productService.findById(id);
    }

    @PutMapping("/{id}")
    public ProductResponse replace(
        @PathVariable Long id,
        @Valid @RequestBody ProductReplaceRequest request
    ) {
        return productService.replace(id, request);
    }

    @PatchMapping("/{id}")
    public ProductResponse patch(
        @PathVariable Long id,
        @Valid @RequestBody ProductPatchRequest request
    ) {
        return productService.patch(id, request);
    }

    @GetMapping("/search")
    public List<ProductResponse> searchByTag(@RequestParam String tag) {
        return productService.searchByTag(tag);
    }

    @GetMapping("/by-owner/{ownerId}")
    public List<ProductResponse> findByOwnerId(@PathVariable Long ownerId) {
        return productService.findByOwnerId(ownerId);
    }
}
