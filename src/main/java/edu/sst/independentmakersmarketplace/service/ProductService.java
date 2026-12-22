package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final SellerProfileRepository sellerProfileRepository;

    public ProductService(
        ProductRepository productRepository,
        SellerProfileRepository sellerProfileRepository
    ) {
        this.productRepository = productRepository;
        this.sellerProfileRepository = sellerProfileRepository;
    }

    @Transactional
    public ProductResponse create(ProductCreateRequest request) {
        SellerProfile owner = getOwnerOrThrow(request.ownerId());

        Product product = new Product();
        product.setName(request.name().trim());
        product.setDescription(trimOrNull(request.description()));
        product.setTags(trimSet(request.tags()));
        product.setOwner(owner);

        return toResponse(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() {
        return productRepository.findAll().stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return toResponse(getProductOrThrow(id));
    }

    @Transactional
    public ProductResponse replace(Long id, ProductReplaceRequest request) {
        Product existing = getProductOrThrow(id);
        SellerProfile owner = getOwnerOrThrow(request.ownerId());

        existing.setName(request.name().trim());
        existing.setDescription(trimOrNull(request.description()));
        existing.setTags(trimSet(request.tags()));
        existing.setOwner(owner);

        return toResponse(productRepository.save(existing));
    }

    @Transactional
    public ProductResponse patch(Long id, ProductPatchRequest request) {
        Product existing = getProductOrThrow(id);

        // Null fields (including explicit JSON nulls) leave the existing values untouched.
        if (request.name() != null) {
            if (request.name().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "name cannot be blank");
            }
            existing.setName(request.name().trim());
        }
        if (request.description() != null) {
            existing.setDescription(request.description().trim());
        }
        if (request.tags() != null) {
            if (request.tags().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tags cannot be empty");
            }
            existing.setTags(trimSet(request.tags()));
        }
        if (request.ownerId() != null) {
            existing.setOwner(getOwnerOrThrow(request.ownerId()));
        }

        return toResponse(productRepository.save(existing));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag cannot be blank");
        }
        return productRepository.findDistinctByTag(tag.trim()).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findByOwnerId(Long ownerId) {
        // Distinguish an unknown owner (404) from an existing owner with no listings (200 []).
        if (!sellerProfileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found");
        }
        return productRepository.findByOwner_Id(ownerId).stream()
            .map(this::toResponse)
            .toList();
    }

    private Product getProductOrThrow(Long id) {
        return productRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    private SellerProfile getOwnerOrThrow(Long ownerId) {
        return sellerProfileRepository.findById(ownerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found"));
    }

    private String trimOrNull(String value) {
        return value == null ? null : value.trim();
    }

    private Set<String> trimSet(Set<String> values) {
        return values.stream()
            .map(String::trim)
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
            product.getId(),
            product.getName(),
            product.getDescription(),
            new LinkedHashSet<>(product.getTags()),
            product.getOwner().getId()
        );
    }
}
